package com.ultrakey.invoice.service;

import com.ultrakey.invoice.entity.*;
import com.ultrakey.invoice.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ClientService {

    private final ClientRepository clientRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public List<Client> search(String query) {
        return clientRepository.search(query == null ? "" : query.trim());
    }

    public Client find(Long id) {
        return clientRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Client not found"));
    }

    @Transactional
    public void create(Client client, boolean createLogin, String password) {

        client.setId(null);
        client.setUser(null);
        client.setActive(true);
        client.setEmail(client.getEmail().trim().toLowerCase(Locale.ROOT));

        if (createLogin) {
            if (password == null || password.length() < 8
                    || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
                throw new IllegalArgumentException(
                        "Password must contain at least 8 characters and at most 72 UTF-8 bytes.");
            }

            if (userRepository.existsByEmailIgnoreCase(client.getEmail())) {
                throw new IllegalArgumentException(
                        "An account already exists with this email.");
            }

            User user = new User();
            user.setFullName(client.getBusinessName());
            user.setEmail(client.getEmail());
            user.setPasswordHash(passwordEncoder.encode(password));
            user.setRole(Role.CLIENT);
            user.setEnabled(true);

            client.setUser(userRepository.save(user));
        }

        clientRepository.save(client);
    }

    @Transactional
    public void update(Long id, Client input) {

        Client client = find(id);
        String email = input.getEmail().trim().toLowerCase(Locale.ROOT);

        if (client.getUser() != null
                && !client.getEmail().equalsIgnoreCase(email)) {
            throw new IllegalArgumentException(
                    "Email cannot be changed while a client login is linked.");
        }

        client.setBusinessName(input.getBusinessName());
        client.setFirstName(input.getFirstName());
        client.setLastName(input.getLastName());
        client.setEmail(email);
        client.setPhone(input.getPhone());
        client.setAddress(input.getAddress());
        client.setGstin(input.getGstin());
        client.setWebsite(input.getWebsite());
        client.setNotes(input.getNotes());
        client.setPaymentDueDays(input.getPaymentDueDays());
        client.setQuotationValidDays(input.getQuotationValidDays());
        client.setBillingFrequency(input.getBillingFrequency());
    }

    @Transactional
    public void toggleActive(Long id) {
        Client client = find(id);
        client.setActive(!client.isActive());

        if (client.getUser() != null) {
            client.getUser().setEnabled(client.isActive() && !client.isPortalBlocked());
        }
    }
}
