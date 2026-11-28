package ma.uir.awd.ws.facade;

import jakarta.validation.Valid;
import ma.uir.awd.entity.ReservationStatus;
import ma.uir.awd.service.facade.IReservationService;
import ma.uir.awd.ws.converter.ReservationConverter;
import ma.uir.awd.ws.dto.ReservationDto;
import ma.uir.awd.ws.dto.ReservationRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final IReservationService service;
    private final ReservationConverter converter;

    public ReservationController(IReservationService service, ReservationConverter converter) {
        this.service = service;
        this.converter = converter;
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationDto create(@Valid @RequestBody ReservationRequest req, Authentication auth) {
        return converter.toDto(service.create(auth.getName(), req.vehicleId(), req.startDate(), req.endDate(), req.equipmentIds()));
    }

    /** The customer's own reservations. */
    @GetMapping("/mine")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<ReservationDto> mine(Authentication auth) {
        return service.findByCustomer(auth.getName()).stream().map(converter::toDto).toList();
    }

    /** Staff: reservations by status (default CONFIRMED = waiting for pick-up). */
    @GetMapping
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    public List<ReservationDto> byStatus(@RequestParam(defaultValue = "CONFIRMED") ReservationStatus status) {
        return service.findByStatus(status).stream().map(converter::toDto).toList();
    }

    @PutMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable Long id, Authentication auth) {
        boolean staff = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_AGENT") || a.getAuthority().equals("ROLE_ADMIN"));
        service.cancel(id, auth.getName(), staff);
    }
}
