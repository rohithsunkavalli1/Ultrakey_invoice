package com.ultrakey.invoice.entity;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
@Entity @Table(name="invoice_payments") @Getter @Setter
public class InvoicePayment {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 private Long documentId;
 private BigDecimal amount;
 private LocalDate paymentDate;
 private String method,reference,notes,requestKey;
}