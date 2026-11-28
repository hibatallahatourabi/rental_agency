package ma.uir.awd.ws.converter;

import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.ws.dto.RentalDto;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class RentalConverter {

    public RentalDto toDto(Rental r) {
        Reservation res = r.getReservation();
        boolean open = r.getReturnDate() == null;
        LocalDate planned = res.getEndDate();
        // late = returned after the planned date, or still out after the planned date
        boolean late = open ? LocalDate.now().isAfter(planned) : r.getReturnDate().isAfter(planned);
        return new RentalDto(r.getId(), res.getId(), ReservationConverter.vehicleLabel(res.getVehicle()),
                res.getCustomer().getFullName(), r.getAgent().getFullName(),
                r.getPickupDate(), planned, r.getPickupMileage(), r.getPickupFuel(),
                r.getReturnDate(), r.getReturnMileage(), r.getReturnFuel(), late, open);
    }
}
