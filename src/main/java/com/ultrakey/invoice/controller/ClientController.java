package com.ultrakey.invoice.controller;

import com.ultrakey.invoice.entity.Client;
import com.ultrakey.invoice.service.ClientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/clients")
@RequiredArgsConstructor
public class ClientController {

    private final ClientService clientService;

    @InitBinder("client")
    public void configureBinding(WebDataBinder binder) {
        binder.setAllowedFields(
                "businessName", "firstName", "lastName", "email",
                "phone", "address", "gstin", "website", "notes",
                "paymentDueDays", "quotationValidDays", "billingFrequency");
    }

    @GetMapping
    public String list(
            @RequestParam(defaultValue = "") String q, @RequestParam java.util.Map<String,String> filters, Model model) {

        model.addAttribute("filters", filters);
        model.addAttribute("clients", clientService.search(q).stream()
        .filter(c -> FinanceController.match(String.valueOf(c.isActive()), filters.get("active")))
         .filter(c -> FinanceController.match(c.getBillingFrequency(), filters.get("frequency")))
 .filter(c -> FinanceController.match(c.getUser()==null?"NO":"YES", filters.get("portal"))).toList());
        model.addAttribute("q", q);
        model.addAttribute("activePage", "clients");

        return "admin/clients";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("client", new Client());
        return form(model, false, null);
    }

    @PostMapping("/new")
    public String create(
            @Valid @ModelAttribute("client") Client client,
            BindingResult result,
            @RequestParam(defaultValue = "false") boolean createLogin,
            @RequestParam(defaultValue = "") String password,
            Model model, RedirectAttributes redirect) {

        if (result.hasErrors()) {
            return form(model, false, null);
        }

        try {
            clientService.create(client, createLogin, password);
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            return form(model, false, null);
        }

        redirect.addFlashAttribute("success", "Client created successfully.");
        return "redirect:/admin/clients";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("client", clientService.find(id));
        return form(model, true, id);
    }

    @PostMapping("/{id}/edit")
    public String update(
            @PathVariable Long id,
            @Valid @ModelAttribute("client") Client client,
            BindingResult result,
            Model model, RedirectAttributes redirect) {

        if (result.hasErrors()) {
            return form(model, true, id);
        }

        try {
            clientService.update(id, client);
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            return form(model, true, id);
        }

        redirect.addFlashAttribute("success", "Client updated successfully.");
        return "redirect:/admin/clients";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Long id, RedirectAttributes redirect) {
        clientService.toggleActive(id);
        redirect.addFlashAttribute("success", "Client status updated.");
        return "redirect:/admin/clients";
    }

    private String form(Model model, boolean editing, Long clientId) {
        model.addAttribute("editing", editing);
        model.addAttribute("clientId", clientId);
        model.addAttribute("activePage", "clients");
        return "admin/client-form";
    }
}
