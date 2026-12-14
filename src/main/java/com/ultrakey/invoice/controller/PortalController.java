package com.ultrakey.invoice.controller;
import com.ultrakey.invoice.entity.*;
import com.ultrakey.invoice.repository.*;
import com.ultrakey.invoice.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
@Controller @RequiredArgsConstructor
public class PortalController {
 private final ClientRepository clients;
 private final UserRepository users;
 private final BillingDocumentRepository documents;
 private final BillingService billing;
 private final SettlementService settlement;
 private final BillingPdfService pdf;
 private final com.ultrakey.invoice.service.BusinessSettingsService pdfSettings;
 private final RazorpayService razorpay;
 private Client owner(Authentication a){
  var u=users.findByEmailIgnoreCase(a.getName()).filter(x->x.isEnabled() && x.getRole()==Role.CLIENT).orElseThrow(()->new ResponseStatusException(HttpStatus.FORBIDDEN));
  return clients.findByUser_IdAndActiveTrue(u.getId()).orElseThrow(()->new ResponseStatusException(HttpStatus.FORBIDDEN));
 }
 private boolean visible(BillingDocument d){return !Set.of("DRAFT","CANCELLED").contains(d.getStatus());}
 private BillingDocument owned(Authentication a,String section,Long id){
  var c=owner(a);var d=billing.find(section.equals("invoices")?"INVOICE":"QUOTATION",id);
  if(!Objects.equals(c.getId(),d.getClientId())||!visible(d))throw new ResponseStatusException(HttpStatus.NOT_FOUND);return d;
 }
 private void profile(Model m,Client c,boolean admin){
  m.addAttribute("customer",c);m.addAttribute("admin",admin);
  m.addAttribute("invoices",documents.findByClientIdAndKindOrderByIdDesc(c.getId(),"INVOICE").stream().filter(d->admin||visible(d)).toList());
  m.addAttribute("quotes",documents.findByClientIdAndKindOrderByIdDesc(c.getId(),"QUOTATION").stream().filter(d->admin||visible(d)).toList());
 }
 public record PaymentRow(String number, Long invoiceId, String currency, InvoicePayment payment) {}
 public record CurrencySummary(String currency, java.math.BigDecimal paid, java.math.BigDecimal outstanding) {}
 @GetMapping("/client/{page:overview|invoices|quotations|payments|profile}") public String overview(Authentication a,@PathVariable String page,Model m){
  var c=owner(a);profile(m,c,false);m.addAttribute("activePage",page);
  var inv=documents.findByClientIdAndKindOrderByIdDesc(c.getId(),"INVOICE").stream().filter(this::visible).toList();
  var quotes=documents.findByClientIdAndKindOrderByIdDesc(c.getId(),"QUOTATION").stream().filter(this::visible).toList();
  var rows=new ArrayList<PaymentRow>();var sums=new TreeMap<String,java.math.BigDecimal[]>();
  for(var d:inv){var v=sums.computeIfAbsent(d.getCurrency(),k->new java.math.BigDecimal[]{java.math.BigDecimal.ZERO,java.math.BigDecimal.ZERO});v[0]=v[0].add(d.getPaidAmount());v[1]=v[1].add(d.getBalance());if(page.equals("payments"))for(var pay:settlement.history(d.getId()))rows.add(new PaymentRow(d.getNumber(),d.getId(),d.getCurrency(),pay));}
  rows.sort(Comparator.comparing((PaymentRow x)->x.payment().getPaymentDate()).thenComparing(x->x.payment().getId()).reversed());
  m.addAttribute("paymentRows",rows);m.addAttribute("summaries",sums.entrySet().stream().map(e->new CurrencySummary(e.getKey(),e.getValue()[0],e.getValue()[1])).toList());
  m.addAttribute("pendingCount",quotes.stream().filter(d->"ISSUED".equals(d.getDisplayStatus())).count());return "portal/workspace";
 }
 @GetMapping("/admin/clients/{id}") public String client(@PathVariable Long id,Model m){profile(m,clients.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND)),true);m.addAttribute("activePage","clients");return "portal/profile";}
 @GetMapping("/client/{section:invoices|quotations}/{id}") public String view(Authentication a,@PathVariable String section,@PathVariable Long id,Model m){var d=owned(a,section,id);m.addAttribute("doc",d);m.addAttribute("razorpayEnabled",razorpay.enabled());m.addAttribute("activePage",section);m.addAttribute("section",section);m.addAttribute("payments",section.equals("invoices")?settlement.history(id):List.of());return "portal/document";}
 @PostMapping("/client/quotations/{id}/decision") public String decide(Authentication a,@PathVariable Long id,@RequestParam boolean accept,@RequestParam(defaultValue="") String reason,RedirectAttributes flash){owned(a,"quotations",id);try{settlement.decide(id,accept,reason);flash.addFlashAttribute("success","Decision recorded.");}catch(IllegalArgumentException e){flash.addFlashAttribute("error",e.getMessage());}return "redirect:/client/quotations/"+id;}
 @GetMapping("/client/{section:invoices|quotations}/{id}/pdf") public ResponseEntity<byte[]> download(Authentication a,@PathVariable String section,@PathVariable Long id){var d=owned(a,section,id);return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).cacheControl(CacheControl.noStore()).header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(d.getNumber().replaceAll("[^A-Za-z0-9_-]","_")+".pdf").build().toString()).body(pdf.render(d,section.equals("invoices")?settlement.history(id):List.of(),"classic".equals(pdfSettings.get().getPdfTemplate())));}
}
