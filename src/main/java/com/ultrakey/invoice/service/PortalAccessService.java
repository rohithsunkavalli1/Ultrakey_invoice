package com.ultrakey.invoice.service;
import com.ultrakey.invoice.entity.*;
import com.ultrakey.invoice.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.security.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
@Service @RequiredArgsConstructor
public class PortalAccessService {
 private final ClientRepository clients;
 private final UserRepository users;
 private final PasswordEncoder encoder;
 private final JdbcTemplate jdbc;
 private final SessionRegistry sessions;
 private Client client(Long id){return clients.findById(id).orElseThrow();}
 private void revoke(String email){for(Object p:sessions.getAllPrincipals()) if(p instanceof UserDetails u && u.getUsername().equalsIgnoreCase(email)) sessions.getAllSessions(p,false).forEach(s->s.expireNow());}
 private String hash(String token){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));}catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
 private String random(){byte[] b=new byte[32];new SecureRandom().nextBytes(b);return Base64.getUrlEncoder().withoutPadding().encodeToString(b);}
 @Transactional public String invite(Long id){var c=client(id);if(!c.isActive()||c.isPortalBlocked())throw new IllegalArgumentException("Restore or unblock the client first.");var u=c.getUser();if(u==null){if(users.existsByEmailIgnoreCase(c.getEmail()))throw new IllegalArgumentException("Email already linked to an account.");u=new User();u.setEmail(c.getEmail());u.setFullName(c.getBusinessName().substring(0,Math.min(150,c.getBusinessName().length())));u.setRole(Role.CLIENT);u.setPasswordHash(encoder.encode(random()));u.setEnabled(false);c.setUser(users.saveAndFlush(u));}String token=random();jdbc.update("INSERT INTO portal_tokens(user_id,token_hash,expires_at) VALUES (?,?,CURRENT_TIMESTAMP + INTERVAL '24 hours') ON CONFLICT(user_id) DO UPDATE SET token_hash=EXCLUDED.token_hash,expires_at=EXCLUDED.expires_at",u.getId(),hash(token));return token;}
 @Transactional public void action(Long id,String action){var c=client(id);var u=c.getUser();if(u==null)throw new IllegalArgumentException("No portal account.");switch(action){case "block" -> {c.setPortalBlocked(true);u.setEnabled(false);jdbc.update("DELETE FROM portal_tokens WHERE user_id=?",u.getId());}case "unblock" -> {c.setPortalBlocked(false);u.setEnabled(c.isActive());}case "logout" -> {}default -> throw new IllegalArgumentException("Unknown action.");}revoke(u.getEmail());}
 @Transactional public void setup(String token,String password){if(password==null||password.length()<12||password.getBytes(StandardCharsets.UTF_8).length>72)throw new IllegalArgumentException("Use 12 or more characters, at most 72 UTF-8 bytes.");var ids=jdbc.query("DELETE FROM portal_tokens WHERE token_hash=? AND expires_at>CURRENT_TIMESTAMP RETURNING user_id",(r,n)->r.getLong(1),hash(token));if(ids.size()!=1)throw new IllegalArgumentException("Invalid or expired link.");var u=users.findById(ids.get(0)).orElseThrow();var c=clients.findByUser_IdAndActiveTrue(u.getId()).orElseThrow(()->new IllegalArgumentException("Account unavailable."));if(c.isPortalBlocked()||u.getRole()!=Role.CLIENT)throw new IllegalArgumentException("Account unavailable.");u.setPasswordHash(encoder.encode(password));u.setEnabled(true);revoke(u.getEmail());}
}
