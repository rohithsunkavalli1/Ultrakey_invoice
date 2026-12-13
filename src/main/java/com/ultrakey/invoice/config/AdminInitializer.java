package com.ultrakey.invoice.config;

import com.ultrakey.invoice.entity.Role;
import com.ultrakey.invoice.entity.User;
import com.ultrakey.invoice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    @Override
    public void run(String... args) {

        String email = environment.getProperty("ADMIN_EMAIL");
        String password = environment.getProperty("ADMIN_PASSWORD");

        if (email == null || email.isBlank()
                || password == null || password.isBlank()) {
            return;
        }

        if (!userRepository.existsByEmailIgnoreCase(email)) {

            User admin = new User();
            admin.setFullName("Administrator");
            admin.setEmail(email.trim().toLowerCase(java.util.Locale.ROOT));
            admin.setPasswordHash(passwordEncoder.encode(password));
            admin.setRole(Role.ADMIN);
            admin.setEnabled(true);

            userRepository.save(admin);
        }
    }
}