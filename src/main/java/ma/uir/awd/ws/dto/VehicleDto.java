package ma.uir.awd.ws.dto;

import jakarta.validation.constraints.*;
import ma.uir.awd.entity.FuelType;
import ma.uir.awd.entity.Gearbox;
import ma.uir.awd.entity.VehicleStatus;
import java.math.BigDecimal;

public record VehicleDto(
        Long id,
        @NotBlank String brand,
        @NotBlank String model,
        @NotBlank String licencePlate,
        @NotNull FuelType fuelType,
        @NotNull Gearbox gearbox,
        @NotNull @Min(1) @Max(9) Integer seats,
        @NotNull @DecimalMin("0.01") BigDecimal dailyRate,
        @NotNull @Min(0) Integer mileage,
        String photoUrl,
        VehicleStatus status,
        @NotNull Long categoryId,
        String categoryName) { }
