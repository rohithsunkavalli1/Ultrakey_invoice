package com.ultrakey.invoice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Entity
@Table(name = "business_settings")
@Getter
@Setter
public class BusinessSettings {

    @Id
    private Long id;

    @Min(1) @Max(12)
    @Column(nullable = false)
    private int financialYearStartMonth = 4;

    @NotBlank
    @Pattern(regexp = "modern|classic")
    @Column(length = 10, nullable = false)
    private String pdfTemplate = "modern";

    @NotBlank
    @Size(max = 200)
    private String businessName;

    @Email
    @Size(max = 255)
    private String email;

    @Size(max = 30)
    private String phone;

    @Column(columnDefinition = "TEXT")
    private String address;

    @Size(max = 15)
    private String gstin;

    @Size(max = 255)
    private String website;

    @NotBlank
    @Pattern(regexp = "[A-Z]{3}")
    @Column(length = 3)
    private String currency;

    @NotBlank
    @Size(max = 50)
    private String taxName;

    @NotNull
    @DecimalMin("0")
    @DecimalMax("100")
    @Digits(integer = 3, fraction = 2)
    @Column(precision = 5, scale = 2)
    private BigDecimal taxRate;

    private boolean taxInclusive;

    @NotBlank
    @Size(max = 20)
    private String invoicePrefix;

    @NotBlank
    @Size(max = 20)
    private String quotationPrefix;

    private Long nextInvoiceNumber;
    private Long nextQuotationNumber;

    @Min(0)
    @Max(3650)
    private int invoiceDueDays;

    @Min(0)
    @Max(3650)
    private int quotationValidDays;

    @Column(columnDefinition = "TEXT")
    private String bankDetails;

    @Column(columnDefinition = "TEXT")
    private String paymentInstructions;

    @Column(columnDefinition = "TEXT")
    private String invoiceTerms;

    @Column(columnDefinition = "TEXT")
    private String quotationTerms;

    @Column(columnDefinition = "TEXT")
    private String footerText;
}
