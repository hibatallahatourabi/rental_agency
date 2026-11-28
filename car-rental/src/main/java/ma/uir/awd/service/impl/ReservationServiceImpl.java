package ma.uir.awd.service.impl;

import ma.uir.awd.dao.EquipmentDao;
import ma.uir.awd.dao.ReservationDao;
import ma.uir.awd.dao.UserDao;
import ma.uir.awd.dao.VehicleDao;
import ma.uir.awd.entity.*;
import ma.uir.awd.service.exception.BusinessException;
import ma.uir.awd.service.exception.NotFoundException;
import ma.uir.awd.service.facade.IReservationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class ReservationServiceImpl implements IReservationService {

    private final ReservationDao reservationDao;
    private final VehicleDao vehicleDao;
    private final UserDao userDao;
    private final EquipmentDao equipmentDao;

    public ReservationServiceImpl(ReservationDao reservationDao, VehicleDao vehicleDao,
                                  UserDao userDao, EquipmentDao equipmentDao) {
        this.reservationDao = reservationDao;
        this.vehicleDao = vehicleDao;
        this.userDao = userDao;
        this.equipmentDao = equipmentDao;
    }

    @Override
    public Reservation create(String customerUsername, Long vehicleId, LocalDate start, LocalDate end, List<Long> equipmentIds) {
        if (start.isBefore(LocalDate.now())) throw new BusinessException("Pick-up date cannot be in the past");
        if (end.isBefore(start)) throw new BusinessException("Return date must be on or after the pick-up date");

        AppUser customer = userDao.findByUsername(customerUsername)
                .orElseThrow(() -> new NotFoundException("User not found"));
        // lock the vehicle row: two simultaneous bookings of the same car are serialised
        Vehicle vehicle = vehicleDao.lockById(vehicleId)
                .orElseThrow(() -> new NotFoundException("Vehicle " + vehicleId + " not found"));

        // ---- conflict detection (business rule) ----
        if (vehicle.getStatus() == VehicleStatus.MAINTENANCE)
            throw new BusinessException("This vehicle is under maintenance and cannot be booked");
        if (reservationDao.countConflicts(vehicleId, VehicleServiceImpl.ACTIVE, start, end) > 0)
            throw new BusinessException("This vehicle is already booked or rented on part of the requested period");

        Set<Equipment> equipments = new HashSet<>();
        if (equipmentIds != null && !equipmentIds.isEmpty()) {
            Set<Long> distinct = new HashSet<>(equipmentIds);
            equipments.addAll(equipmentDao.findAllById(distinct));
            if (equipments.size() != distinct.size()) throw new NotFoundException("Unknown equipment in the request");
        }

        Reservation r = new Reservation();
        r.setCustomer(customer);
        r.setVehicle(vehicle);
        r.setStartDate(start);
        r.setEndDate(end);
        r.setStatus(ReservationStatus.CONFIRMED);
        r.setCreatedAt(LocalDateTime.now());
        r.setEquipments(equipments);
        return reservationDao.save(r);
    }

    @Override
    public void cancel(Long reservationId, String username, boolean staff) {
        Reservation r = reservationDao.findById(reservationId)
                .orElseThrow(() -> new NotFoundException("Reservation " + reservationId + " not found"));
        if (!staff && !r.getCustomer().getUsername().equals(username))
            throw new BusinessException("You can only cancel your own reservations");
        if (r.getStatus() != ReservationStatus.CONFIRMED)
            throw new BusinessException("Only a confirmed reservation that has not been picked up can be cancelled");
        r.setStatus(ReservationStatus.CANCELLED);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Reservation> findByCustomer(String username) {
        return reservationDao.findByCustomerUsernameOrderByStartDateDesc(username);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Reservation> findByStatus(ReservationStatus status) {
        return reservationDao.findByStatusOrderByStartDateAsc(status);
    }
}
