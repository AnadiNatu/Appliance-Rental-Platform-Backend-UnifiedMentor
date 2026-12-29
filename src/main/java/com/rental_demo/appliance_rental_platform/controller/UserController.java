package com.rental.platform.controller;

import com.rental.platform.dto.UserDtos.*;
import com.rental.platform.enums.UserRoles;
import com.rental.platform.security.CustomUserDetails;
import com.rental.platform.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {
    private static final String ADMIN = "hasAnyRole('ADMIN','SUPER_ADMIN')";
    private static final String SELF_OR_ADMIN = ADMIN + " or #id == principal.id";
    private final UserService service;

    @GetMapping
    @PreAuthorize(ADMIN)
    public Page<UserResponse> list(@RequestParam(required = false) UserRoles role,
                                   @RequestParam(required = false) Boolean active, Pageable page) {
        return service.list(role, active, page);
    }

    @GetMapping("/{id}")
    @PreAuthorize(SELF_OR_ADMIN)
    public UserResponse get(@PathVariable Long id) { return service.get(id); }

    @PostMapping
    @PreAuthorize(ADMIN)
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody RegisterRequest r,
                               @AuthenticationPrincipal CustomUserDetails actor) {
        return service.create(r, actor);
    }

    @PutMapping("/{id}")
    @PreAuthorize(SELF_OR_ADMIN)
    public UserResponse replace(@PathVariable Long id, @Valid @RequestBody ProfileRequest r,
                                @AuthenticationPrincipal CustomUserDetails actor) {
        return service.update(id, r, false, actor);
    }

    @PatchMapping("/{id}")
    @PreAuthorize(SELF_OR_ADMIN)
    public UserResponse patch(@PathVariable Long id, @RequestBody ProfileRequest r,
                              @AuthenticationPrincipal CustomUserDetails actor) {
        return service.update(id, r, true, actor);
    }

    @PatchMapping("/{id}/flags")
    @PreAuthorize(ADMIN)
    public UserResponse flags(@PathVariable Long id, @RequestBody FlagsRequest r,
                              @AuthenticationPrincipal CustomUserDetails actor) {
        return service.flags(id, r, actor);
    }

    @PatchMapping("/{id}/role")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public UserResponse role(@PathVariable Long id, @Valid @RequestBody RoleRequest r,
                             @AuthenticationPrincipal CustomUserDetails actor) {
        return service.role(id, r.role(), actor);
    }

    @PatchMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void password(@Valid @RequestBody PasswordRequest r,
                         @AuthenticationPrincipal CustomUserDetails actor) {
        service.changePassword(r, actor);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(SELF_OR_ADMIN)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails actor) {
        service.delete(id, actor);
    }
}
