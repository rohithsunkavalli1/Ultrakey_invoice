package com.ultrakey.invoice.service;
import com.ultrakey.invoice.entity.*;
import com.ultrakey.invoice.repository.*;
import com.ultrakey.invoice.controller.BillingForm;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.math.BigDecimal;
@Service @RequiredArgsConstructor
public class BillingService {
 private final BillingDocumentRepository documents;
 private final ClientRepository clients;
 private final BusinessSettingsService settings;
 private final CalculationService calculator;
 private final NotificationService notifications;
 public List<BillingDocument> list(String kind){return documents.findByKindOrderByIdDesc(kind);}
 public BillingDocument find(String kind,Long id){return documents.findByIdAndKind(id,kind).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
 private String snapshot(String... values){return String.join("\n",Arrays.stream(values).filter(v->v!=null&&!v.isBlank()).toList());}
 @Transactional public BillingDocument save(String kind,Long id,BillingForm f){
  boolean fresh=id==null;
  BillingDocument d=fresh?new BillingDocument():find(kind,id);
  if(!fresh && d.getSourceQuotationId()!=null)throw new IllegalArgumentException("Converted drafts preserve agreed pricing. Issue directly.");
  if(!fresh && (!"DRAFT".equals(d.getStatus()) || !Objects.equals(d.getVersion(),f.getVersion()))) throw new IllegalArgumentException("Document changed or is no longer a draft. Reload before editing.");
  Client c=clients.findById(f.getClientId()).orElseThrow(()->new IllegalArgumentException("Client not found."));
  if(!c.isActive()) throw new IllegalArgumentException("Select an active client.");
  BusinessSettings s=settings.get();
  boolean invoice=kind.equals("INVOICE");
  if(fresh){
   d.setKind(kind); d.setNumber(invoice?settings.nextInvoiceNumber():settings.nextQuotationNumber()); d.setStatus("DRAFT");
   d.setCurrency(s.getCurrency());d.setTaxRate(s.getTaxRate());d.setTaxName(s.getTaxName());d.setTaxInclusive(s.isTaxInclusive());
   d.setBusinessSnapshot(snapshot(s.getBusinessName(),s.getAddress(),s.getGstin(),s.getEmail(),s.getPhone(),s.getWebsite(),s.getBankDetails(),s.getPaymentInstructions(),s.getFooterText()));
  }
  if(fresh || !Objects.equals(d.getClientId(),c.getId())) d.setClientSnapshot(snapshot(c.getBusinessName(),c.getAddress(),c.getGstin(),c.getEmail(),c.getPhone()));
  d.setClientId(c.getId()); d.setTitle(f.getTitle().trim());d.setDescription(f.getDescription());d.setTerms(f.getTerms());
  d.setIssueDate(f.getIssueDate());
  Integer preferred=invoice?c.getPaymentDueDays():c.getQuotationValidDays();
  int days=preferred!=null?preferred:(invoice?s.getInvoiceDueDays():s.getQuotationValidDays());
  d.setDueDate(f.getDueDate()==null?f.getIssueDate().plusDays(days):f.getDueDate());
  if(d.getDueDate().isBefore(d.getIssueDate()))throw new IllegalArgumentException("Deadline cannot precede issue date.");
  if(d.getIssueDate().getYear()<1900||d.getDueDate().getYear()>9999)throw new IllegalArgumentException("Date outside supported range.");
  d.setDiscountPercent(f.getDiscountPercent());
  var totals=calculator.calculate(f.getLines().stream().map(l->new CalculationService.LineInput(l.getQuantity(),l.getRate(),l.getAdjustmentPercent(),l.isTaxable())).toList(),f.getDiscountPercent(),d.getTaxRate(),d.isTaxInclusive());
  for(BigDecimal value:List.of(totals.subtotal(),totals.discount(),totals.tax(),totals.total()))if(value.precision()>18)throw new IllegalArgumentException("Document amount exceeds supported limit.");
  d.setSubtotal(totals.subtotal());d.setDiscount(totals.discount());d.setTax(totals.tax());d.setTotal(totals.total());
  d.getLines().clear();
  for(var input:f.getLines()){BillingLine l=new BillingLine();l.setTitle(input.getTitle().trim());l.setDescription(input.getDescription());l.setQuantity(input.getQuantity());l.setRate(input.getRate());l.setAdjustmentPercent(input.getAdjustmentPercent());l.setTaxable(input.isTaxable());d.getLines().add(l);}
  return documents.saveAndFlush(d);
 }
 @Transactional public void issue(String kind,Long id){var d=find(kind,id);if(!"DRAFT".equals(d.getStatus()))throw new IllegalArgumentException("Only drafts can be issued.");if(!clients.findById(d.getClientId()).map(Client::isActive).orElse(false))throw new IllegalArgumentException("Client is archived.");d.setStatus("ISSUED");notifications.document(d,kind.equals("INVOICE")?"New invoice":"New quotation",null);}
 @Transactional public void cancel(String kind,Long id){var d=find(kind,id);if(d.getSourceQuotationId()!=null)throw new IllegalArgumentException("Converted drafts cannot be cancelled in this version.");if(!"DRAFT".equals(d.getStatus()))throw new IllegalArgumentException("Only drafts can be cancelled in this version.");d.setStatus("CANCELLED");}
}
