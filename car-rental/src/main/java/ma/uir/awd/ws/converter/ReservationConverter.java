package ma.uir.awd.ws.converter;

import ma.uir.awd.entity.Equipment;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.ws.dto.EquipmentDto;
import ma.uir.awd.ws.dto.ReservationDto;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
public class ReservationConverter {

    private final EquipmentConverter equipmentConverter;

    public ReservationConverter(EquipmentConverter equipmentConverter) { this.equipmentConverter = equipmentConverter; }

    public static String vehicleLabel(Vehicle v) {
        return v.getBrand() + " " + v.getModel() + " (" + v.getLicencePlate() + ")";
    }

    public ReservationDto toDto(Reservation r) {
        List<EquipmentDto> eq = r.getEquipments().stream()
                .sorted(Comparator.comparing(Equipment::getName)).map(equipmentConverter::toDto).toList();
        return new ReservationDto(r.getId(), r.getCustomer().getId(), r.getCustomer().getFullName(),
                r.getVehicle().getId(), vehicleLabel(r.getVehicle()), r.getVehicle().getMileage(),
                r.getStartDate(), r.getEndDate(), r.getStatus(), eq, r.getCreatedAt());
    }
}
