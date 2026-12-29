package com.rental.platform.service;

import com.rental.platform.dto.RentalDtos.*;
import com.rental.platform.entity.*;
import com.rental.platform.enums.*;
import com.rental.platform.mapper.ApplianceMapper;
import com.rental.platform.mapper.RentalMapper;
import com.rental.platform.repository.*;
import com.rental.platform.security.CustomUserDetails;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class RentalService {
    private final RentalRepository repo;
    private final ApplianceRepository appliances;
    private final UsersRepository users;
    private final RentalMapper mapper;
    private final ApplianceMapper inventory;
    private final NotificationService notifications;

    private static final Map<RentalStatus, Set<RentalStatus>> STATUS_FLOW = Map.of(
            RentalStatus.PENDING_APPROVAL, Set.of(RentalStatus.CONFIRMED, RentalStatus.CANCELLED),
            RentalStatus.CONFIRMED, Set.of(RentalStatus.ACTIVE, RentalStatus.CANCELLED),
            RentalStatus.ACTIVE, Set.of(RentalStatus.OVERDUE));

    private static final Map<ReturnStatus, Set<ReturnStatus>> RETURN_FLOW = Map.of(
            ReturnStatus.REQUESTED, Set.of(ReturnStatus.APPROVED, ReturnStatus.REJECTED),
            ReturnStatus.APPROVED, Set.of(ReturnStatus.PICKUP_SCHEDULED),
            ReturnStatus.PICKUP_SCHEDULED, Set.of(ReturnStatus.RECEIVED),
            ReturnStatus.RECEIVED, Set.of(ReturnStatus.UNDER_INSPECTION),
            ReturnStatus.UNDER_INSPECTION, Set.of(ReturnStatus.COMPLETED));

    @CacheEvict(value = "appliances", key = "#r.applianceId()")
    public RentalResponse create(RentalRequest r, CustomUserDetails actor) {
        Users customer = users.getReferenceById(actor.getId());
        if (!Boolean.TRUE.equals(customer.getIsBookingEnabled())) throw Errors.forbidden();
        Appliance a = appliances.findById(r.applianceId()).orElseThrow(() -> Errors.notFound("Appliance"));
        RentalPlanConfig plan = validate(a, r);
        Rental x = repo.saveAndFlush(mapper.toEntity(r, customer, a, plan));
        inventory.reserve(a, r.quantity());
        return done(x, "booked and awaiting approval");
    }

    @Transactional(readOnly = true)
    public Page<RentalResponse> list(RentalStatus status, PaymentStatus payment, Pageable page,
                                     CustomUserDetails actor) {
        String scope = actor.role() == UserRoles.SERVICE_PROVIDERS ? "appliance.supplier.id" : "customer.id";
        Specification<Rental> spec = Specification.allOf(
                Specs.eq("rentalStatus", status), Specs.eq("paymentStatus", payment),
                Specs.eq(scope, actor.isAdmin() ? null : actor.getId()));
        return repo.findAll(spec, page).map(mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public RentalResponse get(Long id, CustomUserDetails actor) {
        Rental x = find(id);
        Users supplier = x.getAppliance().getSupplier();
        boolean isSupplier = supplier != null && supplier.getId().equals(actor.getId());
        if (!isSupplier) checkAccess(x, actor);
        return mapper.toResponse(x);
    }

    @CacheEvict(value = "appliances", key = "#r.applianceId()")
    public RentalResponse update(Long id, RentalRequest r, CustomUserDetails actor) {
        Rental x = find(id);
        checkAccess(x, actor);
        require(x.getRentalStatus() == RentalStatus.PENDING_APPROVAL, "Only pending rentals can be edited");
        require(x.getTotalAmountPaid().signum() == 0, "Paid rentals cannot be edited");
        Appliance a = x.getAppliance();
        require(a.getId().equals(r.applianceId()), "Appliance cannot be changed; cancel and rebook");
        inventory.unreserve(a, x.getQuantity());
        RentalPlanConfig plan = validate(a, r);
        mapper.applyPlan(x, r, a, plan);
        inventory.reserve(a, r.quantity());
        return done(x, "updated");
    }

    @CacheEvict(value = "appliances", allEntries = true)
    public RentalResponse status(Long id, StatusRequest r) {
        Rental x = find(id);
        require(STATUS_FLOW.getOrDefault(x.getRentalStatus(), Set.of()).contains(r.status()),
                "Cannot move from " + x.getRentalStatus() + " to " + r.status());
        if (r.status() == RentalStatus.ACTIVE) inventory.reservedToRented(x.getAppliance(), x.getQuantity());
        if (r.status() == RentalStatus.CANCELLED) release(x);
        else mapper.status(x, r.status(), r.adminRemarks());
        return done(x, "now " + r.status());
    }

    @CacheEvict(value = "appliances", allEntries = true)
    public RentalResponse cancel(Long id, CustomUserDetails actor) {
        Rental x = find(id);
        checkAccess(x, actor);
        require(Boolean.TRUE.equals(x.getCancellationAllowed())
                && STATUS_FLOW.getOrDefault(x.getRentalStatus(), Set.of()).contains(RentalStatus.CANCELLED),
                "Rental cannot be cancelled");
        release(x);
        return done(x, "cancelled");
    }

    public RentalResponse payment(Long id, PaymentRequest r) {
        Rental x = find(id);
        require(x.getRentalStatus() != RentalStatus.CANCELLED, "Rental is cancelled");
        if (r.failed()) {
            mapper.paymentFailed(x);
            return done(x, "payment failed");
        }
        require(r.amount() != null && r.amount().compareTo(x.getOutstandingAmount()) <= 0,
                "Amount is required and cannot exceed the outstanding balance");
        mapper.payment(x, r.amount());
        return done(x, "payment received: " + r.amount());
    }

    public RentalResponse refund(Long id, RefundStatus status) {
        Rental x = find(id);
        require(x.getRefundStatus() != RefundStatus.NOT_INITIATED
                && x.getRefundStatus() != RefundStatus.COMPLETED, "No refund open");
        mapper.refund(x, status);
        return done(x, "refund " + status);
    }

    public RentalResponse deposit(Long id, DepositStatus status) {
        Rental x = find(id);
        mapper.deposit(x, status);
        return done(x, "deposit " + status);
    }

    public RentalResponse requestExtension(Long id, ExtensionRequest r, CustomUserDetails actor) {
        Rental x = find(id);
        checkAccess(x, actor);
        Appliance a = x.getAppliance();
        require(x.getRentalStatus() == RentalStatus.ACTIVE && Boolean.TRUE.equals(x.getExtensionAllowed()),
                "Extension not allowed");
        require((a.getMinimumExtensionDays() == null || r.days() >= a.getMinimumExtensionDays())
                && (a.getMaximumExtensionDays() == null || r.days() <= a.getMaximumExtensionDays()),
                "Extension days out of range");
        mapper.requestExtension(x, r);
        return done(x, "extension requested");
    }

    public RentalResponse decideExtension(Long id, ExtensionDecision d) {
        Rental x = find(id);
        require(x.getExtensionStatus() == ExtensionStatus.PENDING, "No pending extension");
        mapper.decideExtension(x, d, x.getAppliance().getExtensionCharge());
        return done(x, "extension " + x.getExtensionStatus());
    }

    public RentalResponse requestReturn(Long id, String remarks, CustomUserDetails actor) {
        Rental x = find(id);
        checkAccess(x, actor);
        require((x.getRentalStatus() == RentalStatus.ACTIVE || x.getRentalStatus() == RentalStatus.OVERDUE)
                && Boolean.TRUE.equals(x.getReturnAllowed()), "Return not allowed");
        mapper.requestReturn(x, remarks);
        return done(x, "return requested");
    }

    @CacheEvict(value = "appliances", allEntries = true)
    public RentalResponse updateReturn(Long id, ReturnUpdate r) {
        Rental x = find(id);
        require(x.getRentalStatus() == RentalStatus.RETURN_REQUESTED
                && RETURN_FLOW.getOrDefault(x.getReturnStatus(), Set.of()).contains(r.status()),
                "Invalid return step");
        if (r.status() == ReturnStatus.COMPLETED) {
            ReturnCondition c = r.condition() != null ? r.condition() : x.getReturnCondition();
            require(c != null, "Return condition is required");
            inventory.returned(x.getAppliance(), x.getQuantity(), c != ReturnCondition.NON_FUNCTIONAL);
        }
        mapper.updateReturn(x, r);
        return done(x, "return " + r.status());
    }

    @Scheduled(cron = "0 0 1 * * *")
    public void markOverdue() {
        repo.findByRentalStatusAndExpectedReturnDateBefore(RentalStatus.ACTIVE, LocalDate.now()).forEach(x -> {
            mapper.status(x, RentalStatus.OVERDUE, null);
            done(x, "overdue, please return or contact us");
        });
    }

    private RentalPlanConfig validate(Appliance a, RentalRequest r) {
        require(Boolean.TRUE.equals(a.getIsActive()) && Boolean.TRUE.equals(a.getIsPublished())
                && Boolean.TRUE.equals(a.getIsApproved()) && Boolean.TRUE.equals(a.getIsRentalEnabled())
                && Boolean.TRUE.equals(a.getIsAvailableForRental()), "Appliance is not rentable");
        require(a.getAvailableQuantity() >= r.quantity(), "Not enough stock");
        RentalPlanConfig plan = a.getRentalPlans().stream()
                .filter(p -> r.planName().equalsIgnoreCase(p.getPlanName()))
                .findFirst().orElseThrow(() -> Errors.bad("Unknown rental plan"));
        Integer months = plan.getDurationMonths();
        BigDecimal rent = plan.getMonthlyRent();
        require(months != null && months > 0 && rent != null && rent.signum() > 0, "Plan is misconfigured");
        require((a.getMinimumRentalMonths() == null || months >= a.getMinimumRentalMonths())
                && (a.getMaximumRentalMonths() == null || months <= a.getMaximumRentalMonths()),
                "Plan duration not allowed");
        return plan;
    }

    private void release(Rental x) {
        inventory.unreserve(x.getAppliance(), x.getQuantity());
        mapper.cancel(x);
    }

    private RentalResponse done(Rental x, String event) {
        repo.flush();
        notifications.notify(x.getCustomer(), "Rental " + x.getRentalReferenceNumber() + ": " + event);
        return mapper.toResponse(x);
    }

    private Rental find(Long id) {
        return repo.findById(id).orElseThrow(() -> Errors.notFound("Rental"));
    }

    private void checkAccess(Rental x, CustomUserDetails actor) {
        if (!actor.isAdmin() && !x.getCustomer().getId().equals(actor.getId())) throw Errors.forbidden();
    }

    private void require(boolean ok, String message) {
        if (!ok) throw Errors.bad(message);
    }
}
