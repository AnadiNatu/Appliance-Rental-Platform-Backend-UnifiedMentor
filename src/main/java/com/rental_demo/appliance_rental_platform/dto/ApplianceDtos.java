package com.rental.platform.dto;

import com.rental.platform.entity.BudgetTierConfig;
import com.rental.platform.entity.RentalPlanConfig;
import com.rental.platform.enums.*;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class ApplianceDtos {
    private ApplianceDtos() {}

    public record ApplianceRequest(
            @NotBlank String applianceName, String description, String brand, String modelNumber,
            @NotBlank String sku, String category, String subCategory, ApplianceType applianceType,
            String setDescription, String specifications, String imageUrl, String imagePublicId,
            Long furnitureVendorId, @PositiveOrZero Integer totalQuantity,
            @Positive Integer minimumRentalMonths, @Positive Integer maximumRentalMonths,
            List<RentalPlanConfig> rentalPlans, @PositiveOrZero BigDecimal securityDeposit,
            Boolean extensionAllowed, Integer minimumExtensionDays, Integer maximumExtensionDays,
            @PositiveOrZero BigDecimal extensionCharge, String termsAndConditions, Boolean returnAllowed,
            List<BudgetTierConfig> budgetTiers, Integer estimatedDeliveryMinDays,
            Integer estimatedDeliveryMaxDays, @PositiveOrZero BigDecimal deliveryCharge,
            Boolean isDeliveryAvailable, Boolean isPickupAvailable, Boolean isInventoryManaged,
            Boolean isAvailableForRental, Boolean isWishlistEnabled, Boolean isCartEnabled,
            Boolean isRentalEnabled, Boolean isExtensionEnabled, Boolean isReturnEnabled,
            Boolean isDeliveryEnabled) {}

    public record InventoryRequest(@NotNull @PositiveOrZero Integer totalQuantity) {}

    public record ControlsRequest(Boolean isActive, Boolean isPublished, Boolean isApproved,
                                  Boolean isAdminVerified, Boolean isFeatured, Boolean isBestSeller,
                                  Boolean isNewArrival) {}

    public record ApplianceResponse(
            Long id, String applianceName, String description, String brand, String modelNumber, String sku,
            String category, String subCategory, ApplianceType applianceType, String setDescription,
            String specifications, String imageUrl, Long supplierId, String supplierName,
            Long furnitureVendorId, Integer totalQuantity, Integer availableQuantity, Integer rentedQuantity,
            Integer reservedQuantity, StockStatus stockStatus, Integer minimumRentalMonths,
            Integer maximumRentalMonths, List<RentalPlanConfig> rentalPlans, BigDecimal securityDeposit,
            Boolean extensionAllowed, Integer minimumExtensionDays, Integer maximumExtensionDays,
            BigDecimal extensionCharge, String termsAndConditions, Boolean returnAllowed,
            List<BudgetTierConfig> budgetTiers, Integer estimatedDeliveryMinDays,
            Integer estimatedDeliveryMaxDays, BigDecimal deliveryCharge, Boolean isDeliveryAvailable,
            Boolean isPickupAvailable, Boolean isInventoryManaged, Boolean isAvailableForRental,
            Boolean isWishlistEnabled, Boolean isCartEnabled, Boolean isRentalEnabled,
            Boolean isExtensionEnabled, Boolean isReturnEnabled, Boolean isDeliveryEnabled,
            Boolean isFeatured, Boolean isBestSeller, Boolean isNewArrival, Boolean isActive,
            Boolean isPublished, Boolean isApproved, Boolean isAdminVerified, LocalDateTime createdAt,
            LocalDateTime updatedAt) implements Serializable {}
}
