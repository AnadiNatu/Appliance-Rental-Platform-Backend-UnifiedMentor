package com.rental.platform.mapper;

import com.rental.platform.dto.RentalDtos.*;
import com.rental.platform.entity.*;
import com.rental.platform.enums.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class RentalMapper {

    public Rental toEntity(RentalRequest r, Users customer, Appliance a, RentalPlanConfig plan) {
        Rental x = new Rental();
        x.setRentalReferenceNumber("RNT-" + UUID.randomUUID().toString().substring(0, 13).toUpperCase());
        x.setCustomer(customer);
        x.setAppliance(a);
        x.setBookingDate(LocalDateTime.now());
        x.setTotalAmountPaid(BigDecimal.ZERO);
        x.setDiscountAmount(BigDecimal.ZERO);
        x.setExtensionAllowed(yes(a.getExtensionAllowed()) && yes(a.getIsExtensionEnabled()));
        x.setReturnAllowed(yes(a.getReturnAllowed()) && yes(a.getIsReturnEnabled()));
        applyPlan(x, r, a, plan);
        return x;
    }

    /** Snapshots plan and prices; used on create and PUT. */
    public void applyPlan(Rental x, RentalRequest r, Appliance a, RentalPlanConfig plan) {
        BigDecimal qty = BigDecimal.valueOf(r.quantity());
        x.setQuantity(r.quantity());
        x.setSelectedPlanName(plan.getPlanName());
        x.setRentalDurationMonths(plan.getDurationMonths());
        x.setMonthlyRent(plan.getMonthlyRent().multiply(qty));
        x.setSecurityDeposit(nz(a.getSecurityDeposit()).multiply(qty));
        x.setDeliveryCharge(yes(a.getIsDeliveryEnabled()) ? nz(a.getDeliveryCharge()) : BigDecimal.ZERO);
        x.setRentalStartDate(r.rentalStartDate());
        x.setExpectedReturnDate(r.rentalStartDate().plusMonths(plan.getDurationMonths()));
        x.setTotalRentalAmount(x.getMonthlyRent().multiply(BigDecimal.valueOf(plan.getDurationMonths()))
                .add(x.getSecurityDeposit()).add(x.getDeliveryCharge()));
        balance(x);
    }

    public void status(Rental x, RentalStatus status, String remarks) {
        x.setRentalStatus(status);
        if (remarks != null) x.setAdminRemarks(remarks);
    }

    public void cancel(Rental x) {
        x.setRentalStatus(RentalStatus.CANCELLED);
        x.setOutstandingAmount(BigDecimal.ZERO);
        if (x.getTotalAmountPaid().signum() > 0) {
            x.setRefundAmount(x.getTotalAmountPaid());
            x.setRefundStatus(RefundStatus.PENDING);
        }
    }

    public void payment(Rental x, BigDecimal amount) {
        x.setTotalAmountPaid(x.getTotalAmountPaid().add(amount));
        x.setIsPaymentVerified(true);
        balance(x);
    }

    public void paymentFailed(Rental x) { x.setPaymentStatus(PaymentStatus.FAILED); }

    public void refund(Rental x, RefundStatus status) {
        x.setRefundStatus(status);
        if (status != RefundStatus.COMPLETED && status != RefundStatus.PARTIALLY_REFUNDED) return;
        x.setPaymentStatus(x.getRefundAmount().compareTo(x.getTotalAmountPaid()) < 0
                ? PaymentStatus.PARTIALLY_REFUNDED : PaymentStatus.REFUNDED);
        x.setDepositStatus(x.getRefundAmount().compareTo(x.getSecurityDeposit()) < 0
                ? DepositStatus.PARTIALLY_REFUNDED : DepositStatus.REFUNDED);
    }

    public void deposit(Rental x, DepositStatus status) { x.setDepositStatus(status); }

    public void requestExtension(Rental x, ExtensionRequest r) {
        x.setRentalStatus(RentalStatus.EXTENSION_PENDING);
        x.setExtensionStatus(ExtensionStatus.PENDING);
        x.setRequestedExtensionDays(r.days());
        x.setExtensionRemarks(r.remarks());
        x.setExtensionRequestDate(LocalDateTime.now());
    }

    public void decideExtension(Rental x, ExtensionDecision d, BigDecimal charge) {
        x.setRentalStatus(RentalStatus.ACTIVE);
        x.setExtensionStatus(d.approved() ? ExtensionStatus.APPROVED : ExtensionStatus.REJECTED);
        if (d.remarks() != null) x.setExtensionRemarks(d.remarks());
        if (!d.approved()) return;
        x.setExtensionApprovalDate(LocalDateTime.now());
        x.setExtensionCount(x.getExtensionCount() + 1);
        x.setExtendedReturnDate(x.getExpectedReturnDate().plusDays(x.getRequestedExtensionDays()));
        x.setExpectedReturnDate(x.getExtendedReturnDate());
        x.setExtensionCharge(nz(x.getExtensionCharge()).add(nz(charge)));
        x.setTotalRentalAmount(x.getTotalRentalAmount().add(nz(charge)));
        balance(x);
    }

    public void requestReturn(Rental x, String remarks) {
        x.setRentalStatus(RentalStatus.RETURN_REQUESTED);
        x.setReturnStatus(ReturnStatus.REQUESTED);
        x.setReturnRequestDate(LocalDateTime.now());
        x.setReturnRemarks(remarks);
    }

    public void updateReturn(Rental x, ReturnUpdate r) {
        x.setReturnStatus(r.status());
        if (r.condition() != null) x.setReturnCondition(r.condition());
        if (r.damageCharge() != null) x.setDamageCharge(r.damageCharge());
        if (r.remarks() != null) x.setReturnRemarks(r.remarks());
        if (r.status() == ReturnStatus.REJECTED) x.setRentalStatus(RentalStatus.ACTIVE);
        if (r.status() != ReturnStatus.COMPLETED) return;

        x.setRentalStatus(RentalStatus.COMPLETED);
        x.setReturnDate(LocalDate.now());
        x.setActualReturnDate(LocalDate.now());
        BigDecimal refund = x.getSecurityDeposit()
                .subtract(nz(x.getDamageCharge()))
                .subtract(x.getOutstandingAmount())
                .max(BigDecimal.ZERO);
        x.setRefundAmount(refund);
        x.setRefundStatus(refund.signum() > 0 ? RefundStatus.PENDING : RefundStatus.NOT_INITIATED);
        x.setDepositStatus(refund.signum() > 0 ? DepositStatus.PENDING : DepositStatus.WITHHELD);
    }

    public RentalResponse toResponse(Rental x) {
        return new RentalResponse(x.getId(), x.getRentalReferenceNumber(), x.getCustomer().getId(),
                x.getCustomer().getFirstName(), x.getAppliance().getId(), x.getAppliance().getApplianceName(),
                x.getQuantity(), x.getSelectedPlanName(), x.getRentalDurationMonths(), x.getMonthlyRent(),
                x.getSecurityDeposit(), x.getDeliveryCharge(), x.getDiscountAmount(), x.getTotalRentalAmount(),
                x.getTotalAmountPaid(), x.getOutstandingAmount(), x.getPaymentStatus(), x.getRefundStatus(),
                x.getBookingDate(), x.getRentalStartDate(), x.getExpectedReturnDate(), x.getActualReturnDate(),
                x.getRentalStatus(), x.getExtensionStatus(), x.getExtensionCount(), x.getRequestedExtensionDays(),
                x.getExtensionCharge(), x.getExtendedReturnDate(), x.getExtensionRemarks(), x.getReturnStatus(),
                x.getReturnCondition(), x.getReturnRemarks(), x.getDamageCharge(), x.getRefundAmount(),
                x.getDepositStatus(), x.getIsPaymentVerified(), x.getAdminRemarks(), x.getCreatedAt(),
                x.getUpdatedAt());
    }

    private void balance(Rental x) {
        BigDecimal due = x.getTotalRentalAmount().subtract(x.getTotalAmountPaid()).max(BigDecimal.ZERO);
        x.setOutstandingAmount(due);
        x.setPaymentStatus(x.getTotalAmountPaid().signum() == 0 ? PaymentStatus.PENDING
                : due.signum() == 0 ? PaymentStatus.PAID : PaymentStatus.PARTIALLY_PAID);
    }

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
    private static boolean yes(Boolean v) { return Boolean.TRUE.equals(v); }
}
