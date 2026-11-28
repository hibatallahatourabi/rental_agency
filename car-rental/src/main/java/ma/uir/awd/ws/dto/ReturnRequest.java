package ma.uir.awd.ws.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record ReturnRequest(
        LocalDate returnDate,
        @NotNull @Min(0) Integer mileage,
        @NotNull @Min(0) @Max(100) Integer fuelLevel) { }
