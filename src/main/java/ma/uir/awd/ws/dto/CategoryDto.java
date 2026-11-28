package ma.uir.awd.ws.dto;

import jakarta.validation.constraints.NotBlank;

public record CategoryDto(Long id, @NotBlank String name, String description) { }
