package ma.uir.awd.ws.dto;

import jakarta.validation.constraints.*;
import ma.uir.awd.entity.Role;

public record UserRequest(
        @NotBlank @Size(min = 3, max = 50) String username,
        @NotBlank @Email String email,
        @NotBlank @Size(max = 120) String fullName,
        String password,
        @NotNull Role role,
        Boolean enabled) { }
