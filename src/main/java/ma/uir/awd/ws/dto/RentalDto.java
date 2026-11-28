package ma.uir.awd.ws.dto;

import java.time.LocalDate;

public record RentalDto(
        Long id, Long reservationId, String vehicleLabel, String customerName, String agentName,
        LocalDate pickupDate, LocalDate plannedReturnDate, Integer pickupMileage, Integer pickupFuel,
        LocalDate returnDate, Integer returnMileage, Integer returnFuel,
        boolean late, boolean open) { }
