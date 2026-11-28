package ma.uir.awd.ws.facade;

import jakarta.validation.Valid;
import ma.uir.awd.entity.FuelType;
import ma.uir.awd.entity.Gearbox;
import ma.uir.awd.service.facade.IVehicleService;
import ma.uir.awd.ws.converter.MaintenanceConverter;
import ma.uir.awd.ws.converter.VehicleConverter;
import ma.uir.awd.ws.dto.MaintenanceDto;
import ma.uir.awd.ws.dto.VehicleDto;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

    private final IVehicleService service;
    private final VehicleConverter converter;
    private final MaintenanceConverter maintenanceConverter;

    public VehicleController(IVehicleService service, VehicleConverter converter, MaintenanceConverter maintenanceConverter) {
        this.service = service;
        this.converter = converter;
        this.maintenanceConverter = maintenanceConverter;
    }

    /** Advanced search: category, fuel, gearbox, price range, availability over a date range. */
    @GetMapping
    public List<VehicleDto> search(@RequestParam(required = false) Long categoryId,
                                   @RequestParam(required = false) FuelType fuelType,
                                   @RequestParam(required = false) Gearbox gearbox,
                                   @RequestParam(required = false) BigDecimal minPrice,
                                   @RequestParam(required = false) BigDecimal maxPrice,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.search(categoryId, fuelType, gearbox, minPrice, maxPrice, from, to).stream().map(converter::toDto).toList();
    }

    @GetMapping("/{id}")
    public VehicleDto get(@PathVariable Long id) { return converter.toDto(service.findById(id)); }

    @PostMapping
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleDto create(@Valid @RequestBody VehicleDto dto) { return converter.toDto(service.create(converter.toEntity(dto))); }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    public VehicleDto update(@PathVariable Long id, @Valid @RequestBody VehicleDto dto) {
        return converter.toDto(service.update(id, converter.toEntity(dto)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.delete(id); }

    // ----- maintenance log -----
    @GetMapping("/{id}/maintenance")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    public List<MaintenanceDto> maintenance(@PathVariable Long id) {
        return service.maintenanceHistory(id).stream().map(maintenanceConverter::toDto).toList();
    }

    @PostMapping("/{id}/maintenance")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public MaintenanceDto startMaintenance(@PathVariable Long id, @Valid @RequestBody MaintenanceDto dto) {
        return maintenanceConverter.toDto(service.startMaintenance(id, maintenanceConverter.toEntity(dto)));
    }

    @PostMapping("/{id}/maintenance/end")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void endMaintenance(@PathVariable Long id) { service.endMaintenance(id); }
}
