package ma.uir.awd.ws.facade;

import jakarta.validation.Valid;
import ma.uir.awd.entity.Setting;
import ma.uir.awd.service.facade.ISettingService;
import ma.uir.awd.ws.dto.SettingDto;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Global settings: VAT rate and late-fee rate (administrator). */
@RestController
@RequestMapping("/api/settings")
public class SettingController {

    private final ISettingService service;

    public SettingController(ISettingService service) { this.service = service; }

    @GetMapping
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    public SettingDto get() { return toDto(service.get()); }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public SettingDto update(@Valid @RequestBody SettingDto dto) { return toDto(service.update(dto.vatRate(), dto.lateFeeRate())); }

    private SettingDto toDto(Setting s) { return new SettingDto(s.getVatRate(), s.getLateFeeRate()); }
}
