package ma.uir.awd.ws.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(
        @NotBlank @Size(min = 3, max = 50) String username,
        @NotBlank @Email String email,
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Size(min = 6, max = 100) String password) { }
