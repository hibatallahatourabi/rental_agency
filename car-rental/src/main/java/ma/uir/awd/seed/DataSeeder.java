package ma.uir.awd.seed;

import ma.uir.awd.dao.*;
import ma.uir.awd.entity.*;
import ma.uir.awd.service.impl.InvoiceCalculator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

/**
 * DATA-SEEDING SCRIPT. Runs once, on an empty database, and fills it with a realistic history:
 * 2 years, ~1,900 completed rentals, 25 vehicles, 60 customers, invoices computed with the real business rule.
 *
 * Patterns deliberately put in the data (the ML model must find them, see docs/REPORT.md):
 *  - SEASONALITY : June-August and December have more rentals (shorter gaps) and more late returns
 *  - CATEGORIES  : SUVs and minivans are rented more in summer; minivans/SUVs are returned late more often, luxury less
 *  - WEEKENDS    : many rentals start on Friday; a planned return on Fri/Sat/Sun is more often late
 *  - DURATION    : longer rentals are more often late
 *  - LEAD TIME   : last-minute bookings (0-1 day ahead) are more often late
 *  - CUSTOMER PROFILE : 40% reliable, 40% average, 20% risky customers (hidden); the model only sees their history
 * The "late" outcome is drawn from a logistic probability of these factors, so there is real noise to learn through.
 */
