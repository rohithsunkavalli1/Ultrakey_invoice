package com.ultrakey.invoice.repository;
import com.ultrakey.invoice.entity.BillingDocument;
import org.springframework.data.jpa.repository.*;
import java.util.*;
public interface BillingDocumentRepository extends JpaRepository<BillingDocument,Long> {
 boolean existsByNumber(String number);
 Optional<BillingDocument> findBySourceQuotationId(Long id);
 @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
 @Query("select d from BillingDocument d where d.id = :id and d.kind = :kind")
 Optional<BillingDocument> lockDocument(@org.springframework.data.repository.query.Param("id") Long id,@org.springframework.data.repository.query.Param("kind") String kind);
 List<BillingDocument> findByKindOrderByIdDesc(String kind);
 @EntityGraph(attributePaths="lines") Optional<BillingDocument> findByIdAndKind(Long id,String kind);
    List<BillingDocument> findByClientIdAndKindOrderByIdDesc(Long clientId,String kind);
}
