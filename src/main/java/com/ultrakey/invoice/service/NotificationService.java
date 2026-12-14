package com.ultrakey.invoice.service;

import com.ultrakey.invoice.entity.BillingDocument;
import com.ultrakey.invoice.repository.ClientRepository;
import org.springframework.core.env.Environment;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.util.HtmlUtils;
import java.math.BigDecimal;

@Service
public class NotificationService {
    private final Environment env;
    private final ClientRepository clients;
    private final BusinessSettingsService settings;
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(NotificationService.class);

    public NotificationService(Environment env, ClientRepository clients, BusinessSettingsService settings) {
        this.env = env;
        this.clients = clients;
        this.settings = settings;
    }

    private String base() {
        return env.getProperty("APP_BASE_URL", "http://localhost:8080").replaceAll("/+$", "");
    }

    private String esc(String s) {
        return HtmlUtils.htmlEscape(s == null ? "" : s);
    }

    private final java.util.concurrent.ThreadPoolExecutor emailExecutor = new java.util.concurrent.ThreadPoolExecutor(2,
            2, 0L, java.util.concurrent.TimeUnit.MILLISECONDS, new java.util.concurrent.ArrayBlockingQueue<>(100),
            r -> {
                Thread t = new Thread(r, "ultrakey-email");
                t.setDaemon(true);
                return t;
            }, new java.util.concurrent.ThreadPoolExecutor.AbortPolicy());