@Component
@Order(1)
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserDao userDao;
    private final CategoryDao categoryDao;
    private final EquipmentDao equipmentDao;
    private final VehicleDao vehicleDao;
    private final MaintenanceLogDao maintenanceDao;
    private final ReservationDao reservationDao;
    private final RentalDao rentalDao;
    private final InvoiceDao invoiceDao;
    private final SettingDao settingDao;
    private final PasswordEncoder encoder;
    private final InvoiceCalculator calculator;
    private final boolean enabled;

    public DataSeeder(UserDao userDao, CategoryDao categoryDao, EquipmentDao equipmentDao, VehicleDao vehicleDao,
                      MaintenanceLogDao maintenanceDao, ReservationDao reservationDao, RentalDao rentalDao,
                      InvoiceDao invoiceDao, SettingDao settingDao, PasswordEncoder encoder,
                      InvoiceCalculator calculator, @Value("${app.seed.enabled:true}") boolean enabled) {
        this.userDao = userDao;
        this.categoryDao = categoryDao;
        this.equipmentDao = equipmentDao;
        this.vehicleDao = vehicleDao;
        this.maintenanceDao = maintenanceDao;
        this.reservationDao = reservationDao;
        this.rentalDao = rentalDao;
        this.invoiceDao = invoiceDao;
        this.settingDao = settingDao;
        this.encoder = encoder;
        this.calculator = calculator;
        this.enabled = enabled;
    }

    private static final class Slot {
        final int vi; final int cat; final LocalDate start; final LocalDate end;
        Slot(int vi, int cat, LocalDate start, LocalDate end) { this.vi = vi; this.cat = cat; this.start = start; this.end = end; }
    }

    private static final String[][] VEHICLES = {
            {"0", "Dacia", "Logan", "DIESEL", "MANUAL", "5"}, {"0", "Renault", "Clio", "PETROL", "MANUAL", "5"},
            {"0", "Peugeot", "208", "PETROL", "MANUAL", "5"}, {"0", "Hyundai", "i20", "PETROL", "MANUAL", "5"},
            {"0", "Citroen", "C3", "DIESEL", "MANUAL", "5"},
            {"1", "Volkswagen", "Golf", "DIESEL", "MANUAL", "5"}, {"1", "Peugeot", "308", "DIESEL", "AUTOMATIC", "5"},
            {"1", "Toyota", "Corolla", "HYBRID", "AUTOMATIC", "5"}, {"1", "Seat", "Leon", "PETROL", "MANUAL", "5"},
            {"1", "Kia", "Ceed", "DIESEL", "AUTOMATIC", "5"},
            {"2", "Dacia", "Duster", "DIESEL", "MANUAL", "5"}, {"2", "Hyundai", "Tucson", "DIESEL", "AUTOMATIC", "5"},
            {"2", "Peugeot", "3008", "DIESEL", "AUTOMATIC", "5"}, {"2", "Toyota", "RAV4", "HYBRID", "AUTOMATIC", "5"},
            {"2", "Kia", "Sportage", "DIESEL", "AUTOMATIC", "5"},
            {"3", "Dacia", "Lodgy", "DIESEL", "MANUAL", "7"}, {"3", "Citroen", "Berlingo", "DIESEL", "MANUAL", "5"},
            {"3", "Volkswagen", "Touran", "DIESEL", "AUTOMATIC", "7"}, {"3", "Ford", "Tourneo", "DIESEL", "MANUAL", "8"},
            {"3", "Renault", "Espace", "DIESEL", "AUTOMATIC", "7"},
            {"4", "Mercedes", "C 220", "DIESEL", "AUTOMATIC", "5"}, {"4", "BMW", "320d", "DIESEL", "AUTOMATIC", "5"},
            {"4", "Audi", "A6", "DIESEL", "AUTOMATIC", "5"}, {"4", "Mercedes", "GLC", "DIESEL", "AUTOMATIC", "5"},
            {"4", "Tesla", "Model 3", "ELECTRIC", "AUTOMATIC", "5"}
    };
    private static final String[] CAT_NAMES = {"Economy", "Compact", "SUV", "Minivan", "Luxury"};
    private static final String[] CAT_DESC = {"Small and cheap, ideal for the city", "Comfortable everyday cars",
            "High seating, good for roads and trips", "7-8 seats for families and groups", "Premium cars"};
    private static final double[] CAT_RATE = {30, 42, 75, 80, 150};

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled || userDao.count() > 0) return;
        log.info("Empty database: seeding demo data (this takes a few seconds)...");

        Random rnd = new Random(2026);
        LocalDate today = LocalDate.now();
        BigDecimal vat = new BigDecimal("0.2000");
        BigDecimal lateFeeRate = new BigDecimal("1.50");
        settingDao.save(new Setting(1L, vat, lateFeeRate));

        // ---------- users ----------
        String adminHash = encoder.encode("admin123"), agentHash = encoder.encode("agent123"), custHash = encoder.encode("customer123");
        userDao.save(user("admin", "admin@carrental.ma", "Administrator", Role.ADMIN, adminHash));
        List<AppUser> agents = new ArrayList<>();
        agents.add(userDao.save(user("agent1", "agent1@carrental.ma", "Samir Counter", Role.AGENT, agentHash)));
        agents.add(userDao.save(user("agent2", "agent2@carrental.ma", "Leila Counter", Role.AGENT, agentHash)));

        String[] first = {"Youssef", "Salma", "Omar", "Hiba", "Karim", "Imane", "Mehdi", "Nada", "Anas", "Lina"};
        String[] last = {"Alaoui", "Benani", "Cherkaoui", "Idrissi", "Tazi", "Fassi"};
        int nCustomers = 60;
        double[] propensity = new double[nCustomers];            // hidden customer profile (reliable / average / risky)
        List<AppUser> customers = new ArrayList<>();
        for (int i = 0; i < nCustomers; i++) {
            String name = first[i % 10] + " " + last[(i / 10) % 6];
            customers.add(user("customer" + (i + 1), "customer" + (i + 1) + "@mail.ma", name, Role.CUSTOMER, custHash));
            double r = rnd.nextDouble();
            propensity[i] = r < 0.4 ? -1.2 : r < 0.8 ? 0.0 : 1.6;
        }
        userDao.saveAll(customers);

        // ---------- categories, equipment, vehicles ----------
        List<Category> cats = new ArrayList<>();
        for (int i = 0; i < CAT_NAMES.length; i++) {
            Category c = new Category();
            c.setName(CAT_NAMES[i]);
            c.setDescription(CAT_DESC[i]);
            cats.add(categoryDao.save(c));
        }
        List<Equipment> equipments = new ArrayList<>();
        equipments.add(equipment("GPS", "5.00"));
        equipments.add(equipment("Child seat", "4.00"));
        equipments.add(equipment("Extra driver", "8.00"));
        equipments.add(equipment("Wi-Fi hotspot", "3.50"));
        equipmentDao.saveAll(equipments);

        List<Vehicle> vehicles = new ArrayList<>();
        int[] odo = new int[VEHICLES.length];
        for (int i = 0; i < VEHICLES.length; i++) {
            String[] s = VEHICLES[i];
            int cat = Integer.parseInt(s[0]);
            Vehicle v = new Vehicle();
            v.setCategory(cats.get(cat));
            v.setBrand(s[1]);
            v.setModel(s[2]);
            v.setFuelType(FuelType.valueOf(s[3]));
            v.setGearbox(Gearbox.valueOf(s[4]));
            v.setSeats(Integer.parseInt(s[5]));
            v.setDailyRate(BigDecimal.valueOf(Math.round(CAT_RATE[cat] * (1 + 0.3 * rnd.nextDouble()) / 5) * 5L).setScale(2));
            v.setLicencePlate(String.format("%d-A-%d", 20000 + i * 311, 6 + i * 3));
            odo[i] = 5000 + rnd.nextInt(60000);
            v.setMileage(odo[i]);
            v.setPhotoUrl("/img/car.svg");
            v.setStatus(VehicleStatus.AVAILABLE);
            vehicles.add(v);
        }
        vehicleDao.saveAll(vehicles);

        // ---------- rental slots for the last 2 years, with seasonality ----------
        LocalDate histStart = today.minusDays(730), histEnd = today.minusDays(12);
        int[] durations = {1, 2, 3, 4, 5, 7, 10, 14};
        double[] durationWeights = {.08, .15, .20, .17, .14, .14, .08, .04};
        List<Slot> slots = new ArrayList<>();
        for (int vi = 0; vi < vehicles.size(); vi++) {
            int cat = Integer.parseInt(VEHICLES[vi][0]);
            LocalDate cur = histStart.plusDays(rnd.nextInt(10));
            while (true) {
                int m = cur.getMonthValue();
                boolean summer = m >= 6 && m <= 8, highSeason = summer || m == 12;
                double meanGap = 5.0;
                if (highSeason) meanGap *= 0.6;                         // busier in summer and December
                if (summer && (cat == 2 || cat == 3)) meanGap *= 0.7;   // families: SUVs and minivans in summer
                if (!highSeason && cat <= 1) meanGap *= 0.9;            // small cars sell a bit more off-season
                int gap = (int) Math.max(1, Math.round(meanGap * (0.4 + 1.2 * rnd.nextDouble())));
                LocalDate start = cur.plusDays(gap);
                DayOfWeek dow = start.getDayOfWeek();
                if (dow != DayOfWeek.FRIDAY && dow != DayOfWeek.SATURDAY && rnd.nextDouble() < 0.35)
                    start = start.with(TemporalAdjusters.next(DayOfWeek.FRIDAY));          // weekend pick-ups
                double u = rnd.nextDouble(), acc = 0;
                int dur = durations[durations.length - 1];
                for (int k = 0; k < durations.length; k++) { acc += durationWeights[k]; if (u < acc) { dur = durations[k]; break; } }
                if (summer && rnd.nextDouble() < 0.3) dur += 3;                            // longer holidays
                LocalDate end = start.plusDays(dur);
                if (end.isAfter(histEnd)) break;
                slots.add(new Slot(vi, cat, start, end));
                cur = end;
            }
        }
        slots.sort(Comparator.<Slot, LocalDate>comparing(s -> s.start).thenComparing(s -> s.vi));

        // ---------- turn slots into reservations, rentals and invoices (chronological) ----------
        List<Reservation> reservations = new ArrayList<>();
        List<Rental> rentals = new ArrayList<>();
        List<Invoice> invoices = new ArrayList<>();
        for (Slot s : slots) {
            int ci = rnd.nextInt(nCustomers);
            double u = rnd.nextDouble();
            int lead = u < 0.10 ? 0 : u < 0.20 ? 1 : 2 + rnd.nextInt(28);
            double ue = rnd.nextDouble();
            int nEq = ue < 0.5 ? 0 : ue < 0.85 ? 1 : 2;
            Set<Equipment> eq = new HashSet<>();
            while (eq.size() < nEq) eq.add(equipments.get(rnd.nextInt(equipments.size())));

            int dur = (int) ChronoUnit.DAYS.between(s.start, s.end);
            int m = s.start.getMonthValue();
            boolean highSeason = (m >= 6 && m <= 8) || m == 12;
            DayOfWeek endDay = s.end.getDayOfWeek();
            boolean weekendReturn = endDay == DayOfWeek.FRIDAY || endDay == DayOfWeek.SATURDAY || endDay == DayOfWeek.SUNDAY;
            double z = -1.9
                    + (highSeason ? 1.0 : 0) + (weekendReturn ? 0.8 : 0)
                    + (s.cat == 3 ? 0.7 : s.cat == 2 ? 0.4 : s.cat == 4 ? -0.5 : 0)
                    + 0.12 * (Math.min(dur, 14) - 4)
                    + (lead <= 1 ? 0.7 : 0)
                    + propensity[ci];
            boolean late = rnd.nextDouble() < 1.0 / (1.0 + Math.exp(-z));

            Vehicle v = vehicles.get(s.vi);
            Reservation res = new Reservation();
            res.setCustomer(customers.get(ci));
            res.setVehicle(v);
            res.setStartDate(s.start);
            res.setEndDate(s.end);
            res.setStatus(ReservationStatus.COMPLETED);
            res.setCreatedAt(s.start.minusDays(lead).atTime(10, 0));
            res.setEquipments(eq);
            reservations.add(res);

            Rental rental = new Rental();
            rental.setReservation(res);
            rental.setAgent(agents.get(rnd.nextInt(agents.size())));
            rental.setPickupDate(s.start);
            rental.setPickupMileage(odo[s.vi]);
            rental.setPickupFuel(70 + rnd.nextInt(31));
            LocalDate returned = late ? s.end.plusDays(1 + rnd.nextInt(3)) : s.end;
            rental.setReturnDate(returned);
            odo[s.vi] += Math.max(1, dur) * (60 + rnd.nextInt(180));
            rental.setReturnMileage(odo[s.vi]);
            rental.setReturnFuel(15 + rnd.nextInt(70));
            rentals.add(rental);

            invoices.add(calculator.compute(rental, returned, vat, lateFeeRate));
        }
        reservationDao.saveAll(reservations);
        rentalDao.saveAll(rentals);
        invoiceDao.saveAll(invoices);
        for (int i = 0; i < vehicles.size(); i++) vehicles.get(i).setMileage(odo[i]);

        // ---------- maintenance history ----------
        String[] maintTypes = {"Oil change", "Tyres", "Brakes", "Technical inspection", "Air conditioning"};
        List<MaintenanceLog> logs = new ArrayList<>();
        for (int i = 0; i < vehicles.size(); i++) {
            int n = 2 + rnd.nextInt(3);
            for (int k = 0; k < n; k++) {
                MaintenanceLog ml = new MaintenanceLog();
                ml.setVehicle(vehicles.get(i));
                ml.setPerformedOn(today.minusDays(30 + rnd.nextInt(670)));
                ml.setType(maintTypes[rnd.nextInt(maintTypes.length)]);
                ml.setCost(BigDecimal.valueOf(200 + rnd.nextInt(2300)).setScale(2));
                ml.setMileage(Math.max(0, odo[i] - rnd.nextInt(40000)));
                logs.add(ml);
            }
        }
        maintenanceDao.saveAll(logs);

        // ---------- live demo situations ----------
        // 1) an OVERDUE rental (planned return 2 days ago, car still out) -> shown in red
        openRental(vehicles.get(0), customers.get(0), agents.get(0), today.minusDays(6), today.minusDays(2), Set.of());
        // 2) a rental in progress, on time
        openRental(vehicles.get(1), customers.get(1), agents.get(1), today.minusDays(2), today.plusDays(3), Set.of(equipments.get(0)));
        // 3) four upcoming reservations waiting for pick-up at the counter
        for (int i = 0; i < 4; i++) {
            Reservation r = new Reservation();
            r.setCustomer(customers.get(i + 2));
            r.setVehicle(vehicles.get(2 + i * 5));
            r.setStartDate(today.plusDays(i));
            r.setEndDate(today.plusDays(i + 4 + i));
            r.setStatus(ReservationStatus.CONFIRMED);
            r.setCreatedAt(LocalDateTime.now().minusDays(i + 1));
            r.setEquipments(i % 2 == 0 ? new HashSet<Equipment>(Set.of(equipments.get(1))) : new HashSet<Equipment>());
            reservationDao.save(r);
        }
        // 4) a vehicle under maintenance right now
        Vehicle inShop = vehicles.get(9);
        inShop.setStatus(VehicleStatus.MAINTENANCE);
        MaintenanceLog now = new MaintenanceLog();
        now.setVehicle(inShop);
        now.setPerformedOn(today);
        now.setType("Brakes");
        now.setCost(new BigDecimal("950.00"));
        now.setMileage(inShop.getMileage());
        maintenanceDao.save(now);

        log.info("Seeding done: {} completed rentals, {} vehicles, {} customers. Logins: admin/admin123, agent1/agent123, customer1/customer123",
                rentals.size(), vehicles.size(), customers.size());
    }

    private void openRental(Vehicle v, AppUser customer, AppUser agent, LocalDate start, LocalDate end, Set<Equipment> eq) {
        Reservation res = new Reservation();
        res.setCustomer(customer);
        res.setVehicle(v);
        res.setStartDate(start);
        res.setEndDate(end);
        res.setStatus(ReservationStatus.PICKED_UP);
        res.setCreatedAt(start.minusDays(5).atTime(10, 0));
        res.setEquipments(new HashSet<>(eq));
        reservationDao.save(res);
        Rental r = new Rental();
        r.setReservation(res);
        r.setAgent(agent);
        r.setPickupDate(start);
        r.setPickupMileage(v.getMileage());
        r.setPickupFuel(100);
        rentalDao.save(r);
        v.setStatus(VehicleStatus.RENTED);
    }

    private static AppUser user(String username, String email, String fullName, Role role, String hash) {
        AppUser u = new AppUser();
        u.setUsername(username);
        u.setEmail(email);
        u.setFullName(fullName);
        u.setRole(role);
        u.setPasswordHash(hash);
        u.setEnabled(true);
        return u;
    }

    private static Equipment equipment(String name, String price) {
        Equipment e = new Equipment();
        e.setName(name);
        e.setDailyPrice(new BigDecimal(price));
        return e;
    }
}
