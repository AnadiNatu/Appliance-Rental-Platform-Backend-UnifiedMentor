package com.rental_demo.appliance_rental_platform.model;

import com.rental_demo.appliance_rental_platform.model.enums.*;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "rentals", indexes = {
                @Index(name = "idx_rental_reference", columnList = "rental_reference_number"),
                @Index(name = "idx_rental_customer", columnList = "customer_id"),
                @Index(name = "idx_rental_appliance", columnList = "appliance_id"),})
@Getter
@Setter
public class Rental {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private Long id;

    //RENTAL IDENTIFICATION
    @Column(nullable = false, unique = true)
    private String rentalReferenceNumber;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Users customer;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "appliance_id", nullable = false)
    private Appliance appliance;
    @Column(nullable = false)
    private Integer quantity = 1;

    //RENTAL PLAN SNAPSHOT
    private String selectedPlanName;
    private Integer rentalDurationMonths;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal monthlyRent;
    private BigDecimal securityDeposit;
    private BigDecimal deliveryCharge;
    private BigDecimal discountAmount;
    private BigDecimal totalRentalAmount;
    private BigDecimal totalAmountPaid;
    private BigDecimal outstandingAmount;

    //PAYMENT MANAGEMENT
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;
    @Enumerated(EnumType.STRING)
    private RefundStatus refundStatus = RefundStatus.NOT_INITIATED;

    //RENTAL DURATION
    private LocalDateTime bookingDate;
    private LocalDate rentalStartDate;
    private LocalDate expectedReturnDate;
    private LocalDate actualReturnDate;

    //RENTAL WORKFLOW
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RentalStatus rentalStatus = RentalStatus.PENDING_APPROVAL;

    //EXTENSION MANAGEMENT
    @Enumerated(EnumType.STRING)
    private ExtensionStatus extensionStatus = ExtensionStatus.NOT_REQUESTED;
    private Integer extensionCount = 0;
    private Integer requestedExtensionDays;
    private BigDecimal extensionCharge = BigDecimal.ZERO;
    private LocalDate extendedReturnDate;
    @Column(columnDefinition = "text")
    private String extensionRemarks;
    private LocalDateTime extensionRequestDate;
    private LocalDateTime extensionApprovalDate;

    //RETURN MANAGEMENT
    @Enumerated(EnumType.STRING)
    private ReturnStatus returnStatus = ReturnStatus.NOT_REQUESTED;
    private LocalDateTime returnRequestDate;
    private LocalDate returnDate;
    @Enumerated(EnumType.STRING)
    private ReturnCondition returnCondition;
    @Column(columnDefinition = "text")
    private String returnRemarks;
    private BigDecimal damageCharge = BigDecimal.ZERO;
    private BigDecimal refundAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    private DepositStatus depositStatus = DepositStatus.NOT_REFUNDED;

    //RENTAL POLICY SNAPSHOT / ADMIN CONTROLS
    private Boolean cancellationAllowed = true;
    private Boolean extensionAllowed = true;
    private Boolean returnAllowed = true;
    private Boolean isPaymentVerified = false;
    private String adminRemarks;

    //AUDIT INFORMATION
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}