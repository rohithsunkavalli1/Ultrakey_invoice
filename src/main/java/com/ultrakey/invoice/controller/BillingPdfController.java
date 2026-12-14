package com.ultrakey.invoice.controller;
import com.ultrakey.invoice.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
@Controller @RequiredArgsConstructor
public class BillingPdfController {
 private final BillingService billing;
 private final SettlementService settlement;
 private final BillingPdfService pdf;
 private final BusinessSettingsService settings;
 @GetMapping("/admin/{section:invoices|quotations}/{id}/pdf")
 public ResponseEntity<byte[]> download(@PathVariable String section,@PathVariable Long id){
  String template=settings.get().getPdfTemplate();
  var d=billing.find(section.equals("invoices")?"INVOICE":"QUOTATION",id);
  var bytes=pdf.render(d,section.equals("invoices")?settlement.history(id):List.of(),template.equals("classic"));
  return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).cacheControl(CacheControl.noStore()).header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(d.getNumber().replaceAll("[^A-Za-z0-9_-]","_")+".pdf").build().toString()).body(bytes);
 }
}