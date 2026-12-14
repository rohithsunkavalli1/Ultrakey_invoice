package com.ultrakey.invoice.controller;

import com.ultrakey.invoice.entity.BusinessSettings;
import com.ultrakey.invoice.service.BusinessSettingsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/settings")
@RequiredArgsConstructor
public class SettingsController {

    private final BusinessSettingsService service;

    @InitBinder("settings")
    public void bind(WebDataBinder binder) {
        binder.setAllowedFields(
                "businessName", "email", "phone", "address",
                "gstin", "website", "currency", "taxName",
                "taxRate", "taxInclusive", "invoicePrefix",
                "quotationPrefix", "invoiceDueDays",
                "quotationValidDays", "bankDetails",
                "paymentInstructions", "invoiceTerms",
                "quotationTerms", "footerText", "pdfTemplate", "financialYearStartMonth");
    }

    @GetMapping
    public String page(Model model) {
        model.addAttribute("settings", service.get());
        model.addAttribute("activePage", "settings");
        return "admin/settings";
    }

    @PostMapping
    public String save(
            @Valid @ModelAttribute("settings") BusinessSettings settings,
            BindingResult result,
            Model model, RedirectAttributes redirect) {

        if (result.hasErrors()) {
            model.addAttribute("activePage", "settings");
            return "admin/settings";
        }

        service.update(settings);
        redirect.addFlashAttribute("success", "Settings saved successfully.");
        return "redirect:/admin/settings";
    }
}
