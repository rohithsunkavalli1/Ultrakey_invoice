package com.ultrakey.invoice.controller;
import com.ultrakey.invoice.service.SettlementService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDate;
@Controller @RequiredArgsConstructor @RequestMapping("/admin")
public class SettlementController {
 private final SettlementService service;
 @PostMapping("/quotations/{id}/decision") public String decide(@PathVariable Long id,@RequestParam boolean accept,@RequestParam(defaultValue="") String reason,RedirectAttributes f){try{service.decide(id,accept,reason);f.addFlashAttribute("success","Quotation updated.");}catch(IllegalArgumentException e){f.addFlashAttribute("error",e.getMessage());}return "redirect:/admin/quotations/"+id;}
 @PostMapping("/quotations/{id}/convert") public String convert(@PathVariable Long id,RedirectAttributes f){try{Long invoice=service.convert(id);f.addFlashAttribute("success","Invoice draft created from quotation.");return "redirect:/admin/invoices/"+invoice;}catch(IllegalArgumentException|org.springframework.dao.DataIntegrityViolationException e){f.addFlashAttribute("error","Conversion failed: check quotation, client and numbering settings.");return "redirect:/admin/quotations/"+id;}}
 @PostMapping("/invoices/{id}/payment") public String pay(@PathVariable Long id,@RequestParam String amount,@RequestParam String date,@RequestParam String method,@RequestParam(defaultValue="") String reference,@RequestParam(defaultValue="") String notes,@RequestParam String key,RedirectAttributes f){try{service.pay(id,new BigDecimal(amount),LocalDate.parse(date),method,reference,notes,key);f.addFlashAttribute("success","Payment recorded.");}catch(IllegalArgumentException|java.time.DateTimeException|org.springframework.dao.DataIntegrityViolationException e){f.addFlashAttribute("error",e instanceof IllegalArgumentException?e.getMessage():"Invalid date or conflicting payment.");}return "redirect:/admin/invoices/"+id;}
}