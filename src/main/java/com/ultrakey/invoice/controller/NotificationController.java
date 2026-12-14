package com.ultrakey.invoice.controller;
import com.ultrakey.invoice.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
@Controller @RequiredArgsConstructor
public class NotificationController {
 private final BillingService billing; private final NotificationService notifications;
 @PostMapping("/admin/invoices/{id}/reminder") public String reminder(@PathVariable Long id,RedirectAttributes flash){var d=billing.find("INVOICE",id);if(!"ISSUED".equals(d.getStatus())||d.getBalance().signum()<=0)flash.addFlashAttribute("error","Only outstanding issued invoices can be reminded.");else if(notifications.reminder(d))flash.addFlashAttribute("success","Payment reminder queued for delivery.");else flash.addFlashAttribute("error","Email could not be queued. Check configuration or retry.");return "redirect:/admin/invoices/"+id;}
}
