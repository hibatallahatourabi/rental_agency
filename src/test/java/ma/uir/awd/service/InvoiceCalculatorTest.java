package ma.uir.awd.service;

import ma.uir.awd.entity.*;
import ma.uir.awd.service.impl.InvoiceCalculator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InvoiceCalculatorTest {

    private Rental rentalWithEquipment() {
        Vehicle v = new Vehicle();
        v.setDailyRate(new BigDecimal("100.00"));
        Equipment gps = new Equipment();
        gps.setName("GPS");
        gps.setDailyPrice(new BigDecimal("10.00"));
        Set<Equipment> eq = new HashSet<>();
        eq.add(gps);
        Reservation r = new Reservation();
        r.setVehicle(v);
        r.setStartDate(LocalDate.of(2026, 12, 10));
        r.setEndDate(LocalDate.of(2026, 12, 12));      // 2 rental days
        r.setEquipments(eq);
        Rental rental = new Rental();
        rental.setReservation(r);
        return rental;
    }

    @Test
    void invoiceWithTwoLateDaysIncludesLateFeesAndVat() {
        InvoiceCalculator calc = new InvoiceCalculator();
        Invoice i = calc.compute(rentalWithEquipment(), LocalDate.of(2026, 12, 14),
                new BigDecimal("0.2000"), new BigDecimal("1.50"));

        assertEquals(2, i.getRentalDays());
        assertEquals(new BigDecimal("200.00"), i.getRentalAmount());     // 2 x 100
        assertEquals(new BigDecimal("20.00"), i.getEquipmentAmount());   // 2 x 10
        assertEquals(2, i.getLateDays());
        assertEquals(new BigDecimal("300.00"), i.getLateFees());         // 2 x 100 x 1.5
        assertEquals(new BigDecimal("104.00"), i.getVatAmount());        // 20% of 520
        assertEquals(new BigDecimal("624.00"), i.getTotal());
    }

    @Test
    void onTimeReturnHasNoLateFees() {
        InvoiceCalculator calc = new InvoiceCalculator();
        Invoice i = calc.compute(rentalWithEquipment(), LocalDate.of(2026, 12, 12),
                new BigDecimal("0.2000"), new BigDecimal("1.50"));

        assertEquals(0, i.getLateDays());
        assertEquals(new BigDecimal("0.00"), i.getLateFees());
        assertEquals(new BigDecimal("264.00"), i.getTotal());            // (200 + 20) x 1.2
    }
}
