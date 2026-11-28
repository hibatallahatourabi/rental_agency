package ma.uir.awd.service.facade;

import ma.uir.awd.entity.Invoice;
import ma.uir.awd.entity.Rental;

import java.time.LocalDate;
import java.util.List;

public interface IRentalService {
    /** Pick-up: turns a reservation into a rental contract. */
    Rental pickUp(Long reservationId, String agentUsername, int mileage, int fuelLevel);
    /** Return: closes the rental and computes the invoice. */
    Invoice returnVehicle(Long rentalId, LocalDate returnDate, int mileage, int fuelLevel);
    List<Rental> findActive();
    List<Rental> findByAgent(String agentUsername);
    List<Rental> findRecent(int limit);
}
