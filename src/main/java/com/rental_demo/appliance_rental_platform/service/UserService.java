package com.rental.platform.service;

import com.rental.platform.dto.UserDtos.*;
import com.rental.platform.entity.Users;
import com.rental.platform.enums.UserRoles;
import com.rental.platform.mapper.UserMapper;
import com.rental.platform.repository.Specs;
import com.rental.platform.repository.UsersRepository;
import com.rental.platform.security.CustomUserDetails;
import com.rental.platform.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {
    private final UsersRepository repo;
    private final UserMapper mapper;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authManager;
    private final JwtUtil jwt;
    private final NotificationService notifications;

    @Value("${app.admin.email}") private String adminEmail;
    @Value("${app.admin.password}") private String adminPassword;

    @EventListener(ApplicationReadyEvent.class)
    public void seedSuperAdmin() {
        if (!repo.existsByEmail(adminEmail.toLowerCase()))
            repo.save(mapper.superAdmin(adminEmail, encoder.encode(adminPassword)));
    }

    public UserResponse register(RegisterRequest r) {
        if (r.role() != UserRoles.USER && r.role() != UserRoles.SERVICE_PROVIDERS) throw Errors.forbidden();
        return save(r);
    }

    /** Admin creation: only SUPER_ADMIN may create admins. */
    public UserResponse create(RegisterRequest r, CustomUserDetails actor) {
        if (isAdminRole(r.role()) && actor.role() != UserRoles.SUPER_ADMIN) throw Errors.forbidden();
        return save(r);
    }

    private UserResponse save(RegisterRequest r) {
        if (repo.existsByEmail(r.email().trim().toLowerCase())) throw Errors.bad("Email already registered");
        Users u = repo.save(mapper.toEntity(r, encoder.encode(r.password())));
        notifications.notify(u, "Welcome to Appliance Rentals, " + u.getFirstName() + "!");
        return mapper.toResponse(u);
    }

    @CacheEvict(value = "users", allEntries = true)
    public AuthResponse login(LoginRequest r) {
        String email = r.email().trim().toLowerCase();
        authManager.authenticate(new UsernamePasswordAuthenticationToken(email, r.password()));
        Users u = repo.findByEmail(email).orElseThrow(() -> Errors.notFound("User"));
        mapper.loggedIn(u);
        return new AuthResponse(jwt.generate(email), mapper.toResponse(u));
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> list(UserRoles role, Boolean active, Pageable page) {
        Specification<Users> spec = Specification.allOf(Specs.eq("role", role), Specs.eq("isActive", active));
        return repo.findAll(spec, page).map(mapper::toResponse);
    }

    @Cacheable(value = "users", key = "#id")
    @Transactional(readOnly = true)
    public UserResponse get(Long id) {
        return mapper.toResponse(find(id));
    }

    @CacheEvict(value = "users", key = "#id")
    public UserResponse update(Long id, ProfileRequest r, boolean partial, CustomUserDetails actor) {
        Users u = manageable(id, actor);
        mapper.update(u, r, partial);
        return mapper.toResponse(repo.saveAndFlush(u));
    }

    @CacheEvict(value = "users", key = "#id")
    public UserResponse flags(Long id, FlagsRequest r, CustomUserDetails actor) {
        Users u = manageable(id, actor);
        mapper.flags(u, r);
        if (Boolean.TRUE.equals(r.isApproved())) notifications.notify(u, "Your account has been approved.");
        return mapper.toResponse(repo.saveAndFlush(u));
    }

    @CacheEvict(value = "users", key = "#id")
    public UserResponse role(Long id, UserRoles role, CustomUserDetails actor) {
        if (actor.getId().equals(id)) throw Errors.bad("You cannot change your own role");
        Users u = find(id);
        mapper.role(u, role);
        return mapper.toResponse(repo.saveAndFlush(u));
    }

    public void changePassword(PasswordRequest r, CustomUserDetails actor) {
        Users u = find(actor.getId());
        if (!encoder.matches(r.currentPassword(), u.getPassword())) throw Errors.bad("Wrong password");
        mapper.password(u, encoder.encode(r.newPassword()));
    }

    @CacheEvict(value = "users", key = "#id")
    public void delete(Long id, CustomUserDetails actor) {
        mapper.deactivate(manageable(id, actor));
    }

    private Users find(Long id) {
        return repo.findById(id).orElseThrow(() -> Errors.notFound("User"));
    }

    /** Admin accounts can only be changed by themselves or a SUPER_ADMIN. */
    private Users manageable(Long id, CustomUserDetails actor) {
        Users u = find(id);
        if (isAdminRole(u.getRole()) && !actor.getId().equals(id) && actor.role() != UserRoles.SUPER_ADMIN)
            throw Errors.forbidden();
        return u;
    }

    private boolean isAdminRole(UserRoles role) {
        return role == UserRoles.ADMIN || role == UserRoles.SUPER_ADMIN;
    }
}
