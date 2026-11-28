package ma.uir.awd.service.facade;

import ma.uir.awd.entity.FuelType;
import ma.uir.awd.entity.Gearbox;
import ma.uir.awd.entity.MaintenanceLog;
import ma.uir.awd.entity.Vehicle;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface IVehicleService {
    /** Dynamic filtering; if from/to are given, only vehicles free on the whole period are returned. */
    List<Vehicle> search(Long categoryId, FuelType fuelType, Gearbox gearbox,
                         BigDecimal minPrice, BigDecimal maxPrice, LocalDate from, LocalDate to);
    Vehicle findById(Long id);
    Vehicle create(Vehicle vehicle);
    Vehicle update(Long id, Vehicle vehicle);
    void delete(Long id);

    List<MaintenanceLog> maintenanceHistory(Long vehicleId);
    /** Logs an operation and puts the vehicle under maintenance (the only status set by hand). */
    MaintenanceLog startMaintenance(Long vehicleId, MaintenanceLog log);
    void endMaintenance(Long vehicleId);
}
