package com.ultrakey.invoice.controller;
import com.ultrakey.invoice.repository.*;
import com.ultrakey.invoice.entity.Role;
import com.ultrakey.invoice.service.RazorpayService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.Map;
@RestController @RequiredArgsConstructor @RequestMapping("/client/invoices/{id}/razorpay")
public class RazorpayController {
 private final RazorpayService service; private final UserRepository users; private final ClientRepository clients;
 private Long owner(Authentication a){var u=users.findByEmailIgnoreCase(a.getName()).filter(x->x.isEnabled()&&x.getRole()==Role.CLIENT).orElseThrow(()->new ResponseStatusException(HttpStatus.FORBIDDEN));return clients.findByUser_IdAndActiveTrue(u.getId()).orElseThrow(()->new ResponseStatusException(HttpStatus.FORBIDDEN)).getId();}
 @PostMapping("/order") public Map<String,Object> order(Authentication a,@PathVariable Long id,@RequestParam BigDecimal amount){return service.create(id,owner(a),amount);}
 @PostMapping("/verify") public Map<String,String> verify(Authentication a,@PathVariable Long id,@RequestParam String order,@RequestParam String payment,@RequestParam String signature){return Map.of("status",service.verify(id,owner(a),order,payment,signature));}
 @ExceptionHandler(IllegalArgumentException.class) public ResponseEntity<Map<String,String>> invalid(IllegalArgumentException e){return ResponseEntity.badRequest().body(Map.of("error",e.getMessage()));}
 @ExceptionHandler(org.springframework.web.client.RestClientException.class) public ResponseEntity<Map<String,String>> gateway(){return ResponseEntity.status(502).body(Map.of("error","Gateway unavailable. Check test credentials and Razorpay dashboard before retrying."));}
}
