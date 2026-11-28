package ma.uir.awd.service.impl;

import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import ma.uir.awd.dao.CategoryDao;
import ma.uir.awd.dao.MaintenanceLogDao;
import ma.uir.awd.dao.VehicleDao;
import ma.uir.awd.entity.*;
import ma.uir.awd.service.exception.BusinessException;
import ma.uir.awd.service.exception.NotFoundException;
import ma.uir.awd.service.facade.IVehicleService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class VehicleServiceImpl implements IVehicleService {

    static final List<ReservationStatus> ACTIVE = List.of(ReservationStatus.CONFIRMED, ReservationStatus.PICKED_UP);

    private final VehicleDao vehicleDao;
    private final CategoryDao categoryDao;
    private final MaintenanceLogDao maintenanceDao;

    public VehicleServiceImpl(VehicleDao vehicleDao, CategoryDao categoryDao, MaintenanceLogDao maintenanceDao) {
        this.vehicleDao = vehicleDao;
        this.categoryDao = categoryDao;
        this.maintenanceDao = maintenanceDao;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Vehicle> search(Long categoryId, FuelType fuelType, Gearbox gearbox,
                                BigDecimal minPrice, BigDecimal maxPrice, LocalDate from, LocalDate to) {
        if ((from == null) != (to == null)) throw new BusinessException("Give both the pick-up and the return date");
        if (from != null && to.isBefore(from)) throw new BusinessException("Return date must be on or after pick-up date");

        // Criteria API => every value is a bound parameter, no string concatenation
        Specification<Vehicle> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (categoryId != null) p.add(cb.equal(root.get("category").get("id"), categoryId));
            if (fuelType != null) p.add(cb.equal(root.get("fuelType"), fuelType));
            if (gearbox != null) p.add(cb.equal(root.get("gearbox"), gearbox));
            if (minPrice != null) p.add(cb.greaterThanOrEqualTo(root.<BigDecimal>get("dailyRate"), minPrice));
            if (maxPrice != null) p.add(cb.lessThanOrEqualTo(root.<BigDecimal>get("dailyRate"), maxPrice));
            if (from != null) {
                p.add(cb.notEqual(root.get("status"), VehicleStatus.MAINTENANCE));
                Subquery<Long> sub = query.subquery(Long.class);
                Root<Reservation> r = sub.from(Reservation.class);
                sub.select(r.<Long>get("id")).where(
                        cb.equal(r.get("vehicle"), root),
                        r.get("status").in(ACTIVE),
                        cb.lessThanOrEqualTo(r.<LocalDate>get("startDate"), to),
                        cb.greaterThanOrEqualTo(r.<LocalDate>get("endDate"), from));
                p.add(cb.not(cb.exists(sub)));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return vehicleDao.findAll(spec, Sort.by("brand", "model"));
    }

    @Override
    @Transactional(readOnly = true)
    public Vehicle findById(Long id) {
        return vehicleDao.findById(id).orElseThrow(() -> new NotFoundException("Vehicle " + id + " not found"));
    }

    @Override
    public Vehicle create(Vehicle v) {
        vehicleDao.findByLicencePlate(v.getLicencePlate()).ifPresent(o -> { throw new BusinessException("Licence plate already registered"); });
        v.setCategory(category(v));
        v.setStatus(VehicleStatus.AVAILABLE);
        return vehicleDao.save(v);
    }

    @Override
    public Vehicle update(Long id, Vehicle changes) {
        Vehicle v = findById(id);
        vehicleDao.findByLicencePlate(changes.getLicencePlate()).filter(o -> !o.getId().equals(id))
                .ifPresent(o -> { throw new BusinessException("Licence plate already registered"); });
        v.setBrand(changes.getBrand());
        v.setModel(changes.getModel());
        v.setLicencePlate(changes.getLicencePlate());
        v.setFuelType(changes.getFuelType());
        v.setGearbox(changes.getGearbox());
        v.setSeats(changes.getSeats());
        v.setDailyRate(changes.getDailyRate());
        v.setMileage(changes.getMileage());
        v.setPhotoUrl(changes.getPhotoUrl());
        v.setCategory(category(changes));     // status is NOT editable here: it follows the rental cycle
        return vehicleDao.save(v);
    }

    @Override
    public void delete(Long id) {
        Vehicle v = findById(id);
        if (v.getStatus() == VehicleStatus.RENTED) throw new BusinessException("Vehicle is currently rented");
        try {
            vehicleDao.delete(v);
            vehicleDao.flush();
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("Vehicle has reservations or maintenance history and cannot be deleted");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<MaintenanceLog> maintenanceHistory(Long vehicleId) {
        findById(vehicleId);
        return maintenanceDao.findByVehicleIdOrderByPerformedOnDesc(vehicleId);
    }

    @Override
    public MaintenanceLog startMaintenance(Long vehicleId, MaintenanceLog log) {
        Vehicle v = vehicleDao.lockById(vehicleId).orElseThrow(() -> new NotFoundException("Vehicle " + vehicleId + " not found"));
        if (v.getStatus() == VehicleStatus.RENTED) throw new BusinessException("Vehicle is currently rented; wait for its return");
        log.setVehicle(v);
        v.setStatus(VehicleStatus.MAINTENANCE);
        return maintenanceDao.save(log);
    }

    @Override
    public void endMaintenance(Long vehicleId) {
        Vehicle v = findById(vehicleId);
        if (v.getStatus() != VehicleStatus.MAINTENANCE) throw new BusinessException("Vehicle is not under maintenance");
        v.setStatus(VehicleStatus.AVAILABLE);
    }

    private Category category(Vehicle v) {
        Long id = v.getCategory() == null ? null : v.getCategory().getId();
        if (id == null) throw new BusinessException("Category is required");
        return categoryDao.findById(id).orElseThrow(() -> new NotFoundException("Category " + id + " not found"));
    }
}
