package ma.uir.awd.ws.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record MaintenanceDto(
        Long id, Long vehicleId,
        @NotNull LocalDate performedOn,
        @NotBlank String type,
        @NotNull @DecimalMin("0.0") BigDecimal cost,
        @NotNull @Min(0) Integer mileage) { }
