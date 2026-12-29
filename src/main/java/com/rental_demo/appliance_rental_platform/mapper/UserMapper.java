package com.rental.platform.mapper;

import com.rental.platform.dto.UserDtos.*;
import com.rental.platform.entity.Users;
import com.rental.platform.enums.UserRoles;
import java.time.LocalDateTime;
import java.util.function.Consumer;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public Users toEntity(RegisterRequest r, String encodedPassword) {
        Users u = new Users();
        u.setFirstName(r.firstName());
        u.setLastName(r.lastName());
        u.setEmail(r.email().trim().toLowerCase());
        u.setPassword(encodedPassword);
        u.setPhoneNumber(r.phoneNumber());
        u.setCountryCode(r.countryCode());
        u.setRole(r.role());
        u.setEmailVerified(false);
        u.setPhoneVerified(false);
        u.setIsActive(true);
        u.setIsApproved(r.role() != UserRoles.SERVICE_PROVIDERS);
        u.setIsBookingEnabled(true);
        u.setIsReviewEnabled(true);
        u.setIsNotificationEnabled(true);
        return u;
    }

    public Users superAdmin(String email, String encodedPassword) {
        return toEntity(new RegisterRequest("Super", "Admin", email, "", null, null, UserRoles.SUPER_ADMIN),
                encodedPassword);
    }

    /** partial = true for PATCH (nulls ignored), false for PUT (nulls overwrite). */
    public void update(Users u, ProfileRequest r, boolean partial) {
        set(r.firstName(), u::setFirstName, partial);
        set(r.lastName(), u::setLastName, partial);
        set(r.phoneNumber(), u::setPhoneNumber, partial);
        set(r.countryCode(), u::setCountryCode, partial);
        set(r.dateOfBirth(), u::setDateOfBirth, partial);
        set(r.profilePhotoUrl(), u::setProfilePhotoUrl, partial);
        set(r.profilePhotoPublicId(), u::setProfilePhotoPublicId, partial);
        set(r.bio(), u::setBio, partial);
        set(r.address(), u::setAddress, partial);
        set(r.city(), u::setCity, partial);
        set(r.state(), u::setState, partial);
        set(r.country(), u::setCountry, partial);
        set(r.postalCode(), u::setPostalCode, partial);
        set(r.isNotificationEnabled(), u::setIsNotificationEnabled, true);
    }

    public void flags(Users u, FlagsRequest r) {
        set(r.isActive(), u::setIsActive, true);
        set(r.isApproved(), u::setIsApproved, true);
        set(r.isBookingEnabled(), u::setIsBookingEnabled, true);
        set(r.isReviewEnabled(), u::setIsReviewEnabled, true);
        set(r.emailVerified(), u::setEmailVerified, true);
        set(r.phoneVerified(), u::setPhoneVerified, true);
    }

    public void role(Users u, UserRoles role) { u.setRole(role); }
    public void password(Users u, String encoded) { u.setPassword(encoded); }
    public void loggedIn(Users u) { u.setLastLoginAt(LocalDateTime.now()); }
    public void deactivate(Users u) { u.setIsActive(false); }

    public UserResponse toResponse(Users u) {
        return new UserResponse(u.getId(), u.getFirstName(), u.getLastName(), u.getEmail(), u.getPhoneNumber(),
                u.getCountryCode(), u.getDateOfBirth(), u.getRole(), u.getProfilePhotoUrl(), u.getBio(),
                u.getAddress(), u.getCity(), u.getState(), u.getCountry(), u.getPostalCode(),
                u.getEmailVerified(), u.getPhoneVerified(), u.getIsActive(), u.getIsApproved(),
                u.getIsBookingEnabled(), u.getIsReviewEnabled(), u.getIsNotificationEnabled(),
                u.getCreatedAt(), u.getUpdatedAt(), u.getLastLoginAt());
    }

    private <T> void set(T value, Consumer<T> setter, boolean skipNull) {
        if (value != null || !skipNull) setter.accept(value);
    }
}
