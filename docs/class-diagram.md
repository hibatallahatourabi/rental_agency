# UML class diagram (entities)

Paste the block into https://mermaid.live to view/export it, then redraw it by hand for the paper Step 1.
Add the DAO and service interfaces to the technical report (each `XxxDao` extends `JpaRepository`, each `IXxxService` is implemented by `XxxServiceImpl`).

```mermaid
classDiagram
    class AppUser {
        Long id
        String username
        String email
        String fullName
        String passwordHash
        Role role
        boolean enabled
    }
    class Category {
        Long id
        String name
        String description
    }
    class Vehicle {
        Long id
        String brand
        String model
        String licencePlate
        FuelType fuelType
        Gearbox gearbox
        int seats
        BigDecimal dailyRate
        int mileage
        String photoUrl
        VehicleStatus status
    }
    class MaintenanceLog {
        Long id
        LocalDate performedOn
        String type
        BigDecimal cost
        int mileage
    }
    class Equipment {
        Long id
        String name
        BigDecimal dailyPrice
    }
    class Reservation {
        Long id
        LocalDate startDate
        LocalDate endDate
        ReservationStatus status
        LocalDateTime createdAt
    }
    class Rental {
        Long id
        LocalDate pickupDate
        int pickupMileage
        int pickupFuel
        LocalDate returnDate
        Integer returnMileage
        Integer returnFuel
    }
    class Invoice {
        Long id
        int rentalDays
        BigDecimal dailyRate
        BigDecimal rentalAmount
        BigDecimal equipmentAmount
        int lateDays
        BigDecimal lateFees
        BigDecimal vatRate
        BigDecimal vatAmount
        BigDecimal total
        LocalDateTime issuedAt
    }
    class Setting {
        Long id
        BigDecimal vatRate
        BigDecimal lateFeeRate
    }
    Category "1" --> "0..*" Vehicle : groups
    Vehicle "1" --> "0..*" MaintenanceLog : history
    Vehicle "1" --> "0..*" Reservation : booked in
    AppUser "1" --> "0..*" Reservation : customer
    Reservation "0..*" --> "0..*" Equipment : optional equipment
    Reservation "1" --> "0..1" Rental : becomes
    AppUser "1" --> "0..*" Rental : agent
    Rental "1" --> "0..1" Invoice : produces
```

One-to-many: Category-Vehicle, Vehicle-Reservation, Vehicle-MaintenanceLog, AppUser-Reservation.
Many-to-many: **Reservation - Equipment** (join table `reservation_equipment`).
