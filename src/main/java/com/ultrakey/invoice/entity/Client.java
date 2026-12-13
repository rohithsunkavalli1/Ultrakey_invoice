package com.ultrakey.invoice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;

@Entity
@Table(name = "clients")
@Getter
@Setter
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", unique = true)
    private User user;

    @NotBlank
    @Size(max = 200)
    @Column(name = "business_name", nullable = false, length = 200)
    private String businessName;

    @Size(max = 100)
    private String firstName;

    @Size(max = 100)
    private String lastName;

    @NotBlank
    @Email
    @Size(max = 255)
    @Column(nullable = false)
    private String email;

    @Size(max = 30)
    private String phone;

    @Column(columnDefinition = "TEXT")
    private String address;

    @Size(max = 15)
    private String gstin;

    @Size(max = 255)
    private String website;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(nullable = false)
    private boolean active = true;
    @Column(nullable = false)
    private boolean portalBlocked = false;

    @Min(0)
    @Max(3650)
    private Integer paymentDueDays;

    @Min(0)
    @Max(3650)
    private Integer quotationValidDays;

    @NotBlank
    @Pattern(regexp = "ONE_TIME|MONTHLY|QUARTERLY|YEARLY")
    @Column(nullable = false, length = 20)
    private String billingFrequency = "ONE_TIME";

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
