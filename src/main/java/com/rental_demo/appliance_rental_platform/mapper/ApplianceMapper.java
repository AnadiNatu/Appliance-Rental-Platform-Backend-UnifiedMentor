package com.rental.platform.mapper;

import com.rental.platform.dto.ApplianceDtos.*;
import com.rental.platform.entity.Appliance;
import com.rental.platform.entity.Users;
import com.rental.platform.enums.StockStatus;
import java.util.function.Consumer;
import org.springframework.stereotype.Component;

@Component
public class ApplianceMapper {

    public Appliance toEntity(ApplianceRequest r, Users supplier, Users vendor) {
        Appliance a = new Appliance();
        update(a, r, vendor, false);
        a.setSupplier(supplier);
        int total = r.totalQuantity() == null ? 0 : r.totalQuantity();
        a.setTotalQuantity(total);
        a.setAvailableQuantity(total);
        syncStock(a);
        return a;
    }

    /** partial = true for PATCH. Fields with entity defaults are never overwritten with null. */
    public void update(Appliance a, ApplianceRequest r, Users vendor, boolean partial) {
        set(r.applianceName(), a::setApplianceName, partial);
        set(r.description(), a::setDescription, partial);
        set(r.brand(), a::setBrand, partial);
        set(r.modelNumber(), a::setModelNumber, partial);
        set(r.sku(), a::setSku, partial);
        set(r.category(), a::setCategory, partial);
        set(r.subCategory(), a::setSubCategory, partial);
        set(r.applianceType(), a::setApplianceType, partial);
        set(r.setDescription(), a::setSetDescription, partial);
        set(r.specifications(), a::setSpecifications, partial);
        set(r.imageUrl(), a::setImageUrl, partial);
        set(r.imagePublicId(), a::setImagePublicId, partial);
        set(vendor, a::setFurnitureVendor, partial);
        set(r.minimumRentalMonths(), a::setMinimumRentalMonths, partial);
        set(r.maximumRentalMonths(), a::setMaximumRentalMonths, partial);
        set(r.minimumExtensionDays(), a::setMinimumExtensionDays, partial);
        set(r.maximumExtensionDays(), a::setMaximumExtensionDays, partial);
        set(r.termsAndConditions(), a::setTermsAndConditions, partial);
        set(r.estimatedDeliveryMinDays(), a::setEstimatedDeliveryMinDays, partial);
        set(r.estimatedDeliveryMaxDays(), a::setEstimatedDeliveryMaxDays, partial);

        ifPresent(r.rentalPlans(), a::setRentalPlans);
        ifPresent(r.budgetTiers(), a::setBudgetTiers);
        ifPresent(r.securityDeposit(), a::setSecurityDeposit);
        ifPresent(r.extensionCharge(), a::setExtensionCharge);
        ifPresent(r.deliveryCharge(), a::setDeliveryCharge);
        ifPresent(r.extensionAllowed(), a::setExtensionAllowed);
        ifPresent(r.returnAllowed(), a::setReturnAllowed);
        ifPresent(r.isDeliveryAvailable(), a::setIsDeliveryAvailable);
        ifPresent(r.isPickupAvailable(), a::setIsPickupAvailable);
        ifPresent(r.isInventoryManaged(), a::setIsInventoryManaged);
        ifPresent(r.isAvailableForRental(), a::setIsAvailableForRental);
        ifPresent(r.isWishlistEnabled(), a::setIsWishlistEnabled);
        ifPresent(r.isCartEnabled(), a::setIsCartEnabled);
        ifPresent(r.isRentalEnabled(), a::setIsRentalEnabled);
        ifPresent(r.isExtensionEnabled(), a::setIsExtensionEnabled);
        ifPresent(r.isReturnEnabled(), a::setIsReturnEnabled);
        ifPresent(r.isDeliveryEnabled(), a::setIsDeliveryEnabled);
    }

