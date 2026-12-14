package com.ultrakey.invoice.service;
import com.ultrakey.invoice.entity.*;
import com.ultrakey.invoice.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.math.*;
import java.util.*;
@Service @RequiredArgsConstructor
public class SettlementService {
 private final BillingDocumentRepository documents;
 private final InvoicePaymentRepository payments;
 private final ClientRepository clients;
 private final BusinessSettingsService settings;
 private final NotificationService notifications;
 private LocalDate today(){return LocalDate.now(ZoneId.of("Asia/Kolkata"));}
 private BillingDocument lock(Long id,String kind){return documents.lockDocument(id,kind).orElseThrow(()->new IllegalArgumentException("Document not found."));}
 public List<InvoicePayment> history(Long id){return payments.findByDocumentIdOrderByPaymentDateDescIdDesc(id);}
 public List<BillingDocument> accepted(){return documents.findByKindOrderByIdDesc("QUOTATION").stream().filter(d->"ACCEPTED".equals(d.getStatus())).toList();}
 @Transactional public void decide(Long id,boolean accept,String reason){
  var d=lock(id,"QUOTATION");
  if(!"ISSUED".equals(d.getStatus())||d.getDueDate().isBefore(today()))throw new IllegalArgumentException("Only valid issued quotations can be decided.");
  if(!accept&&(reason==null||reason.isBlank()||reason.length()>500))throw new IllegalArgumentException("Enter a decline reason (maximum 500 characters).");
  d.setStatus(accept?"ACCEPTED":"DECLINED");d.setDeclineReason(accept?null:reason.trim());notifications.document(d,"Quotation decision",null);
 }
 @Transactional public Long convert(Long id){
  var q=lock(id,"QUOTATION");
  var existing=documents.findBySourceQuotationId(id);if(existing.isPresent())return existing.get().getId();
  if(!"ACCEPTED".equals(q.getStatus()))throw new IllegalArgumentException("Quotation must be accepted first.");
  var c=clients.findById(q.getClientId()).filter(Client::isActive).orElseThrow(()->new IllegalArgumentException("Client is archived."));
  var d=new BillingDocument();d.setKind("INVOICE");d.setStatus("DRAFT");d.setNumber(settings.nextInvoiceNumber());d.setSourceQuotationId(id);
  d.setClientId(q.getClientId());d.setTitle(q.getTitle());d.setDescription(q.getDescription());d.setTerms(settings.get().getInvoiceTerms());
  d.setBusinessSnapshot(q.getBusinessSnapshot());d.setClientSnapshot(q.getClientSnapshot());d.setCurrency(q.getCurrency());d.setTaxName(q.getTaxName());d.setTaxRate(q.getTaxRate());d.setTaxInclusive(q.isTaxInclusive());
  d.setIssueDate(today());d.setDueDate(today().plusDays(c.getPaymentDueDays()!=null?c.getPaymentDueDays():settings.get().getInvoiceDueDays()));
  d.setDiscountPercent(q.getDiscountPercent());d.setSubtotal(q.getSubtotal());d.setDiscount(q.getDiscount());d.setTax(q.getTax());d.setTotal(q.getTotal());
  for(var l:q.getLines()){var x=new BillingLine();x.setTitle(l.getTitle());x.setDescription(l.getDescription());x.setQuantity(l.getQuantity());x.setRate(l.getRate());x.setAdjustmentPercent(l.getAdjustmentPercent());x.setTaxable(l.isTaxable());d.getLines().add(x);}
  q.setStatus("CONVERTED");return documents.saveAndFlush(d).getId();
 }
 @Transactional public void pay(Long id,BigDecimal amount,LocalDate date,String method,String reference,String notes,String key){
  var d=lock(id,"INVOICE");
  if(!"ISSUED".equals(d.getStatus()))throw new IllegalArgumentException("Only issued invoices accept payments.");
  try{UUID.fromString(key);}catch(Exception e){throw new IllegalArgumentException("Invalid request. Reload the page.");}
  if(key.length()!=36)throw new IllegalArgumentException("Invalid request key.");
  if(payments.existsByRequestKey(key))return;
  if(amount==null||amount.signum()<=0||amount.scale()>2||amount.compareTo(d.getBalance())>0)throw new IllegalArgumentException("Payment must be positive, at most two decimals and within the outstanding balance.");
  if(date==null||date.isBefore(d.getIssueDate())||date.isAfter(today()))throw new IllegalArgumentException("Payment date must be between issue date and today.");
  if(!Set.of("BANK","UPI","CASH","CARD","OTHER").contains(method)||reference.length()>150||notes.length()>500)throw new IllegalArgumentException("Invalid payment details.");
  var p=new InvoicePayment();p.setDocumentId(id);p.setAmount(amount);p.setPaymentDate(date);p.setMethod(method);p.setReference(reference);p.setNotes(notes);p.setRequestKey(key);payments.save(p);d.setPaidAmount(d.getPaidAmount().add(amount));notifications.document(d,"Payment receipt",amount);
 }
}