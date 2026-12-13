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
 @PostMapping("/admin/clients/{id}/access") public String manage(@PathVariable Long id,@RequestParam String action,RedirectAttributes flash){try{if(action.equals("invite"))flash.addFlashAttribute("setupLink","/account/setup?token="+access.invite(id));else {access.action(id,action);flash.addFlashAttribute("success","Account access updated.");}}catch(IllegalArgumentException e){flash.addFlashAttribute("error",e.getMessage());}return "redirect:/admin/clients/"+id;}
 @GetMapping("/account/setup") public String setup(@RequestParam String token,Model m){m.addAttribute("token",token);return "auth/setup";}
 @PostMapping("/account/setup") public String save(@RequestParam String token,@RequestParam String password,Model m){try{access.setup(token,password);return "redirect:/login";}catch(IllegalArgumentException e){m.addAttribute("error",e.getMessage());m.addAttribute("token",token);return "auth/setup";}}
}