    public void controls(Appliance a, ControlsRequest r) {
        ifPresent(r.isActive(), a::setIsActive);
        ifPresent(r.isPublished(), a::setIsPublished);
        ifPresent(r.isApproved(), a::setIsApproved);
        ifPresent(r.isAdminVerified(), a::setIsAdminVerified);
        ifPresent(r.isFeatured(), a::setIsFeatured);
        ifPresent(r.isBestSeller(), a::setIsBestSeller);
        ifPresent(r.isNewArrival(), a::setIsNewArrival);
    }

    public void deactivate(Appliance a) {
        a.setIsActive(false);
        a.setIsPublished(false);
    }

    // ----- inventory movements -----
    public void totalQuantity(Appliance a, int total) {
        a.setTotalQuantity(total);
        a.setAvailableQuantity(total - a.getRentedQuantity() - a.getReservedQuantity());
        syncStock(a);
    }

    public void reserve(Appliance a, int q) {
        a.setAvailableQuantity(a.getAvailableQuantity() - q);
        a.setReservedQuantity(a.getReservedQuantity() + q);
        syncStock(a);
    }

    public void unreserve(Appliance a, int q) { reserve(a, -q); }

    public void reservedToRented(Appliance a, int q) {
        a.setReservedQuantity(a.getReservedQuantity() - q);
        a.setRentedQuantity(a.getRentedQuantity() + q);
    }

    /** Unusable units are written off instead of going back to stock. */
    public void returned(Appliance a, int q, boolean usable) {
        a.setRentedQuantity(a.getRentedQuantity() - q);
        if (usable) a.setAvailableQuantity(a.getAvailableQuantity() + q);
        else a.setTotalQuantity(a.getTotalQuantity() - q);
        syncStock(a);
    }

    private void syncStock(Appliance a) {
        a.setStockStatus(a.getAvailableQuantity() > 0 ? StockStatus.IN_STOCK : StockStatus.OUT_OF_STOCK);
    }

    public ApplianceResponse toResponse(Appliance a) {
        Users s = a.getSupplier();
        Users v = a.getFurnitureVendor();
        return new ApplianceResponse(a.getId(), a.getApplianceName(), a.getDescription(), a.getBrand(),
                a.getModelNumber(), a.getSku(), a.getCategory(), a.getSubCategory(), a.getApplianceType(),
                a.getSetDescription(), a.getSpecifications(), a.getImageUrl(),
                s == null ? null : s.getId(), s == null ? null : s.getFirstName(),
                v == null ? null : v.getId(), a.getTotalQuantity(), a.getAvailableQuantity(),
                a.getRentedQuantity(), a.getReservedQuantity(), a.getStockStatus(), a.getMinimumRentalMonths(),
                a.getMaximumRentalMonths(), a.getRentalPlans(), a.getSecurityDeposit(), a.getExtensionAllowed(),
                a.getMinimumExtensionDays(), a.getMaximumExtensionDays(), a.getExtensionCharge(),
                a.getTermsAndConditions(), a.getReturnAllowed(), a.getBudgetTiers(),
                a.getEstimatedDeliveryMinDays(), a.getEstimatedDeliveryMaxDays(), a.getDeliveryCharge(),
                a.getIsDeliveryAvailable(), a.getIsPickupAvailable(), a.getIsInventoryManaged(),
                a.getIsAvailableForRental(), a.getIsWishlistEnabled(), a.getIsCartEnabled(),
                a.getIsRentalEnabled(), a.getIsExtensionEnabled(), a.getIsReturnEnabled(),
                a.getIsDeliveryEnabled(), a.getIsFeatured(), a.getIsBestSeller(), a.getIsNewArrival(),
                a.getIsActive(), a.getIsPublished(), a.getIsApproved(), a.getIsAdminVerified(),
                a.getCreatedAt(), a.getUpdatedAt());
    }

    private <T> void set(T value, Consumer<T> setter, boolean partial) {
        if (value != null || !partial) setter.accept(value);
    }

    private <T> void ifPresent(T value, Consumer<T> setter) {
        if (value != null) setter.accept(value);
    }
}
