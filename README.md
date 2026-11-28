# Car Rental Agency Management

AWD (JEE) 2026/2027, 4th year semester project. **Option 2: Spring Boot** (Spring Data JPA, service facade/impl,
REST web services with DTOs and converters). Because the whole project is Spring Boot, the Spring Boot bonus is already included.

## Stack
Java 17, Maven, Spring Boot 3.2 (Web, Data JPA, Security, Validation), Hibernate, MySQL, BCrypt, plain HTML/CSS/JS front-end
(served by Spring Boot from `src/main/resources/static`).

## Run it

### With MySQL (graded setup)
1. Install MySQL and start it. The database `car_rental` is created automatically.
2. Set your credentials (defaults: user `root`, empty password):
   ```bash
   export DB_USER=root
   export DB_PASSWORD=your_password
   ```
3. ```bash
   mvn spring-boot:run
   ```
   or build and run the jar: `mvn package` then `java -jar target/car-rental-1.0.0.jar`
4. Open http://localhost:8080

### Quick demo without MySQL (in-memory H2)
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

On the first start with an empty database the **data seeder** (`ma.uir.awd.seed.DataSeeder`) creates users, categories,
equipment, 25 vehicles and well over 1,000 completed rentals over 2 years, then the ML model is trained automatically
and saved to `data/late-risk-model.bin`. Startup takes a few extra seconds the first time.

### Demo logins
| Role | Username | Password |
|---|---|---|
| Administrator | admin | admin123 |
| Agent | agent1 / agent2 | agent123 |
| Customer | customer1 ... customer60 | customer123 |

Seeded demo situations: one **overdue** rental (red), one rental in progress, four reservations waiting for pick-up,
one vehicle under maintenance.

## Architecture (each layer calls only the interface of the layer below)
```
ma.uir.awd
 |-- entity            JPA entities (AppUser, Category, Vehicle, MaintenanceLog, Equipment, Reservation, Rental, Invoice, Setting)
 |-- dao               Spring Data repositories (UserDao, VehicleDao, ReservationDao, ...)
 |-- service
 |    |-- facade       business interfaces (IVehicleService, IReservationService, IRentalService, ILateRiskService, ...)
 |    |-- impl         business rules: conflict detection, pick-up, return, invoice, ML
 |    |-- ml           ML building blocks (LogisticRegression, Evaluation, ModelMetrics ...)
 |    '-- exception
 |-- ws
 |    |-- facade       REST controllers (only call service.facade interfaces)
 |    |-- dto          objects exchanged as JSON (Java records + Bean Validation)
 |    '-- converter    DTO <-> entity
 |-- config            SecurityConfig (BCrypt, session auth), ML start-up
 '-- seed              DataSeeder (training data generator)
```
Business rules live in the service layer only: conflict detection (`ReservationServiceImpl`), invoice computation
(`InvoiceCalculator`), ML (`LateRiskServiceImpl`).

Associations: one-to-many / many-to-one: Vehicle <-> Reservation, Vehicle <-> MaintenanceLog, Category <-> Vehicle,
User <-> Reservation. Many-to-many: **Reservation <-> Equipment** (join table `reservation_equipment`).

## REST API (summary)
| Area | Endpoints | Roles |
|---|---|---|
| Auth | `POST /api/auth/register, /login, /logout`, `GET /api/auth/me` | public / any |
| Users | `/api/users` CRUD | admin |
| Categories | `GET` any, `POST/PUT/DELETE /api/categories` | admin |
| Equipment | `GET` any, CRUD `/api/equipment` | agent, admin |
| Vehicles | `GET /api/vehicles?categoryId&fuelType&gearbox&minPrice&maxPrice&from&to`, CRUD, `/{id}/maintenance` | search: all; write: agent, admin |
| Reservations | `POST /api/reservations`, `GET /mine`, `GET ?status=`, `PUT /{id}/cancel` | customer / agent |
| Rentals | `POST /api/rentals/pickup/{reservationId}`, `POST /{id}/return`, `GET /active, /mine`, `GET /api/rentals` | agent, admin |
| Invoices | `GET /api/invoices/mine`, `GET /api/invoices` | customer / admin |
| Settings | `GET/PUT /api/settings` (VAT, late-fee rate) | agent read, admin write |
| Revenue | `GET /api/stats/revenue` | admin |
| ML | `GET /api/ml/late-risk/{reservationId}`, `GET /api/ml/metrics`, `POST /api/ml/retrain` | agent / admin |

## Tests
`mvn test` runs unit tests: overlapping reservation refused, vehicle under maintenance refused, invoice with late days and VAT.

## Machine learning (short version; details in `docs/REPORT.md`)
Classification: **will this rental end with a late return?** Shown to the agent at pick-up as a labelled prediction with the
main factors. Trained from the rental history read through `RentalDao`, 80/20 split, logistic regression,
metrics (accuracy, precision, recall, F1, AUC) compared with a majority-class baseline, model persisted to disk,
retraining button for the administrator.

## SQL schema
A reference schema is in `docs/schema.sql`. Hibernate creates the same tables (`spring.jpa.hibernate.ddl-auto=update`). To export the real one after the first run:
```bash
mysqldump -u root -p --no-data car_rental > docs/schema.sql
```
The data-seeding script is `src/main/java/ma/uir/awd/seed/DataSeeder.java` (runs automatically on an empty database).

## Push to GitHub (team of up to 4)
One person (the owner) does steps 1-3, the others only clone.
```bash
# 1. create an EMPTY repository on github.com (no README), add teammates in Settings > Collaborators
# 2. in the project folder:
git init
git add .
git commit -m "Initial commit: Spring Boot car rental project"
git branch -M main
git remote add origin https://github.com/<user>/<repo>.git
git push -u origin main
# 3. teammates:
git clone https://github.com/<user>/<repo>.git
```
Daily work: `git pull`, create a branch per task (`git checkout -b feature/fleet`), `git add . && git commit -m "..."`,
`git push -u origin feature/fleet`, then a Pull Request on GitHub.
If GitHub asks for a password, use a Personal Access Token (Settings > Developer settings) or sign in with GitHub Desktop / IntelliJ.

## Division of work (suggested)
1. Foundation and security: config, users, Spring Security, categories, settings
2. Fleet: vehicles, maintenance, equipment, search
3. Rentals and billing: reservation, conflict detection, pick-up, return, invoice, history
4. Machine learning and seeding: DataSeeder, ML service, metrics, report ML section
Everyone must be able to explain the whole project at the defence.
