# Ultrakey Invoice

A full-stack quotation and invoice management application built with Java and Spring Boot for the Ultrakey internship assignment.

**Live demo:** [ultrakey-invoice.onrender.com](https://ultrakey-invoice.onrender.com)

## Features

- Role-based admin and client workspaces with authentication and session management.
- Client management and reusable product/service catalogue.
- Quotation creation, acceptance, rejection and conversion into invoices.
- Invoice management, automatic numbering, configurable taxes, discounts and due dates.
- Manual partial and full payment recording and Razorpay test-mode payments.
- Modern and Classic PDF templates, business branding and document footers.
- Financial dashboard, reports, date and financial-year filters, search and CSV exports.
- Client account setup and password reset links, with email delivery through Brevo in production.

## Technology stack

| Layer | Technology |
| --- | --- |
| Backend | Java 21 target, Spring Boot, Spring MVC |
| Frontend | Thymeleaf, HTML, CSS, JavaScript, Lucide |
| Security | Spring Security, BCrypt |
| Persistence | Spring Data JPA, Hibernate, PostgreSQL |
| Database migrations | Flyway |
| PDF generation | OpenPDF |
| Payments | Razorpay (test mode) |
| Email | SMTP (local), Brevo API (production) |
| Build | Maven Wrapper |
| Deployment | Render, Neon PostgreSQL, Docker build on Render |

## Architecture

```mermaid
flowchart LR
    A[Admin / Client browser] --> B[Spring MVC and Security]
    B --> C[Business services]
    C --> D[JPA repositories]
    D --> E[(PostgreSQL / Neon)]
    C --> F[OpenPDF]
    C --> G[Razorpay test API]
    C --> H[SMTP / Brevo]
```

The application uses server-rendered pages and separates controllers, business services and persistence. Financial calculations are performed on the server. Client access is restricted to authorized records.

## Local development

Prerequisites: JDK 21 or compatible newer JDK, PostgreSQL, Git. Docker is not required for local development.

```powershell
git clone https://github.com/rohithsunkavalli1/Ultrakey_invoice.git
cd Ultrakey_invoice
Copy-Item .env.example .env
```

Create a PostgreSQL database named `ultrakey_invoice`. Edit `.env` with your local database credentials and initial administrator credentials. Configure payment and email credentials if testing those integrations.

```powershell
.\mvnw.cmd clean compile
.\mvnw.cmd spring-boot:run
```

Open http://localhost:8080. Flyway applies the database migrations automatically. Never commit `.env` or real credentials.

## Configuration

| Variable | Purpose |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `dev` locally, `prod` on Render |
| `DB_URL` | Production PostgreSQL JDBC URL |
| `DB_USERNAME`, `DB_PASSWORD` | Database credentials |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Initial administrator setup for a fresh database |
| `APP_BASE_URL` | Public base URL for generated account links |
| `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET` | Razorpay test credentials |
| `MAIL_TRANSPORT` | `smtp` or `brevo` |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` | SMTP configuration |
| `BREVO_API_KEY`, `BREVO_SENDER_EMAIL` | Production email configuration |

Refer to `.env.example` for the configuration template. Supply secrets through environment variables on the hosting platform.

## Production deployment

Render builds the repository using its Dockerfile and runs the Spring Boot application with the production profile. Neon provides the PostgreSQL database. Set the production JDBC URL and credentials, configure Brevo and Razorpay test credentials, and set `APP_BASE_URL` to the live HTTPS address. Render handles the container build; local Docker is unnecessary.

## Demonstration workflow

1. Sign in as administrator and configure business settings.
2. Create a client and catalogue items.
3. Create and issue a quotation.
4. Sign in as the client and accept the quotation.
5. Convert the quotation into an invoice and issue it.
6. Download the PDF and record a manual payment or demonstrate a Razorpay test payment.
7. Review dashboard totals, reports and CSV exports.

## Testing and limitations

Manual functional testing was reported completed on the deployed application. A clean-browser dashboard sample transferred approximately 98 kB across five requests and loaded in approximately 824 ms with caching disabled. This is a single observation, not a load test or performance guarantee.

- Razorpay is configured for demonstration in test mode, not real payments.
- Free hosting may introduce cold-start delays.
- Large-dataset performance and concurrent-user capacity have not been benchmarked.
- Scheduled reminders, advanced email-template customization, numbering suffix customization and translation settings remain future enhancements.
- Persistent email retry and payment webhook reconciliation are future improvements.

## Author

Sunkavalli Sai Prasanna Rohith — B.Tech Computer Science and Engineering.

Developed as an internship assignment demonstration. No production credentials or customer financial data should be published in this repository.
