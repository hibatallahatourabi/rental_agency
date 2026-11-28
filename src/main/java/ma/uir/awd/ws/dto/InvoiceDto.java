package ma.uir.awd.ws.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record InvoiceDto(
        Long id, Long rentalId, String customerName, String vehicleLabel,
        int rentalDays, BigDecimal dailyRate, BigDecimal rentalAmount, BigDecimal equipmentAmount,
        int lateDays, BigDecimal lateFees, BigDecimal vatRate, BigDecimal vatAmount, BigDecimal total,
        LocalDateTime issuedAt) { }
