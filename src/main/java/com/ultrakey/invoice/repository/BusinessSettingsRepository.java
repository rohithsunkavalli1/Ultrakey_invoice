package com.ultrakey.invoice.repository;

import com.ultrakey.invoice.entity.BusinessSettings;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.util.Optional;

public interface BusinessSettingsRepository
        extends JpaRepository<BusinessSettings, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM BusinessSettings s WHERE s.id = 1")
    Optional<BusinessSettings> lockSettings();
}
