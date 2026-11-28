package ma.uir.awd.ws.facade;

import jakarta.validation.Valid;
import ma.uir.awd.service.facade.IRentalService;
import ma.uir.awd.ws.converter.InvoiceConverter;
import ma.uir.awd.ws.converter.RentalConverter;
import ma.uir.awd.ws.dto.InvoiceDto;
import ma.uir.awd.ws.dto.PickupRequest;
import ma.uir.awd.ws.dto.RentalDto;
import ma.uir.awd.ws.dto.ReturnRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rentals")
public class RentalController {

    private final IRentalService service;
    private final RentalConverter converter;
    private final InvoiceConverter invoiceConverter;

    public RentalController(IRentalService service, RentalConverter converter, InvoiceConverter invoiceConverter) {
        this.service = service;
        this.converter = converter;
        this.invoiceConverter = invoiceConverter;
    }

    /** Pick-up at the counter: reservation -> rental contract. */
    @PostMapping("/pickup/{reservationId}")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public RentalDto pickUp(@PathVariable Long reservationId, @Valid @RequestBody PickupRequest req, Authentication auth) {
        return converter.toDto(service.pickUp(reservationId, auth.getName(), req.mileage(), req.fuelLevel()));
    }

    /** Return at the counter: closes the rental and returns the computed invoice. */
    @PostMapping("/{id}/return")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    public InvoiceDto returnVehicle(@PathVariable Long id, @Valid @RequestBody ReturnRequest req) {
        return invoiceConverter.toDto(service.returnVehicle(id, req.returnDate(), req.mileage(), req.fuelLevel()));
    }

    @GetMapping("/active")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    public List<RentalDto> active() { return service.findActive().stream().map(converter::toDto).toList(); }

    /** Agent: the rentals he/she handled. */
    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    public List<RentalDto> mine(Authentication auth) {
        return service.findByAgent(auth.getName()).stream().map(converter::toDto).toList();
    }

    /** Administrator: everything (most recent 300). */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<RentalDto> all() { return service.findRecent(300).stream().map(converter::toDto).toList(); }
}
