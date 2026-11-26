package com.example.backend.dto.request;

import jakarta.validation.constraints.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class AuthRequestDto {

    @Getter
    @Setter
    public static class Register {
        @NotBlank(message = "Username cannot be blank")
        @Size(max = 100, message = "Username cannot exceed 100 characters")
        private String username;

        @NotBlank(message = "Password cannot be blank")
        @Size(min = 6, message = "Password must be at least 6 characters")
        private String password;

        @NotBlank(message = "Full name cannot be blank")
        @Size(max = 255, message = "Full name cannot exceed 255 characters")
        private String fullName;

        @Size(max = 20, message = "Phone number cannot exceed 20 characters")
        @Pattern(
                regexp = "^\\+?[0-9]{7,15}$",
                message = "Invalid phone number."
        )
        private String phone;

        @Email(message = "Invalid email format")
        @Size(max = 255, message = "Email cannot exceed 255 characters")
        private String email;

        @NotEmpty(message = "Roles cannot be empty")
        private List<String> roles;
    }

    @Getter
    @Setter
    public static class Login {
        private String username;

        private String email;

        @NotBlank(message = "Password cannot be blank")
        private String password;

        @AssertTrue(message = "Username or email is required")
        public boolean isIdentifierPresent() {
            return (username != null && !username.isBlank()) || (email != null && !email.isBlank());
        }

        public String getIdentifier() {
            if (username != null && !username.isBlank()) {
                return username.trim();
            }
            if (email != null && !email.isBlank()) {
                return email.trim();
            }
            return null;
        }

        public String getUsername() {
            if (username != null && !username.isBlank()) {
                return username;
            }
            return email;
        }
    }
}