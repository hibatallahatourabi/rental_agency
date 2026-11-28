package ma.uir.awd.service.impl;

import ma.uir.awd.entity.Equipment;
import ma.uir.awd.entity.Invoice;
import ma.uir.awd.entity.Rental;
import ma.uir.awd.entity.Reservation;
import ma.uir.awd.entity.Vehicle;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Business rule: invoice = rental days x daily rate + equipment x days + late fees + VAT.
 *   days      = max(1, returnDatePlanned - pickupDatePlanned)
 *   lateDays  = max(0, actualReturn - plannedReturn)
 *   lateFees  = lateDays x dailyRate x lateFeeRate
 *   VAT       = (rental + equipment + lateFees) x vatRate
 */
@Component
public class InvoiceCalculator {

    public Invoice compute(Rental rental, LocalDate actualReturn, BigDecimal vatRate, BigDecimal lateFeeRate) {
        Reservation res = rental.getReservation();
        Vehicle vehicle = res.getVehicle();

        int days = (int) Math.max(1, ChronoUnit.DAYS.between(res.getStartDate(), res.getEndDate()));
        int lateDays = (int) Math.max(0, ChronoUnit.DAYS.between(res.getEndDate(), actualReturn));

        BigDecimal rate = vehicle.getDailyRate();
        BigDecimal rentalAmount = rate.multiply(BigDecimal.valueOf(days));
        BigDecimal equipmentPerDay = res.getEquipments().stream()
                .map(Equipment::getDailyPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal equipmentAmount = equipmentPerDay.multiply(BigDecimal.valueOf(days));
        BigDecimal lateFees = rate.multiply(lateFeeRate).multiply(BigDecimal.valueOf(lateDays));
        BigDecimal subtotal = rentalAmount.add(equipmentAmount).add(lateFees);
        BigDecimal vat = subtotal.multiply(vatRate);

        Invoice inv = new Invoice();
        inv.setRental(rental);
        inv.setRentalDays(days);
        inv.setDailyRate(money(rate));
        inv.setRentalAmount(money(rentalAmount));
        inv.setEquipmentAmount(money(equipmentAmount));
        inv.setLateDays(lateDays);
        inv.setLateFees(money(lateFees));
        inv.setVatRate(vatRate);
        inv.setVatAmount(money(vat));
        inv.setTotal(money(subtotal).add(money(vat)));
        inv.setIssuedAt(LocalDateTime.of(actualReturn, java.time.LocalTime.NOON));
        return inv;
    }

    private static BigDecimal money(BigDecimal v) { return v.setScale(2, RoundingMode.HALF_UP); }
}
