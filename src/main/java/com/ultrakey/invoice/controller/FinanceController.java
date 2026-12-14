package com.ultrakey.invoice.controller;

import com.ultrakey.invoice.entity.*;
import com.ultrakey.invoice.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.stream.*;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin")
public class FinanceController {
    private final BillingDocumentRepository documents;
    private final InvoicePaymentRepository payments;
    private final ClientRepository clients;

    static int page(Map<String, String> f, int size) {
        try {
            return Math.max(0, Math.min(Integer.parseInt(f.getOrDefault("page", "0")), Math.max(0, (size - 1) / 25)));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static boolean match(String v, String wanted) {
        return wanted == null || wanted.isBlank() || wanted.equals(v);
    }

    static boolean date(LocalDate d, Map<String, String> f) {
        try {
            return (f.getOrDefault("from", "").isBlank() || !d.isBefore(LocalDate.parse(f.get("from"))))
                    && (f.getOrDefault("to", "").isBlank() || !d.isAfter(LocalDate.parse(f.get("to"))));
        } catch (java.time.DateTimeException e) {
            return false;
        }
    }

    static Comparator<BillingDocument> ordering(String sort) {
        return switch (Objects.toString(sort, "")) {
            case "oldest" -> Comparator.comparing(BillingDocument::getIssueDate).thenComparing(BillingDocument::getId);
            case "due" -> Comparator.comparing(BillingDocument::getDueDate).thenComparing(BillingDocument::getId);
            case "title" -> Comparator.comparing(BillingDocument::getTitle, String.CASE_INSENSITIVE_ORDER).thenComparing(BillingDocument::getId);
            default -> Comparator.comparing(BillingDocument::getIssueDate).thenComparing(BillingDocument::getId).reversed();
        };
    }
    static List<BillingDocument> filter(List<BillingDocument> docs, Map<String, String> f) {
        String q = f.getOrDefault("q", "").trim().toLowerCase(Locale.ROOT);
        return docs.stream()
                .filter(d -> (d.getTitle() + " " + d.getNumber() + " " + d.getClientSnapshot()).toLowerCase(Locale.ROOT)
                        .contains(q))
                .filter(d -> match(d.getDisplayStatus(), f.get("status"))
                        && match(String.valueOf(d.getClientId()), f.get("client"))
                        && match(d.getCurrency(), f.get("currency"))
                        && match(d.getSourceQuotationId() == null ? "DIRECT" : "QUOTATION", f.get("source"))
                        && date(d.getIssueDate(), f)
                        && date(d.getDueDate(), Map.of("from", f.getOrDefault("dueFrom", ""), "to", f.getOrDefault("dueTo", ""))))
                .sorted(ordering(f.get("sort"))).toList();
    }

    public record Summary(String currency, BigDecimal billed, BigDecimal paid, BigDecimal outstanding,
            BigDecimal overdue) {
    }

    public record PaymentRow(InvoicePayment payment, BillingDocument doc) {
    }

    public record ClientReceipt(Long id, String name, BigDecimal amount) {}

    public record MonthRow(String month, BigDecimal billed, BigDecimal received) {
    }

    private BigDecimal sum(List<BillingDocument> ds, java.util.function.Function<BillingDocument, BigDecimal> fn) {
        return ds.stream().map(fn).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @GetMapping({ "/dashboard", "/reports", "/payments" })
    public String dashboard(jakarta.servlet.http.HttpServletRequest req, @RequestParam Map<String, String> f, Model m) {
        String view = req.getRequestURI().endsWith("/payments") ? "payments"
                : req.getRequestURI().endsWith("/reports") ? "reports" : "dashboard";
        var all = documents.findAll();
        var byId = all.stream().collect(Collectors.toMap(BillingDocument::getId, d -> d));
        var inv = filter(
                all.stream().filter(d -> "INVOICE".equals(d.getKind()) && "ISSUED".equals(d.getStatus())).toList(), f);
        var quotes = filter(all.stream().filter(d -> "QUOTATION".equals(d.getKind())).toList(), f);
        var rows = payments.findAll().stream().filter(p -> byId.containsKey(p.getDocumentId()))
                .map(p -> new PaymentRow(p, byId.get(p.getDocumentId())))
                .filter(r -> date(r.payment().getPaymentDate(), f) && match(r.doc().getCurrency(), f.get("currency"))
                        && match(String.valueOf(r.doc().getClientId()), f.get("client"))
                        && match(r.payment().getMethod(), f.get("method"))
                        && (r.doc().getNumber() + " " + r.doc().getClientSnapshot() + " " + r.payment().getReference())
                                .toLowerCase(Locale.ROOT).contains(f.getOrDefault("q", "").toLowerCase(Locale.ROOT)))
                .sorted(Comparator.comparing((PaymentRow r) -> r.payment().getPaymentDate()).reversed()).toList();
        var groups = inv.stream()
                .collect(Collectors.groupingBy(BillingDocument::getCurrency, TreeMap::new, Collectors.toList()));
        var summaries = new ArrayList<Summary>();
        groups.forEach((c,
                ds) -> summaries.add(new Summary(c, sum(ds, BillingDocument::getTotal),
                        sum(ds, BillingDocument::getPaidAmount), sum(ds, BillingDocument::getBalance),
                        sum(ds.stream().filter(d -> "OVERDUE".equals(d.getDisplayStatus())).toList(),
                                BillingDocument::getBalance))));
        var trend = new TreeMap<String, BigDecimal[]>();
        for (var d : inv) trend.computeIfAbsent(d.getCurrency()+" / "+YearMonth.from(d.getIssueDate()), k -> new BigDecimal[]{BigDecimal.ZERO,BigDecimal.ZERO})[0] = trend.get(d.getCurrency()+" / "+YearMonth.from(d.getIssueDate()))[0].add(d.getTotal());
        for (var r : rows) {
            var a = trend.computeIfAbsent(r.doc().getCurrency()+" / "+YearMonth.from(r.payment().getPaymentDate()), k -> new BigDecimal[]{BigDecimal.ZERO,BigDecimal.ZERO});
            a[1] = a[1].add(r.payment().getAmount());
        }
        var clientNames = new HashMap<Long, String>();
        for (var c : clients.findAll()) clientNames.put(c.getId(), c.getBusinessName());
        var receipts = new TreeMap<String, Map<Long, BigDecimal>>();
        for (var r : rows) receipts.computeIfAbsent(r.doc().getCurrency(), k -> new HashMap<>())
                .merge(r.doc().getClientId(), r.payment().getAmount(), BigDecimal::add);
        var topClients = new TreeMap<String, List<ClientReceipt>>();
        receipts.forEach((currency, totals) -> topClients.put(currency, totals.entrySet().stream()
                .sorted(Map.Entry.<Long, BigDecimal>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .limit(5).map(e -> new ClientReceipt(e.getKey(), clientNames.getOrDefault(e.getKey(), "Client #" + e.getKey()), e.getValue())).toList()));
        long accepted = quotes.stream().filter(d -> Set.of("ACCEPTED", "CONVERTED").contains(d.getStatus())).count();
        long rejected = quotes.stream().filter(d -> "REJECTED".equals(d.getStatus())).count();
        long converted = quotes.stream().filter(d -> "CONVERTED".equals(d.getStatus())).count();
        m.addAttribute("acceptanceRate", accepted + rejected == 0 ? "N/A" : Math.round(100.0 * accepted / (accepted + rejected)) + "%");
        m.addAttribute("conversionRate", accepted == 0 ? "N/A" : Math.round(100.0 * converted / accepted) + "%");
        m.addAttribute("topClients", topClients);
        var trendMax = new TreeMap<String, BigDecimal>();
        trend.forEach((key, values) -> trendMax.merge(key.split(" / ")[0], values[0].max(values[1]).max(BigDecimal.ONE), BigDecimal::max));
        m.addAttribute("trendMax", trendMax);
        m.addAttribute("trend", trend);
        m.addAttribute("methods", payments.findAll().stream().map(InvoicePayment::getMethod).filter(Objects::nonNull).distinct().sorted().toList());
        m.addAttribute("summaries", summaries);
        m.addAttribute("invoiceCount", inv.size());
        m.addAttribute("quoteCount", quotes.size());
        m.addAttribute("acceptedCount",
                quotes.stream().filter(d -> Set.of("ACCEPTED", "CONVERTED").contains(d.getStatus())).count());
        m.addAttribute("convertedCount", quotes.stream().filter(d -> "CONVERTED".equals(d.getStatus())).count());
        m.addAttribute("statuses", inv.stream().collect(
                Collectors.groupingBy(BillingDocument::getDisplayStatus, TreeMap::new, Collectors.counting())));
        m.addAttribute("recent", inv);
        m.addAttribute("recentQuotes", quotes);
        m.addAttribute("rows", rows);
        m.addAttribute("filterClients", clients.findAll());
        m.addAttribute("filters", f);
        m.addAttribute("activePage", view);
        return "admin/finance";
    }

    static String cell(Object v) {
        String s = Objects.toString(v, "");
        if (!s.isEmpty() && ("=+-@\t\r\n".indexOf(s.charAt(0)) >= 0 || s.stripLeading().matches("^[=+@-].*")))
            s = "'" + s;
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    @GetMapping("/exports/{section}")
    public ResponseEntity<byte[]> export(@PathVariable String section, @RequestParam Map<String, String> f) {
        if ("payments".equals(section)) {
            var byId = documents.findAll().stream().collect(Collectors.toMap(BillingDocument::getId, d -> d));
            StringBuilder csv = new StringBuilder("Date,Invoice,Currency,Amount,Method,Reference\r\n");
            for (var p : payments.findAll()) {
                var d = byId.get(p.getDocumentId());
                if (d == null || !date(p.getPaymentDate(), f) || !match(d.getCurrency(), f.get("currency")) || !match(String.valueOf(d.getClientId()), f.get("client")) || !match(p.getMethod(), f.get("method")) || !(d.getNumber()+" "+d.getClientSnapshot()+" "+p.getReference()).toLowerCase(Locale.ROOT).contains(f.getOrDefault("q", "").toLowerCase(Locale.ROOT))) continue;
                csv.append(Stream.of(p.getPaymentDate(),d.getNumber(),d.getCurrency(),p.getAmount(),p.getMethod(),p.getReference()).map(FinanceController::cell).collect(Collectors.joining(","))).append("\r\n");
            }
            return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=payments.csv").contentType(MediaType.parseMediaType("text/csv;charset=UTF-8")).body(csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
        if (!Set.of("invoices", "quotations").contains(section))
            return ResponseEntity.notFound().build();
        StringBuilder b = new StringBuilder("Number,Title,Client,Currency,Issue date,Due date,Status,Total,Paid\r\n");
        for (var d : filter(documents.findByKindOrderByIdDesc(section.equals("invoices") ? "INVOICE" : "QUOTATION"),
                f)) {
            b.append(Stream
                    .of(d.getNumber(), d.getTitle(), d.getClientSnapshot(), d.getCurrency(), d.getIssueDate(),
                            d.getDueDate(), d.getDisplayStatus(), d.getTotal(), d.getPaidAmount())
                    .map(FinanceController::cell).collect(Collectors.joining(","))).append("\r\n");
        }
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + section + ".csv")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(b.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}
