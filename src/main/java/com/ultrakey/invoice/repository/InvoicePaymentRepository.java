package com.ultrakey.invoice.repository;
import com.ultrakey.invoice.entity.InvoicePayment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface InvoicePaymentRepository extends JpaRepository<InvoicePayment,Long>{
 List<InvoicePayment> findByDocumentIdOrderByPaymentDateDescIdDesc(Long id);
 boolean existsByRequestKey(String key);
}