package ma.uir.awd.ws.facade;

import ma.uir.awd.service.facade.ILateRiskService;
import ma.uir.awd.service.ml.ModelMetrics;
import ma.uir.awd.ws.converter.MlConverter;
import ma.uir.awd.ws.dto.MlMetricsDto;
import ma.uir.awd.ws.dto.RiskDto;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Machine-learning endpoints. The controller only calls the business interface ILateRiskService. */
@RestController
@RequestMapping("/api/ml")
public class MlController {

    private final ILateRiskService service;
    private final MlConverter converter;

    public MlController(ILateRiskService service, MlConverter converter) {
        this.service = service;
        this.converter = converter;
    }

    /** Agent, at pick-up: predicted risk that this rental ends with a late return. */
    @GetMapping("/late-risk/{reservationId}")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    public RiskDto lateRisk(@PathVariable Long reservationId) { return converter.toDto(service.predict(reservationId)); }

    /** Administrator: metrics of the model currently in use (204 if there is no model yet). */
    @GetMapping("/metrics")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MlMetricsDto> metrics() {
        ModelMetrics m = service.getMetrics();
        return m == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(converter.toDto(m));
    }

    /** Administrator: retrain on the current history and save the new model. */
    @PostMapping("/retrain")
    @PreAuthorize("hasRole('ADMIN')")
    public MlMetricsDto retrain() { return converter.toDto(service.retrain()); }
}
