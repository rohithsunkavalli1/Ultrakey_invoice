package com.ultrakey.invoice.entity;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
@Entity @Table(name="billing_documents") @Getter @Setter
public class BillingDocument {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 private String kind, number, title, currency, taxName, status;
 private Long clientId;
 private Long sourceQuotationId;
 private BigDecimal paidAmount=BigDecimal.ZERO;
 private String declineReason;
 public BigDecimal getBalance(){return total.subtract(paidAmount);}
 public String getDisplayStatus(){
  if("ISSUED".equals(status)){
   if("QUOTATION".equals(kind))return dueDate.isBefore(LocalDate.now(java.time.ZoneId.of("Asia/Kolkata")))?"EXPIRED":"ISSUED";
   if(getBalance().signum()==0)return "PAID";
   if(dueDate.isBefore(LocalDate.now(java.time.ZoneId.of("Asia/Kolkata"))))return "OVERDUE";
   return paidAmount.signum()>0?"PARTIAL":"UNPAID";
  }return status;
 }
 @Column(columnDefinition="TEXT") private String description, terms, businessSnapshot, clientSnapshot;
 private BigDecimal taxRate, discountPercent, subtotal, discount, tax, total;
 private boolean taxInclusive;
 private LocalDate issueDate, dueDate;
 @Version private Long version;
 @OneToMany(cascade=CascadeType.ALL, orphanRemoval=true, fetch=FetchType.LAZY)
 @JoinColumn(name="document_id",nullable=false) @OrderColumn(name="position")
 private List<BillingLine> lines=new ArrayList<>();
}
