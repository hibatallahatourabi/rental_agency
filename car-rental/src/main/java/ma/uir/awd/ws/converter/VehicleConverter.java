package ma.uir.awd.ws.converter;

import ma.uir.awd.entity.Category;
import ma.uir.awd.entity.Vehicle;
import ma.uir.awd.ws.dto.VehicleDto;
import org.springframework.stereotype.Component;

@Component
public class VehicleConverter {

    public VehicleDto toDto(Vehicle v) {
        return new VehicleDto(v.getId(), v.getBrand(), v.getModel(), v.getLicencePlate(), v.getFuelType(),
                v.getGearbox(), v.getSeats(), v.getDailyRate(), v.getMileage(), v.getPhotoUrl(), v.getStatus(),
                v.getCategory().getId(), v.getCategory().getName());
    }

    /** The category is only a reference (id); the service loads the real one. */
    public Vehicle toEntity(VehicleDto d) {
        Vehicle v = new Vehicle();
        v.setBrand(d.brand().trim());
        v.setModel(d.model().trim());
        v.setLicencePlate(d.licencePlate().trim());
        v.setFuelType(d.fuelType());
        v.setGearbox(d.gearbox());
        v.setSeats(d.seats());
        v.setDailyRate(d.dailyRate());
        v.setMileage(d.mileage());
        v.setPhotoUrl(d.photoUrl() == null || d.photoUrl().isBlank() ? "/img/car.svg" : d.photoUrl().trim());
        Category c = new Category();
        c.setId(d.categoryId());
        v.setCategory(c);
        return v;
    }
}
