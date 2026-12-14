package com.ultrakey.invoice.controller;
import com.ultrakey.invoice.service.BusinessLogoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.http.*;
@Controller @RequiredArgsConstructor
@RequestMapping("/admin/settings/logo")
public class BusinessLogoController {
 private final BusinessLogoService logos;
 @GetMapping public ResponseEntity<byte[]> image(){byte[] b=logos.get();return b==null?ResponseEntity.notFound().build():ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.IMAGE_PNG).body(b);}
 @PostMapping public String upload(@RequestParam("logo") MultipartFile file,RedirectAttributes r){try{logos.save(file);r.addFlashAttribute("success","Logo saved.");}catch(java.io.IOException|IllegalArgumentException e){r.addFlashAttribute("logoError","Choose a valid PNG or JPEG under 2 MB and 4096 pixels per side.");}return "redirect:/admin/settings";}
 @PostMapping("/remove") public String remove(RedirectAttributes r){logos.remove();r.addFlashAttribute("success","Logo removed.");return "redirect:/admin/settings";}
}
