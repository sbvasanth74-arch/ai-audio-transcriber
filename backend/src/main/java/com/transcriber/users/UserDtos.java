package com.transcriber.users;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public class UserDtos {

    public record UserResponse(
            UUID id,
            String email,
            String fullName,
            String role,
            Instant createdAt
    ) {}

    public record UpdateProfileRequest(
            @Size(max = 255) String fullName
    ) {}

    public record AdminUpdateUserRequest(
            @NotBlank String role
    ) {}
}
