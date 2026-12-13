package com.ultrakey.invoice.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class HomeController {

    @GetMapping("/")
    public String home(Authentication authentication) {

        boolean admin = authentication.getAuthorities()
                .stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        return admin
                ? "redirect:/admin/dashboard"
                : "redirect:/client/dashboard";
    }

    @GetMapping("/admin/dashboard")
    @ResponseBody
    public String adminDashboard() {
        return "Ultrakey Invoice - Admin authentication successful";
    }

    @GetMapping("/client/dashboard")
    @ResponseBody
    public String clientDashboard() {
        return "Ultrakey Invoice - Client authentication successful";
    }
}