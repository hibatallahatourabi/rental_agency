package ma.uir.awd.ws.converter;

import ma.uir.awd.entity.Equipment;
import ma.uir.awd.ws.dto.EquipmentDto;
import org.springframework.stereotype.Component;

@Component
public class EquipmentConverter {

    public EquipmentDto toDto(Equipment e) { return new EquipmentDto(e.getId(), e.getName(), e.getDailyPrice()); }

    public Equipment toEntity(EquipmentDto d) {
        Equipment e = new Equipment();
        e.setName(d.name().trim());
        e.setDailyPrice(d.dailyPrice());
        return e;
    }
}
