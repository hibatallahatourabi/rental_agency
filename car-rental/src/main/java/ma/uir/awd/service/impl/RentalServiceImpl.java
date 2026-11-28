package ma.uir.awd.service.impl;

import ma.uir.awd.dao.*;
import ma.uir.awd.entity.*;
import ma.uir.awd.service.exception.BusinessException;
import ma.uir.awd.service.exception.NotFoundException;
import ma.uir.awd.service.facade.IRentalService;
import ma.uir.awd.service.facade.ISettingService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class RentalServiceImpl implements IRentalService {

    private final RentalDao rentalDao;
    private final ReservationDao reservationDao;
    private final VehicleDao vehicleDao;
    private final UserDao userDao;
    private final InvoiceDao invoiceDao;
    private final ISettingService settingService;
    private final InvoiceCalculator calculator;

    public RentalServiceImpl(RentalDao rentalDao, ReservationDao reservationDao, VehicleDao vehicleDao,
                             UserDao userDao, InvoiceDao invoiceDao, ISettingService settingService,
                             InvoiceCalculator calculator) {
        this.rentalDao = rentalDao;
        this.reservationDao = reservationDao;
        this.vehicleDao = vehicleDao;
        this.userDao = userDao;
        this.invoiceDao = invoiceDao;
        this.settingService = settingService;
        this.calculator = calculator;
    }

    @Override
    public Rental pickUp(Long reservationId, String agentUsername, int mileage, int fuelLevel) {
        Reservation res = reservationDao.findById(reservationId)
                .orElseThrow(() -> new NotFoundException("Reservation " + reservationId + " not found"));
        if (res.getStatus() != ReservationStatus.CONFIRMED)
            throw new BusinessException("Only a confirmed reservation can be picked up (current status: " + res.getStatus() + ")");
        if (LocalDate.now().isAfter(res.getEndDate()))
            throw new BusinessException("This reservation has expired (return date already passed)");

        Vehicle vehicle = vehicleDao.lockById(res.getVehicle().getId())
                .orElseThrow(() -> new NotFoundException("Vehicle not found"));
        if (vehicle.getStatus() != VehicleStatus.AVAILABLE)
            throw new BusinessException("The vehicle is not available at the counter (status: " + vehicle.getStatus() + ")");
        if (mileage < vehicle.getMileage())
            throw new BusinessException("Mileage cannot be lower than the vehicle's current mileage (" + vehicle.getMileage() + ")");

        AppUser agent = userDao.findByUsername(agentUsername).orElseThrow(() -> new NotFoundException("Agent not found"));

        Rental rental = new Rental();
        rental.setReservation(res);
        rental.setAgent(agent);
        rental.setPickupDate(LocalDate.now());
        rental.setPickupMileage(mileage);
        rental.setPickupFuel(fuelLevel);
        rental = rentalDao.save(rental);

        res.setStatus(ReservationStatus.PICKED_UP);   // status follows the rental cycle automatically
        vehicle.setStatus(VehicleStatus.RENTED);
        return rental;
    }

    @Override
    public Invoice returnVehicle(Long rentalId, LocalDate returnDate, int mileage, int fuelLevel) {
        Rental rental = rentalDao.findById(rentalId)
                .orElseThrow(() -> new NotFoundException("Rental " + rentalId + " not found"));
        if (rental.getReturnDate() != null) throw new BusinessException("This rental has already been returned");

        LocalDate actual = returnDate == null ? LocalDate.now() : returnDate;
        if (actual.isBefore(rental.getPickupDate())) throw new BusinessException("Return date is before the pick-up date");
        if (mileage < rental.getPickupMileage()) throw new BusinessException("Return mileage is lower than the pick-up mileage");

        rental.setReturnDate(actual);
        rental.setReturnMileage(mileage);
        rental.setReturnFuel(fuelLevel);

        Setting s = settingService.get();
        Invoice invoice = invoiceDao.save(calculator.compute(rental, actual, s.getVatRate(), s.getLateFeeRate()));

        Reservation res = rental.getReservation();
        res.setStatus(ReservationStatus.COMPLETED);
        Vehicle vehicle = vehicleDao.lockById(res.getVehicle().getId()).orElseThrow();
        vehicle.setMileage(mileage);
        vehicle.setStatus(VehicleStatus.AVAILABLE);
        return invoice;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Rental> findActive() { return rentalDao.findByReturnDateIsNullOrderByPickupDateAsc(); }

    @Override
    @Transactional(readOnly = true)
    public List<Rental> findByAgent(String agentUsername) {
        return rentalDao.findByAgentUsername(agentUsername, PageRequest.of(0, 300, Sort.by(Sort.Direction.DESC, "pickupDate", "id")));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Rental> findRecent(int limit) {
        return rentalDao.findAll(PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "pickupDate", "id"))).getContent();
    }
}
