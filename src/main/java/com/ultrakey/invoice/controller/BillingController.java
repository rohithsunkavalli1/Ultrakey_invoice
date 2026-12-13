package com.ultrakey.invoice.controller;
import com.ultrakey.invoice.entity.*;
import com.ultrakey.invoice.repository.*;
import com.ultrakey.invoice.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
@Controller @RequiredArgsConstructor @RequestMapping("/admin/{section:invoices|quotations}")
public class BillingController {
 private final BillingService service;
 private final SettlementService settlement;
 private final ClientRepository clients;
 private final CatalogueItemRepository catalogue;
 private final BusinessSettingsService settings;
 @InitBinder("form") void binder(WebDataBinder b){b.setAutoGrowCollectionLimit(50);b.setAllowedFields("clientId","version","title","description","terms","issueDate","dueDate","discountPercent","lines[*].title","lines[*].description","lines[*].quantity","lines[*].rate","lines[*].adjustmentPercent","lines[*].taxable");}
 private String kind(String section){return section.equals("invoices")?"INVOICE":"QUOTATION";}
 private void common(Model m,String section){m.addAttribute("activePage",section);m.addAttribute("section",section);m.addAttribute("baseUrl","/admin/"+section);m.addAttribute("label",section.equals("invoices")?"Invoice":"Quotation");}
 @GetMapping public String list(@PathVariable String section,@RequestParam Map<String,String> filters,Model m){common(m,section);var docs=FinanceController.filter(service.list(kind(section)),filters);int page=FinanceController.page(filters,docs.size());m.addAttribute("documents",docs.subList(page*25,Math.min(docs.size(),page*25+25)));m.addAttribute("page",page);m.addAttribute("pages",Math.max(1,(docs.size()+24)/25));m.addAttribute("filters",filters);m.addAttribute("q",filters.getOrDefault("q",""));m.addAttribute("filterClients",clients.findAll());m.addAttribute("accepted",section.equals("invoices")?settlement.accepted():List.of());return "admin/billing-list";}
 private String form(Model m,String section,BillingForm f,Long id){common(m,section);m.addAttribute("form",f);m.addAttribute("documentId",id);m.addAttribute("clients",clients.findAll().stream().filter(Client::isActive).toList());m.addAttribute("catalogue",catalogue.findByActiveTrueOrderByNameAsc());m.addAttribute("settings",settings.get());return "admin/billing-form";}
 @GetMapping("/new") public String create(@PathVariable String section,Model m){var f=new BillingForm();f.getLines().add(new BillingForm.Line());var s=settings.get();f.setTerms(section.equals("invoices")?s.getInvoiceTerms():s.getQuotationTerms());return form(m,section,f,null);}
 @GetMapping("/{id}/edit") public String edit(@PathVariable String section,@PathVariable Long id,Model m){var d=service.find(kind(section),id);if(!"DRAFT".equals(d.getStatus()))return "redirect:/admin/"+section+"/"+id;var f=new BillingForm();f.setVersion(d.getVersion());f.setClientId(d.getClientId());f.setTitle(d.getTitle());f.setDescription(d.getDescription());f.setTerms(d.getTerms());f.setIssueDate(d.getIssueDate());f.setDueDate(d.getDueDate());f.setDiscountPercent(d.getDiscountPercent());for(var l:d.getLines()){var x=new BillingForm.Line();x.setTitle(l.getTitle());x.setDescription(l.getDescription());x.setQuantity(l.getQuantity());x.setRate(l.getRate());x.setAdjustmentPercent(l.getAdjustmentPercent());x.setTaxable(l.isTaxable());f.getLines().add(x);}return form(m,section,f,id);}
 @PostMapping({"/new","/{id}/edit"}) public String save(@PathVariable String section,@PathVariable(required=false) Long id,@Valid @ModelAttribute("form") BillingForm f,BindingResult errors,Model m,RedirectAttributes flash){if(errors.hasErrors())return form(m,section,f,id);try{var d=service.save(kind(section),id,f);flash.addFlashAttribute("success","Draft saved.");return "redirect:/admin/"+section+"/"+d.getId();}catch(IllegalArgumentException|org.springframework.dao.DataIntegrityViolationException|org.springframework.dao.OptimisticLockingFailureException e){m.addAttribute("error",e instanceof IllegalArgumentException?e.getMessage():"Conflicting or invalid data. Reload and try again.");return form(m,section,f,id);}}
 @GetMapping("/{id}") public String view(@PathVariable String section,@PathVariable Long id,Model m){common(m,section);m.addAttribute("doc",service.find(kind(section),id));m.addAttribute("payments",settlement.history(id));m.addAttribute("paymentKey",UUID.randomUUID().toString());m.addAttribute("today",java.time.LocalDate.now(java.time.ZoneId.of("Asia/Kolkata")));return "admin/billing-view";}
 @PostMapping("/{id}/{action:issue|cancel}") public String action(@PathVariable String section,@PathVariable Long id,@PathVariable String action,RedirectAttributes flash){try{if(action.equals("issue"))service.issue(kind(section),id);else service.cancel(kind(section),id);flash.addFlashAttribute("success","Document updated.");}catch(IllegalArgumentException|org.springframework.dao.OptimisticLockingFailureException e){flash.addFlashAttribute("error","Document cannot be updated. Reload and check its status.");}return "redirect:/admin/"+section+"/"+id;}
}
