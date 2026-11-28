package ma.uir.awd.ws.facade;

import jakarta.validation.Valid;
import ma.uir.awd.service.facade.IEquipmentService;
import ma.uir.awd.ws.converter.EquipmentConverter;
import ma.uir.awd.ws.dto.EquipmentDto;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/equipment")
public class EquipmentController {

    private final IEquipmentService service;
    private final EquipmentConverter converter;

    public EquipmentController(IEquipmentService service, EquipmentConverter converter) {
        this.service = service;
        this.converter = converter;
    }

    @GetMapping
    public List<EquipmentDto> list() { return service.findAll().stream().map(converter::toDto).toList(); }

    @PostMapping
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public EquipmentDto create(@Valid @RequestBody EquipmentDto dto) { return converter.toDto(service.create(converter.toEntity(dto))); }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    public EquipmentDto update(@PathVariable Long id, @Valid @RequestBody EquipmentDto dto) {
        return converter.toDto(service.update(id, converter.toEntity(dto)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.delete(id); }
}
