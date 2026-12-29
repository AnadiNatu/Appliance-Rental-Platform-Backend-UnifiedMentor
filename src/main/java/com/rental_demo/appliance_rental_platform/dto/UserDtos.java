package com.rental.platform.dto;

import com.rental.platform.enums.UserRoles;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class UserDtos {
    private UserDtos() {}

    public record RegisterRequest(
            @NotBlank String firstName, String lastName,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @Pattern(regexp = "\\d{6,15}") String phoneNumber,
            @Pattern(regexp = "\\+\\d{1,4}") String countryCode,
            @NotNull UserRoles role) {}

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {}

    public record AuthResponse(String token, UserResponse user) {}

    public record ProfileRequest(
            @NotBlank String firstName, String lastName,
            @Pattern(regexp = "\\d{6,15}") String phoneNumber,
            @Pattern(regexp = "\\+\\d{1,4}") String countryCode,
            @Past LocalDate dateOfBirth, String profilePhotoUrl, String profilePhotoPublicId,
            String bio, String address, String city, String state, String country, String postalCode,
            Boolean isNotificationEnabled) {}

    public record FlagsRequest(Boolean isActive, Boolean isApproved, Boolean isBookingEnabled,
                               Boolean isReviewEnabled, Boolean emailVerified, Boolean phoneVerified) {}

    public record RoleRequest(@NotNull UserRoles role) {}

    public record PasswordRequest(@NotBlank String currentPassword,
                                  @NotBlank @Size(min = 8, max = 72) String newPassword) {}

    public record UserResponse(
            Long id, String firstName, String lastName, String email, String phoneNumber, String countryCode,
            LocalDate dateOfBirth, UserRoles role, String profilePhotoUrl, String bio, String address,
            String city, String state, String country, String postalCode, Boolean emailVerified,
            Boolean phoneVerified, Boolean isActive, Boolean isApproved, Boolean isBookingEnabled,
            Boolean isReviewEnabled, Boolean isNotificationEnabled, LocalDateTime createdAt,
            LocalDateTime updatedAt, LocalDateTime lastLoginAt) implements Serializable {}
}
