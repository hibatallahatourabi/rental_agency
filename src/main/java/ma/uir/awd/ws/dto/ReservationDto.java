package ma.uir.awd.ws.dto;

import ma.uir.awd.entity.ReservationStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record ReservationDto(
        Long id, Long customerId, String customerName,
        Long vehicleId, String vehicleLabel, Integer vehicleMileage,
        LocalDate startDate, LocalDate endDate, ReservationStatus status,
        List<EquipmentDto> equipments, LocalDateTime createdAt) { }
