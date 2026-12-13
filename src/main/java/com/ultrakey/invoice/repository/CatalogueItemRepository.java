package com.ultrakey.invoice.repository;

import com.ultrakey.invoice.entity.CatalogueItem;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface CatalogueItemRepository
        extends JpaRepository<CatalogueItem, Long> {

    List<CatalogueItem> findByActiveTrueOrderByNameAsc();

    @Query("""
        SELECT i FROM CatalogueItem i
        WHERE LOWER(i.name) LIKE LOWER(CONCAT('%', :q, '%'))
        ORDER BY i.createdAt DESC
        """)
    List<CatalogueItem> search(@Param("q") String query);
}
