package com.ultrakey.invoice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean public org.springframework.security.core.session.SessionRegistry sessionRegistry() { return new org.springframework.security.core.session.SessionRegistryImpl(); }
    @Bean public org.springframework.security.web.session.HttpSessionEventPublisher sessionEvents() { return new org.springframework.security.web.session.HttpSessionEventPublisher(); }
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, org.springframework.security.core.session.SessionRegistry registry)
            throws Exception {

        http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/account/setup", "/css/**", "/js/**",
                        "/images/**", "/favicon.ico")
                .permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/client/**").hasRole("CLIENT")
                .anyRequest().authenticated());

        http.formLogin(login -> login
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .defaultSuccessUrl("/", true)
                .failureUrl("/login?error")
                .permitAll());

        http.logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .permitAll());

        http.sessionManagement(s -> s.maximumSessions(-1).sessionRegistry(registry));
        return http.build();
    }
}