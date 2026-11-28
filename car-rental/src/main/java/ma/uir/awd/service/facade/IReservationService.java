package ma.uir.awd.service.facade;

import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.ReservationStatus;

import java.time.LocalDate;
import java.util.List;

public interface IReservationService {
    /** Creates a reservation after the conflict check (business rule). */
    Reservation create(String customerUsername, Long vehicleId, LocalDate start, LocalDate end, List<Long> equipmentIds);
    void cancel(Long reservationId, String username, boolean staff);
    List<Reservation> findByCustomer(String username);
    List<Reservation> findByStatus(ReservationStatus status);
}
