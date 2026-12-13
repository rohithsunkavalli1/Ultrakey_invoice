package com.ultrakey.invoice.controller;

import com.ultrakey.invoice.entity.CatalogueItem;
import com.ultrakey.invoice.service.CatalogueService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/catalogue")
@RequiredArgsConstructor
public class CatalogueController {

    private final CatalogueService service;

    @InitBinder("item")
    public void bind(WebDataBinder binder) {
        binder.setAllowedFields(
                "name", "description", "itemType",
                "unit", "rate", "taxable");
    }

    @GetMapping
    public String list(
            @RequestParam(defaultValue = "") String q, @RequestParam java.util.Map<String,String> filters,
            Model model) {

        model.addAttribute("filters", filters);
        model.addAttribute("items", service.search(q).stream()
        .filter(c -> FinanceController.match(String.valueOf(c.isActive()), filters.get("active")))
         .filter(c -> FinanceController.match(c.getItemType(), filters.get("type")))
 .filter(c -> FinanceController.match(String.valueOf(c.isTaxable()), filters.get("taxable"))).toList());
        model.addAttribute("q", q);
        model.addAttribute("activePage", "catalogue");
        return "admin/catalogue";
    }

    @GetMapping("/new")
    public String newItem(Model model) {
        model.addAttribute("item", new CatalogueItem());
        return form(model, false, null);
    }

    @PostMapping("/new")
    public String create(
            @Valid @ModelAttribute("item") CatalogueItem item,
            BindingResult result,
            Model model, RedirectAttributes redirect) {

        if (result.hasErrors()) {
            return form(model, false, null);
        }

        service.create(item);
        redirect.addFlashAttribute("success", "Item created successfully.");
        return "redirect:/admin/catalogue";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        model.addAttribute("item", service.find(id));
        return form(model, true, id);
    }

    @PostMapping("/{id}/edit")
    public String update(
            @PathVariable Long id,
            @Valid @ModelAttribute("item") CatalogueItem item,
            BindingResult result,
            Model model, RedirectAttributes redirect) {

        if (result.hasErrors()) {
            return form(model, true, id);
        }

        service.update(id, item);
        redirect.addFlashAttribute("success", "Item updated successfully.");
        return "redirect:/admin/catalogue";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Long id,
                         RedirectAttributes redirect) {
        service.toggle(id);
        redirect.addFlashAttribute("success", "Item status updated.");
        return "redirect:/admin/catalogue";
    }

    private String form(Model model, boolean editing, Long itemId) {
        model.addAttribute("editing", editing);
        model.addAttribute("itemId", itemId);
        model.addAttribute("activePage", "catalogue");
        return "admin/catalogue-form";
    }
}
