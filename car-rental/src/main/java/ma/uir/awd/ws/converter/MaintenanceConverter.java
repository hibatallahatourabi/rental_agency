package ma.uir.awd.ws.converter;

import ma.uir.awd.entity.MaintenanceLog;
import ma.uir.awd.ws.dto.MaintenanceDto;
import org.springframework.stereotype.Component;

@Component
public class MaintenanceConverter {

    public MaintenanceDto toDto(MaintenanceLog m) {
        return new MaintenanceDto(m.getId(), m.getVehicle().getId(), m.getPerformedOn(), m.getType(), m.getCost(), m.getMileage());
    }

    public MaintenanceLog toEntity(MaintenanceDto d) {
        MaintenanceLog m = new MaintenanceLog();
        m.setPerformedOn(d.performedOn());
        m.setType(d.type().trim());
        m.setCost(d.cost());
        m.setMileage(d.mileage());
        return m;
    }
}
