package com.ultrakey.invoice.service;
import com.ultrakey.invoice.repository.*;
import com.ultrakey.invoice.entity.*;
import org.springframework.stereotype.Service;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import java.math.*;
import java.time.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
@Service
public class RazorpayService {
 private final BillingDocumentRepository docs; private final InvoicePaymentRepository payments;
 private final JdbcTemplate jdbc; private final Environment env; private final NotificationService notifications;
 public RazorpayService(BillingDocumentRepository docs, InvoicePaymentRepository payments, JdbcTemplate jdbc, Environment env,NotificationService notifications){this.docs=docs;this.payments=payments;this.jdbc=jdbc;this.env=env;this.notifications=notifications;}
 public boolean enabled(){return env.getProperty("RAZORPAY_KEY_ID", "").startsWith("rzp_test_") && !env.getProperty("RAZORPAY_KEY_SECRET", "").isBlank();}
 private RestClient api(){if(!enabled())throw new IllegalArgumentException("Test payments unavailable.");var f=new SimpleClientHttpRequestFactory();f.setConnectTimeout(10000);f.setReadTimeout(15000);return RestClient.builder().baseUrl("https://api.razorpay.com/v1").requestFactory(f).defaultHeaders(h->h.setBasicAuth(env.getProperty("RAZORPAY_KEY_ID"),env.getProperty("RAZORPAY_KEY_SECRET"))).build();}
 private BillingDocument owned(Long id,Long client){var d=docs.lockDocument(id,"INVOICE").orElseThrow(()->new IllegalArgumentException("Invoice unavailable."));if(!Objects.equals(d.getClientId(),client))throw new IllegalArgumentException("Invoice unavailable.");return d;}
 @Transactional public Map<String,Object> create(Long id,Long client,BigDecimal amount){
  var d=owned(id,client);if(!"ISSUED".equals(d.getStatus())||!"INR".equals(d.getCurrency())||amount.signum()<=0||amount.scale()>2||amount.compareTo(d.getBalance())>0)throw new IllegalArgumentException("Invalid payment amount or invoice.");
  long paise=amount.movePointRight(2).longValueExact();if(paise<100)throw new IllegalArgumentException("Minimum test payment is INR 1.");
  var order=api().post().uri("/orders").body(Map.of("amount",paise,"currency","INR","receipt",UUID.randomUUID().toString())).retrieve().body(Map.class);
  String oid=(String)order.get("id");if(oid==null||!oid.startsWith("order_"))throw new IllegalArgumentException("Order creation failed.");
  jdbc.update("insert into razorpay_orders(order_id,document_id,amount_paise) values (?,?,?)",oid,id,paise);
  return Map.of("key",env.getProperty("RAZORPAY_KEY_ID"),"orderId",oid,"amount",paise,"currency","INR");
 }
 private boolean signature(String order,String payment,String sig){try{var mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(env.getProperty("RAZORPAY_KEY_SECRET", "").getBytes(StandardCharsets.UTF_8),"HmacSHA256"));return MessageDigest.isEqual(mac.doFinal((order+"|"+payment).getBytes(StandardCharsets.UTF_8)),HexFormat.of().parseHex(sig));}catch(Exception e){return false;}}
 @Transactional public String verify(Long id,Long client,String order,String payment,String sig){
  var d=owned(id,client);if(!enabled()||!order.matches("order_[A-Za-z0-9]+")||!payment.matches("pay_[A-Za-z0-9]+")||!signature(order,payment,sig))throw new IllegalArgumentException("Payment verification failed.");
  var rows=jdbc.queryForList("select * from razorpay_orders where order_id=? and document_id=? for update",order,id);if(rows.isEmpty())throw new IllegalArgumentException("Unknown payment order.");var row=rows.get(0);
  if(row.get("payment_id")!=null){if(!payment.equals(row.get("payment_id")))throw new IllegalArgumentException("Order already processed.");return (String)row.get("status");}
  var p=api().get().uri("/payments/{id}",payment).retrieve().body(Map.class);long paise=((Number)row.get("amount_paise")).longValue();
  if(!payment.equals(p.get("id"))||!order.equals(p.get("order_id"))||!"INR".equals(p.get("currency"))||!"captured".equals(p.get("status"))||!(p.get("amount") instanceof Number n)||n.longValue()!=paise)throw new IllegalArgumentException("Payment not yet captured or details do not match. Retry verification.");
  var amount=BigDecimal.valueOf(paise,2);
  if(!"ISSUED".equals(d.getStatus())||amount.compareTo(d.getBalance())>0){jdbc.update("update razorpay_orders set payment_id=?,status='REVIEW' where order_id=?",payment,order);return "REVIEW";}
  var entry=new InvoicePayment();entry.setDocumentId(id);entry.setAmount(amount);entry.setPaymentDate(LocalDate.now(ZoneId.of("Asia/Kolkata")));entry.setMethod("OTHER");entry.setReference(payment);entry.setNotes("Verified Razorpay test payment");entry.setRequestKey(UUID.randomUUID().toString());payments.save(entry);d.setPaidAmount(d.getPaidAmount().add(amount));jdbc.update("update razorpay_orders set payment_id=?,status='PAID' where order_id=?",payment,order);notifications.document(d,"Test payment receipt",amount);return "PAID";
 }
}
