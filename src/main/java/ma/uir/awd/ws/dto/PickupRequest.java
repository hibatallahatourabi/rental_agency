package ma.uir.awd.ws.dto;

import jakarta.validation.constraints.*;

public record PickupRequest(
        @NotNull @Min(0) Integer mileage,
        @NotNull @Min(0) @Max(100) Integer fuelLevel) { }
