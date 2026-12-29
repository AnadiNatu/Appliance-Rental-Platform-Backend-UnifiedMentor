package com.rental.platform.service;

import com.rental.platform.dto.ApplianceDtos.*;
import com.rental.platform.entity.Appliance;
import com.rental.platform.entity.Users;
import com.rental.platform.enums.*;
import com.rental.platform.mapper.ApplianceMapper;
import com.rental.platform.repository.*;
import com.rental.platform.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ApplianceService {
    private final ApplianceRepository repo;
    private final UsersRepository users;
    private final ApplianceMapper mapper;

    @Transactional(readOnly = true)
    public Page<ApplianceResponse> list(String category, ApplianceType type, StockStatus stock,
                                        Boolean featured, Long supplierId, Pageable page,
                                        CustomUserDetails actor) {
        boolean admin = actor != null && actor.isAdmin();
        boolean own = actor != null && supplierId != null && supplierId.equals(actor.getId());
        Boolean publicOnly = admin || own ? null : true;
        Specification<Appliance> spec = Specification.allOf(
                Specs.eq("category", category), Specs.eq("applianceType", type),
                Specs.eq("stockStatus", stock), Specs.eq("isFeatured", featured),
                Specs.eq("supplier.id", supplierId), Specs.eq("isActive", publicOnly),
                Specs.eq("isPublished", publicOnly), Specs.eq("isApproved", publicOnly));
        return repo.findAll(spec, page).map(mapper::toResponse);
    }

    @Cacheable(value = "appliances", key = "#id")
    @Transactional(readOnly = true)
    public ApplianceResponse get(Long id) {
        return mapper.toResponse(find(id));
    }

    public ApplianceResponse create(ApplianceRequest r, CustomUserDetails actor) {
        if (!actor.isAdmin() && !Boolean.TRUE.equals(actor.user().getIsApproved())) throw Errors.forbidden();
        Users supplier = users.getReferenceById(actor.getId());
        return mapper.toResponse(repo.saveAndFlush(mapper.toEntity(r, supplier, vendor(r.furnitureVendorId()))));
    }

    @CacheEvict(value = "appliances", key = "#id")
    public ApplianceResponse update(Long id, ApplianceRequest r, boolean partial, CustomUserDetails actor) {
        Appliance a = owned(id, actor);
        mapper.update(a, r, vendor(r.furnitureVendorId()), partial);
        return mapper.toResponse(repo.saveAndFlush(a));
    }

    @CacheEvict(value = "appliances", key = "#id")
    public ApplianceResponse inventory(Long id, int total, CustomUserDetails actor) {
        Appliance a = owned(id, actor);
        if (total < a.getRentedQuantity() + a.getReservedQuantity())
            throw Errors.bad("Total is below rented + reserved quantity");
        mapper.totalQuantity(a, total);
        return mapper.toResponse(repo.saveAndFlush(a));
    }

    @CacheEvict(value = "appliances", key = "#id")
    public ApplianceResponse controls(Long id, ControlsRequest r) {
        Appliance a = find(id);
        mapper.controls(a, r);
        return mapper.toResponse(repo.saveAndFlush(a));
    }

    @CacheEvict(value = "appliances", key = "#id")
    public void delete(Long id, CustomUserDetails actor) {
        Appliance a = owned(id, actor);
        if (a.getRentedQuantity() > 0 || a.getReservedQuantity() > 0)
            throw Errors.bad("Appliance has ongoing rentals");
        mapper.deactivate(a);
    }

    private Appliance find(Long id) {
        return repo.findById(id).orElseThrow(() -> Errors.notFound("Appliance"));
    }

    private Appliance owned(Long id, CustomUserDetails actor) {
        Appliance a = find(id);
        if (!actor.isAdmin() && (a.getSupplier() == null || !a.getSupplier().getId().equals(actor.getId())))
            throw Errors.forbidden();
        return a;
    }

    private Users vendor(Long id) {
        if (id == null) return null;
        return users.findById(id).filter(u -> u.getRole() == UserRoles.SERVICE_PROVIDERS)
                .orElseThrow(() -> Errors.bad("Vendor must be a service provider"));
    }
}
