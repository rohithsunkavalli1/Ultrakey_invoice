package com.ultrakey.invoice.controller;
import com.ultrakey.invoice.service.PortalAccessService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
@Controller @RequiredArgsConstructor
public class PortalAccessController {
 private final PortalAccessService access;
 private final com.ultrakey.invoice.service.NotificationService notifications;
 private final org.springframework.core.env.Environment env;
 @PostMapping("/admin/clients/{id}/access") public String manage(@PathVariable Long id,@RequestParam String action,RedirectAttributes flash){try{if(action.equals("invite")){String token=access.invite(id);if(notifications.invite(id,token))flash.addFlashAttribute("success","Account setup email queued for delivery.");else flash.addFlashAttribute("error","Email could not be queued. Check configuration or retry.");if(env.matchesProfiles("dev"))flash.addFlashAttribute("setupLink","/account/setup?token="+token);}else {access.action(id,action);flash.addFlashAttribute("success","Account access updated.");}}catch(IllegalArgumentException e){flash.addFlashAttribute("error",e.getMessage());}return "redirect:/admin/clients/"+id;}
 @GetMapping("/account/setup") public String setup(@RequestParam String token,Model m){m.addAttribute("token",token);return "auth/setup";}
 @PostMapping("/account/setup") public String save(@RequestParam String token,@RequestParam String password,Model m){try{access.setup(token,password);return "redirect:/login";}catch(IllegalArgumentException e){m.addAttribute("error",e.getMessage());m.addAttribute("token",token);return "auth/setup";}}
}
