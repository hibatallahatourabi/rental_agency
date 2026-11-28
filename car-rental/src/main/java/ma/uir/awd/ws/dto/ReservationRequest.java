package ma.uir.awd.ws.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

public record ReservationRequest(
        @NotNull Long vehicleId,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        List<Long> equipmentIds) { }
