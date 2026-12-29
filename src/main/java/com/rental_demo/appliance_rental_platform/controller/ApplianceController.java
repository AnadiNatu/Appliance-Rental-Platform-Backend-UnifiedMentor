package com.rental.platform.controller;

import com.rental.platform.dto.ApplianceDtos.*;
import com.rental.platform.enums.*;
import com.rental.platform.security.CustomUserDetails;
import com.rental.platform.service.ApplianceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/appliances")
@RequiredArgsConstructor
public class ApplianceController {
    private static final String ADMIN = "hasAnyRole('ADMIN','SUPER_ADMIN')";
    private static final String MANAGE = "hasAnyRole('ADMIN','SUPER_ADMIN','SERVICE_PROVIDERS')";
    private final ApplianceService service;

    @GetMapping
    public Page<ApplianceResponse> list(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) ApplianceType type,
            @RequestParam(required = false) StockStatus stockStatus,
            @RequestParam(required = false) Boolean featured,
            @RequestParam(required = false) Long supplierId,
            Pageable page, @AuthenticationPrincipal CustomUserDetails actor) {
        return service.list(category, type, stockStatus, featured, supplierId, page, actor);
    }

    @GetMapping("/{id}")
    public ApplianceResponse get(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails actor) {
        ApplianceResponse a = service.get(id);
        boolean visible = a.isActive() && a.isPublished() && a.isApproved();
        boolean privileged = actor != null && (actor.isAdmin() || actor.getId().equals(a.supplierId()));
        if (!visible && !privileged) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return a;
    }

    @PostMapping
    @PreAuthorize(MANAGE)
    @ResponseStatus(HttpStatus.CREATED)
    public ApplianceResponse create(@Valid @RequestBody ApplianceRequest r,
                                    @AuthenticationPrincipal CustomUserDetails actor) {
        return service.create(r, actor);
    }

    @PutMapping("/{id}")
    @PreAuthorize(MANAGE)
    public ApplianceResponse replace(@PathVariable Long id, @Valid @RequestBody ApplianceRequest r,
                                     @AuthenticationPrincipal CustomUserDetails actor) {
        return service.update(id, r, false, actor);
    }

    @PatchMapping("/{id}")
    @PreAuthorize(MANAGE)
    public ApplianceResponse patch(@PathVariable Long id, @RequestBody ApplianceRequest r,
                                   @AuthenticationPrincipal CustomUserDetails actor) {
        return service.update(id, r, true, actor);
    }

    @PatchMapping("/{id}/inventory")
    @PreAuthorize(MANAGE)
    public ApplianceResponse inventory(@PathVariable Long id, @Valid @RequestBody InventoryRequest r,
                                       @AuthenticationPrincipal CustomUserDetails actor) {
        return service.inventory(id, r.totalQuantity(), actor);
    }

    @PatchMapping("/{id}/controls")
    @PreAuthorize(ADMIN)
    public ApplianceResponse controls(@PathVariable Long id, @RequestBody ControlsRequest r) {
        return service.controls(id, r);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(MANAGE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails actor) {
        service.delete(id, actor);
    }
}
