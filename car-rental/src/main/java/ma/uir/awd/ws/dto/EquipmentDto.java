package ma.uir.awd.ws.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record EquipmentDto(Long id, @NotBlank String name, @NotNull @DecimalMin("0.0") BigDecimal dailyPrice) { }
