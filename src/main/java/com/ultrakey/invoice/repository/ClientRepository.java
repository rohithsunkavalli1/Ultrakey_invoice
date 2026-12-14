package com.ultrakey.invoice.repository;

import com.ultrakey.invoice.entity.Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ClientRepository extends JpaRepository<Client, Long> {

    long countByActiveTrue();

    @Query("""
        SELECT c FROM Client c
        WHERE LOWER(c.businessName) LIKE LOWER(CONCAT('%', :q, '%'))
        OR LOWER(c.email) LIKE LOWER(CONCAT('%', :q, '%'))
        ORDER BY c.createdAt DESC, c.id DESC
        """)
    List<Client> search(@Param("q") String query);
    java.util.Optional<com.ultrakey.invoice.entity.Client> findByUser_IdAndActiveTrue(Long userId);
}
