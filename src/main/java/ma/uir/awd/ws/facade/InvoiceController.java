package ma.uir.awd.ws.facade;

import ma.uir.awd.service.facade.IInvoiceService;
import ma.uir.awd.ws.converter.InvoiceConverter;
import ma.uir.awd.ws.dto.InvoiceDto;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private final IInvoiceService service;
    private final InvoiceConverter converter;

    public InvoiceController(IInvoiceService service, InvoiceConverter converter) {
        this.service = service;
        this.converter = converter;
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<InvoiceDto> mine(Authentication auth) {
        return service.findByCustomer(auth.getName()).stream().map(converter::toDto).toList();
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<InvoiceDto> recent() { return service.findRecent(200).stream().map(converter::toDto).toList(); }
}
