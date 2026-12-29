package com.rental.platform.controller;

import com.rental.platform.dto.RentalDtos.*;
import com.rental.platform.enums.*;
import com.rental.platform.security.CustomUserDetails;
import com.rental.platform.service.RentalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rentals")
@RequiredArgsConstructor
public class RentalController {
    private static final String ADMIN = "hasAnyRole('ADMIN','SUPER_ADMIN')";
    private final RentalService service;

    @PostMapping
    @PreAuthorize("hasRole('USER')")
    @ResponseStatus(HttpStatus.CREATED)
    public RentalResponse create(@Valid @RequestBody RentalRequest r,
                                 @AuthenticationPrincipal CustomUserDetails actor) {
        return service.create(r, actor);
    }

    @GetMapping
    public Page<RentalResponse> list(@RequestParam(required = false) RentalStatus status,
                                     @RequestParam(required = false) PaymentStatus paymentStatus,
                                     Pageable page, @AuthenticationPrincipal CustomUserDetails actor) {
        return service.list(status, paymentStatus, page, actor);
    }

    @GetMapping("/{id}")
    public RentalResponse get(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails actor) {
        return service.get(id, actor);
    }

    @PutMapping("/{id}")
    public RentalResponse update(@PathVariable Long id, @Valid @RequestBody RentalRequest r,
                                 @AuthenticationPrincipal CustomUserDetails actor) {
        return service.update(id, r, actor);
    }

    @DeleteMapping("/{id}")
    public RentalResponse cancel(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails actor) {
        return service.cancel(id, actor);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(ADMIN)
    public RentalResponse status(@PathVariable Long id, @Valid @RequestBody StatusRequest r) {
        return service.status(id, r);
    }

    @PatchMapping("/{id}/payment")
    @PreAuthorize(ADMIN)
    public RentalResponse payment(@PathVariable Long id, @Valid @RequestBody PaymentRequest r) {
        return service.payment(id, r);
    }

    @PatchMapping("/{id}/refund")
    @PreAuthorize(ADMIN)
    public RentalResponse refund(@PathVariable Long id, @Valid @RequestBody RefundRequest r) {
        return service.refund(id, r.status());
    }

    @PatchMapping("/{id}/deposit")
    @PreAuthorize(ADMIN)
    public RentalResponse deposit(@PathVariable Long id, @Valid @RequestBody DepositRequest r) {
        return service.deposit(id, r.status());
    }

    @PostMapping("/{id}/extension")
    public RentalResponse requestExtension(@PathVariable Long id, @Valid @RequestBody ExtensionRequest r,
                                           @AuthenticationPrincipal CustomUserDetails actor) {
        return service.requestExtension(id, r, actor);
    }

    @PatchMapping("/{id}/extension")
    @PreAuthorize(ADMIN)
    public RentalResponse decideExtension(@PathVariable Long id, @Valid @RequestBody ExtensionDecision d) {
        return service.decideExtension(id, d);
    }

    @PostMapping("/{id}/return")
    public RentalResponse requestReturn(@PathVariable Long id, @RequestBody ReturnRequest r,
                                        @AuthenticationPrincipal CustomUserDetails actor) {
        return service.requestReturn(id, r.remarks(), actor);
    }

    @PatchMapping("/{id}/return")
    @PreAuthorize(ADMIN)
    public RentalResponse updateReturn(@PathVariable Long id, @Valid @RequestBody ReturnUpdate r) {
        return service.updateReturn(id, r);
    }
}
