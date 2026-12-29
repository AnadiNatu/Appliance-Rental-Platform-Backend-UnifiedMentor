package com.rental.platform.dto;

import com.rental.platform.enums.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class RentalDtos {
    private RentalDtos() {}

    public record RentalRequest(@NotNull Long applianceId, @NotBlank String planName,
                                @NotNull @Positive Integer quantity,
                                @NotNull @FutureOrPresent LocalDate rentalStartDate) {}

    public record StatusRequest(@NotNull RentalStatus status, String adminRemarks) {}

    public record PaymentRequest(@Positive BigDecimal amount, boolean failed) {}

    public record RefundRequest(@NotNull RefundStatus status) {}

    public record DepositRequest(@NotNull DepositStatus status) {}

    public record ExtensionRequest(@NotNull @Positive Integer days, String remarks) {}

    public record ExtensionDecision(@NotNull Boolean approved, String remarks) {}

    public record ReturnRequest(String remarks) {}

    public record ReturnUpdate(@NotNull ReturnStatus status, ReturnCondition condition,
                               @PositiveOrZero BigDecimal damageCharge, String remarks) {}

    public record RentalResponse(
            Long id, String rentalReferenceNumber, Long customerId, String customerName, Long applianceId,
            String applianceName, Integer quantity, String selectedPlanName, Integer rentalDurationMonths,
            BigDecimal monthlyRent, BigDecimal securityDeposit, BigDecimal deliveryCharge,
            BigDecimal discountAmount, BigDecimal totalRentalAmount, BigDecimal totalAmountPaid,
            BigDecimal outstandingAmount, PaymentStatus paymentStatus, RefundStatus refundStatus,
            LocalDateTime bookingDate, LocalDate rentalStartDate, LocalDate expectedReturnDate,
            LocalDate actualReturnDate, RentalStatus rentalStatus, ExtensionStatus extensionStatus,
            Integer extensionCount, Integer requestedExtensionDays, BigDecimal extensionCharge,
            LocalDate extendedReturnDate, String extensionRemarks, ReturnStatus returnStatus,
            ReturnCondition returnCondition, String returnRemarks, BigDecimal damageCharge,
            BigDecimal refundAmount, DepositStatus depositStatus, Boolean isPaymentVerified,
            String adminRemarks, LocalDateTime createdAt, LocalDateTime updatedAt) {}
}
