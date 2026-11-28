package ma.uir.awd.ws.facade;

import ma.uir.awd.service.facade.IInvoiceService;
import ma.uir.awd.ws.dto.RevenueDto;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Map;

/** Revenue dashboard (administrator). */
@RestController
@RequestMapping("/api/stats")
@PreAuthorize("hasRole('ADMIN')")
public class StatsController {

    private final IInvoiceService invoiceService;

    public StatsController(IInvoiceService invoiceService) { this.invoiceService = invoiceService; }

    @GetMapping("/revenue")
    public RevenueDto revenue() {
        Map<String, BigDecimal> byMonth = invoiceService.revenueByMonth();
        Map<String, BigDecimal> byCategory = invoiceService.revenueByCategory();
        BigDecimal total = byCategory.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        long count = invoiceService.count();
        return new RevenueDto(total, count, byMonth, byCategory);
    }
}
