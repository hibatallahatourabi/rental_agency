package ma.uir.awd.service.impl;

import ma.uir.awd.entity.Reservation;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Turns a reservation into the numeric feature vector used by the late-return model.
 * Only information known BEFORE the car leaves is used (no data leakage from the return).
 */
final class LateRiskFeatures {
    private LateRiskFeatures() { }

    static final List<String> BASE_NAMES = List.of(
            "durationDays", "dailyRate", "highSeason", "weekendReturn",
            "equipmentCount", "leadDays", "pastRentals", "pastLateRate");

    static List<String> names(List<String> categories) {
        List<String> n = new ArrayList<>(BASE_NAMES);
        for (String c : categories) n.add("category:" + c);
        return n;
    }

    /** Customer's late rate in previous rentals, smoothed towards 25% when there is little history. */
    static double smoothedLateRate(int past, int late) { return (late + 0.5) / (past + 2.0); }

    static double[] extract(Reservation r, int pastRentals, int pastLate, List<String> categories) {
        LocalDate start = r.getStartDate(), end = r.getEndDate();
        int month = start.getMonthValue();
        DayOfWeek endDay = end.getDayOfWeek();
        long lead = Math.min(60, Math.max(0, ChronoUnit.DAYS.between(r.getCreatedAt().toLocalDate(), start)));

        double[] x = new double[BASE_NAMES.size() + categories.size()];
        x[0] = Math.max(1, ChronoUnit.DAYS.between(start, end));
        x[1] = r.getVehicle().getDailyRate().doubleValue();
        x[2] = (month >= 6 && month <= 8) || month == 12 ? 1 : 0;                       // summer + December
        x[3] = endDay == DayOfWeek.FRIDAY || endDay == DayOfWeek.SATURDAY || endDay == DayOfWeek.SUNDAY ? 1 : 0;
        x[4] = r.getEquipments().size();
        x[5] = lead;
        x[6] = pastRentals;
        x[7] = smoothedLateRate(pastRentals, pastLate);
        int k = categories.indexOf(r.getVehicle().getCategory().getName());
        if (k >= 0) x[BASE_NAMES.size() + k] = 1;                                         // one-hot category
        return x;
    }

    /** Human wording for the "why" list shown to the agent. */
    static String label(String feature) {
        if (feature.startsWith("category:")) return "Category " + feature.substring(9);
        return switch (feature) {
            case "durationDays" -> "Rental length";
            case "dailyRate" -> "Daily rate";
            case "highSeason" -> "High season (summer/December)";
            case "weekendReturn" -> "Planned return on a weekend";
            case "equipmentCount" -> "Number of equipment items";
            case "leadDays" -> "Booking lead time";
            case "pastRentals" -> "Customer's number of past rentals";
            case "pastLateRate" -> "Customer's past late-return rate";
            default -> feature;
        };
    }
}
