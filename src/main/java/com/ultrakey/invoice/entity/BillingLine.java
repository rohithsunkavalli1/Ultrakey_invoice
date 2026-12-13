package com.ultrakey.invoice.entity;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
@Entity @Table(name="billing_lines") @Getter @Setter
public class BillingLine {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 private String title;
 @Column(columnDefinition="TEXT") private String description;
 private BigDecimal quantity, rate, adjustmentPercent;
 private boolean taxable;
}