    @jakarta.annotation.PreDestroy
    public void stopEmailExecutor() {
        emailExecutor.shutdown();
        try {
            if (!emailExecutor.awaitTermination(10, java.util.concurrent.TimeUnit.SECONDS))
                emailExecutor.shutdownNow();
        } catch (InterruptedException e) {
            emailExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    public boolean send(String to, String subject, String body, String link) {
        if (to == null || to.isBlank() || !mailConfigured())
            return false;
        try {
            emailExecutor.execute(() -> {
                if (deliver(to, subject, body, link))
                    log.info("Email delivery succeeded");
            });
            return true;
        } catch (java.util.concurrent.RejectedExecutionException e) {
            log.warn("Email queue full or stopped");
            return false;
        }
    }

    private boolean deliver(String to, String subject, String body, String link) {
        try {
            if ("brevo".equalsIgnoreCase(env.getProperty("MAIL_TRANSPORT", "smtp")))
                return deliverBrevo(to, subject, body, link);
            String user = env.getProperty("MAIL_USERNAME", "");
            String password = env.getProperty("MAIL_PASSWORD", "");
            if (user.isBlank() || password.isBlank() || to == null || to.isBlank())
                return false;
            var sender = new JavaMailSenderImpl();
            sender.setHost(env.getProperty("MAIL_HOST", "smtp.gmail.com"));
            sender.setPort(Integer.parseInt(env.getProperty("MAIL_PORT", "587")));
            sender.setUsername(user);
            sender.setPassword(password);
            var props = sender.getJavaMailProperties();
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.starttls.required", "true");
            props.put("mail.smtp.ssl.checkserveridentity", "true");
            props.put("mail.smtp.connectiontimeout", "5000");
            props.put("mail.smtp.timeout", "5000");
            props.put("mail.smtp.writetimeout", "5000");
            var msg = sender.createMimeMessage();
            var h = new MimeMessageHelper(msg, true, "UTF-8");
            h.setFrom(user);
            h.setTo(to);
            h.setSubject(subject);
            h.setText(body + "\n" + link,
                    "<div style='background:#f6f6f1;padding:24px;font-family:Arial;color:#344b36'><div style='background:white;padding:24px;border-radius:12px'><h2>Ultrakey.</h2><h3>"
                            + esc(subject) + "</h3><p>" + esc(body) + "</p><p><a href='" + esc(link)
                            + "' style='background:#344b36;color:white;padding:12px;border-radius:6px;text-decoration:none'>Open workspace</a></p></div></div>");
            sender.send(msg);
            return true;
        } catch (Exception e) {
            log.warn("Email delivery failed", e);
            return false;
        }
    }

    private boolean mailConfigured() {
        if ("brevo".equalsIgnoreCase(env.getProperty("MAIL_TRANSPORT", "smtp")))
            return !env.getProperty("BREVO_API_KEY", "").isBlank()
                    && !env.getProperty("BREVO_SENDER_EMAIL", "").isBlank();
        return !env.getProperty("MAIL_USERNAME", "").isBlank() && !env.getProperty("MAIL_PASSWORD", "").isBlank();
    }

    private final java.net.http.HttpClient brevoClient = java.net.http.HttpClient.newBuilder()
            .connectTimeout(java.time.Duration.ofSeconds(5)).build();

    private boolean deliverBrevo(String to, String subject, String body, String link) throws Exception {
        var payload = java.util.Map.of(
                "sender", java.util.Map.of("name", "Ultrakey", "email", env.getProperty("BREVO_SENDER_EMAIL", "")),
                "to", java.util.List.of(java.util.Map.of("email", to)),
                "subject", subject,
                "textContent", body + "\n" + link,
                "htmlContent", "<div style='font-family:Arial;color:#344b36'><h2>Ultrakey.</h2><h3>" + esc(subject)
                        + "</h3><p>" + esc(body) + "</p><p><a href='" + esc(link) + "'>Open workspace</a></p></div>");
        String json = new tools.jackson.databind.ObjectMapper().writeValueAsString(payload);
        var request = java.net.http.HttpRequest.newBuilder(java.net.URI.create("https://api.brevo.com/v3/smtp/email"))
                .timeout(java.time.Duration.ofSeconds(15))
                .header("api-key", env.getProperty("BREVO_API_KEY", ""))
                .header("Content-Type", "application/json")
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString(json)).build();
        int status = brevoClient.send(request, java.net.http.HttpResponse.BodyHandlers.discarding()).statusCode();
        if (status < 200 || status >= 300)
            log.warn("Brevo delivery failed: HTTP {}", status);
        return status >= 200 && status < 300;
    }

    public boolean invite(Long id, String token) {
        return clients.findById(id)
                .map(c -> send(c.getEmail(), "Set up your Ultrakey account",
                        "Choose your password using this private link. It expires in 24 hours.",
                        base() + "/account/setup?token=" + token))
                .orElse(false);
    }

    public boolean reminder(BillingDocument d) {
        return clients.findById(d.getClientId())
                .map(c -> send(c.getEmail(), "Payment reminder: " + d.getNumber(),
                        "Outstanding: " + d.getCurrency() + " " + d.getBalance() + ". Due: " + d.getDueDate(),
                        base() + "/client/invoices/" + d.getId()))
                .orElse(false);
    }

    public void document(BillingDocument d, String event, BigDecimal amount) {
        try {
            boolean decision = event.equals("Quotation decision");
            String to = decision ? settings.get().getEmail()
                    : clients.findById(d.getClientId()).map(c -> c.getEmail()).orElse(null);
            String section = d.getKind().equals("INVOICE") ? "invoices" : "quotations";
            String subject = event + ": " + d.getNumber();
            String body = d.getTitle() + ". " + (decision ? "Status: " + d.getStatus()
                    : amount != null
                            ? "Payment recorded: " + d.getCurrency() + " " + amount + ". Outstanding: " + d.getBalance()
                            : "Total: " + d.getCurrency() + " " + d.getTotal() + ". Due: " + d.getDueDate());
            String link = base() + (decision ? "/admin/" : "/client/") + section + "/" + d.getId();
            if (TransactionSynchronizationManager.isSynchronizationActive())
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        send(to, subject, body, link);
                    }
                });
            else
                send(to, subject, body, link);
        } catch (Exception e) {
            log.warn("Notification preparation failed: {}", e.getClass().getSimpleName());
        }
    }
}
