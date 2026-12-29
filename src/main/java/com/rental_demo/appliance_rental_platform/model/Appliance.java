package com.rental_demo.appliance_rental_platform.model;

import com.rental_demo.appliance_rental_platform.config.BudgetTierConfig;
import com.rental_demo.appliance_rental_platform.config.RentalPlanConfig;
import com.rental_demo.appliance_rental_platform.model.enums.ApplianceType;
import com.rental_demo.appliance_rental_platform.model.enums.StockStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "appliances" , indexes = {
        @Index(name = "idx_appliance_sku", columnList = "sku"),
        @Index(name = "idx_appliance_category", columnList = "category"),
        @Index(name = "idx_appliance_stock", columnList = "stock_status"),
})
@Getter
@Setter
public class Appliance {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private Long id;

    // BASIC INFORMATION
    @Column(nullable = false)
    private String applianceName;
    @Column(columnDefinition = "text")
    private String description;
    private String brand;
    private String modelNumber;
    @Column(nullable = false, unique = true)
    private String sku;
    private String category;
    private String subCategory;
    @Enumerated(EnumType.STRING)
    private ApplianceType applianceType;
    @Column(columnDefinition = "text")
    private String setDescription;
    @Column(columnDefinition = "text")
    private String specifications;
    private String imageUrl;
    private String imagePublicId;

    // 2. SUPPLIER AND VENDOR
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    private Users supplier;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "furniture_vendor_id")
    private Users furnitureVendor;

    // INVENTORY MANAGEMENT
    @Column(nullable = false)
    private Integer totalQuantity = 0;
    @Column(nullable = false)
    private Integer availableQuantity = 0;
    @Column(nullable = false)
    private Integer rentedQuantity = 0;
    @Column(nullable = false)
    private Integer reservedQuantity = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StockStatus stockStatus = StockStatus.OUT_OF_STOCK;
    private Boolean isInventoryManaged = true;
    private Boolean isAvailableForRental = true;

    // Optimistic locking for concurrent inventory updates
    @Version
    private Long version;

    //RENTAL CONFIGURATION
    private Integer minimumRentalMonths;
    private Integer maximumRentalMonths;

    // Multiple rental plans stored as PostgreSQL JSONB
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<RentalPlanConfig> rentalPlans = new ArrayList<>();
    private BigDecimal securityDeposit = BigDecimal.ZERO;
    private Boolean extensionAllowed = true;
    private Integer minimumExtensionDays;
    private Integer maximumExtensionDays;
    private BigDecimal extensionCharge = BigDecimal.ZERO;
    @Column(columnDefinition = "text")
    private String termsAndConditions;
    private Boolean returnAllowed = true;

    // 5. MONTHLY BUDGET / TIERED PRICING
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<BudgetTierConfig> budgetTiers = new ArrayList<>();

    // 6. DELIVERY INFORMATION
    private Integer estimatedDeliveryMinDays;
    private Integer estimatedDeliveryMaxDays;
    private BigDecimal deliveryCharge = BigDecimal.ZERO;
    private Boolean isDeliveryAvailable = true;
    private Boolean isPickupAvailable = true;

    // CUSTOMER FEATURE CONTROLS
    private Boolean isWishlistEnabled = true;
    private Boolean isCartEnabled = true;
    private Boolean isRentalEnabled = true;
    private Boolean isExtensionEnabled = true;
    private Boolean isReturnEnabled = true;
    private Boolean isDeliveryEnabled = true;

    //PRODUCT TAGS
    private Boolean isFeatured = false;
    private Boolean isBestSeller = false;
    private Boolean isNewArrival = false;

    //ADMIN CONTROLS
    private Boolean isActive = true;
    private Boolean isPublished = false;
    private Boolean isApproved = false;
    private Boolean isAdminVerified = false;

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