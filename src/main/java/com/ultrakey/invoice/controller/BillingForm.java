package com.ultrakey.invoice.controller;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
@Getter @Setter public class BillingForm {
 @NotNull private Long clientId;
 private Long version;
 @NotBlank @Size(max=200) private String title;
 @Size(max=10000) private String description, terms;
 @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) @NotNull private LocalDate issueDate=LocalDate.now(java.time.ZoneId.of("Asia/Kolkata"));
 @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) private LocalDate dueDate;
 @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer=3,fraction=2) private BigDecimal discountPercent=BigDecimal.ZERO;
 @Valid @NotEmpty @Size(max=50) private List<Line> lines=new ArrayList<>();
 @Getter @Setter public static class Line {
  @NotBlank @Size(max=200) private String title;
  @Size(max=2000) private String description;
  @NotNull @DecimalMin("0.001") @Digits(integer=9,fraction=3) private BigDecimal quantity=BigDecimal.ONE;
  @NotNull @DecimalMin("0") @Digits(integer=10,fraction=2) private BigDecimal rate=BigDecimal.ZERO;
  @NotNull @DecimalMin("-100") @DecimalMax("100") @Digits(integer=3,fraction=2) private BigDecimal adjustmentPercent=BigDecimal.ZERO;
  private boolean taxable=true;
 }
}
