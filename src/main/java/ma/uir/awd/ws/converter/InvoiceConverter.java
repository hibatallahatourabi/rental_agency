package ma.uir.awd.ws.converter;

import ma.uir.awd.entity.Invoice;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.ws.dto.InvoiceDto;
import org.springframework.stereotype.Component;

@Component
public class InvoiceConverter {

    public InvoiceDto toDto(Invoice i) {
        Reservation res = i.getRental().getReservation();
        return new InvoiceDto(i.getId(), i.getRental().getId(), res.getCustomer().getFullName(),
                ReservationConverter.vehicleLabel(res.getVehicle()), i.getRentalDays(), i.getDailyRate(),
                i.getRentalAmount(), i.getEquipmentAmount(), i.getLateDays(), i.getLateFees(),
                i.getVatRate(), i.getVatAmount(), i.getTotal(), i.getIssuedAt());
    }
}
