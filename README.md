# Ultrakey Invoice

A Spring Boot quotation and invoice management application with administrator and client workspaces.

## Features
- Client and catalogue management, sequential invoice and quotation numbering
- Quotation acceptance, rejection and conversion to invoices
- Partial and full payments, Razorpay test-mode checkout
- PDF templates, business logo, configurable financial year, analytics and CSV exports
- Role-based access, client account setup and asynchronous email notifications

## Stack
Java 21, Spring Boot, Spring Security, Thymeleaf, PostgreSQL, Flyway, Maven, OpenPDF and Razorpay.

## Local development
Create a PostgreSQL database named `ultrakey_invoice`. Copy `.env.example` to `.env` and configure credentials privately. Run `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`). Open http://localhost:8080. Flyway manages schema migrations. Set initial admin credentials for an empty database.

## Deployment
The Dockerfile builds a Java 21 executable JAR. Configure a Render Docker web service and a separate Neon PostgreSQL database. For migration, restore the local database including Flyway history before starting the service. Set `SPRING_PROFILES_ACTIVE=prod`, `DB_URL` (JDBC URL with SSL), `DB_USERNAME`, `DB_PASSWORD`, and `APP_BASE_URL` (public HTTPS URL). Existing migrated admin accounts retain their passwords. Configure Razorpay test credentials and `MAIL_TRANSPORT=brevo`, `BREVO_API_KEY`, `BREVO_SENDER_EMAIL` for cloud email. Local SMTP remains the default. Never commit credentials or database exports.

## Limitations
Demo deployment uses test payments. Email dispatch is asynchronous and in-memory, without durable retries. Free hosting can sleep. Production readiness requires further security, payment reconciliation and operational testing.

Live demo URL: pending deployment.
