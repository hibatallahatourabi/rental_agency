# Project guide: Car Rental Agency Management

AWD (JEE) 2026/2027, 4th year. Option 2: Spring Boot. Presentation: **9 December**.
Repository: https://github.com/Mohamedelf/rental_agency

---

## 1. What was built

A web application for a car rental agency. A browser page (HTML, CSS, JavaScript) calls a REST API written with Spring Boot. The data is stored in MySQL through Hibernate (Spring Data JPA).

### Features
| Role | What they can do |
|---|---|
| **Customer** | Create an account, search vehicles (category, fuel, gearbox, price, free on a date range), book with optional equipment, see their reservations and invoices, cancel a booking |
| **Agent** (counter) | Manage the fleet, the maintenance log and the optional equipment (add/edit/delete), turn a reservation into a rental at pick-up (mileage + fuel), record the return, see rentals in progress (late ones in red), see the rentals they handled, see the ML late-return prediction before pick-up |
| **Administrator** | Everything the agent does, plus: CRUD on users and categories (equipment is shared with the agent); set VAT and late-fee rate; revenue per month and per category; retrain the ML model and read its metrics |

### Business rules (all in the service layer)
- **Conflict detection**: a booking is refused if the vehicle is under maintenance or already booked/rented on any day of the period. The vehicle row is locked so two simultaneous bookings cannot both succeed.
- **Vehicle status** follows the rental cycle automatically (AVAILABLE, RENTED); only MAINTENANCE is set by hand.
- **Invoice**: rental days x daily rate + equipment x days + late days x daily rate x late-fee rate, then VAT.
- **Security**: BCrypt-hashed passwords, session login, role checks on every endpoint, validation of every form on the server, parameterised queries only.

### Machine-learning component
- **Task**: classification, "will this rental end with a late return?".
- **Used by**: the agent, at pick-up (button "Late-return risk"). Shown as a labelled *prediction* with LOW/MEDIUM/HIGH, a probability and the three main factors.
- **Data**: the database is empty on a new install, so `DataSeeder` generates 2 years of rentals (well over the 1,000 required; the exact count is printed in the start-up log) with deliberate patterns: summer and December, Friday pick-ups and weekend returns, minivans/SUVs more often late, longer rentals more often late, last-minute bookings more often late, and hidden reliable/average/risky customer profiles. The model must rediscover them.
- **Features**: rental length, daily rate, high season, weekend return, number of equipment items, booking lead time, customer's past rentals, customer's past late rate, vehicle category.
- **Model**: logistic regression (written by us in `service/ml`), standardised features, gradient descent, explains each prediction.
- **Evaluation**: 80% train / 20% test (never seen), accuracy, precision, recall, F1, AUC, compared with a baseline that always predicts "on time". The real numbers are shown in the admin screen "Late-return model" (copy them into `docs/REPORT.md`). A trivial baseline that always predicts "on time" has F1 = 0 and AUC = 0.5, so the model must beat that.
- **Persistence**: the model is saved to `data/late-risk-model.bin`, reloaded at start-up, retrained only when the admin clicks "Retrain model".

---

## 2. Architecture

Each layer calls only the interface of the layer below.

```
Browser (static HTML/JS)
   |  HTTP + JSON
ws       controllers (ws/facade), DTOs (ws/dto), converters (ws/converter)
   |
service  interfaces (service/facade), business code (service/impl), ML (service/ml)
   |
dao      Spring Data JPA repositories
   |
entity   JPA entities  -->  MySQL
```

| Folder (`src/main/java/ma/uir/awd`) | Content |
|---|---|
| `entity` | AppUser, Category, Vehicle, MaintenanceLog, Equipment, Reservation, Rental, Invoice, Setting + enums |
| `dao` | UserDao, VehicleDao, ReservationDao, RentalDao, InvoiceDao ... |
| `service/facade` | IUserService, IVehicleService, IReservationService, IRentalService, IInvoiceService, ILateRiskService ... |
| `service/impl` | the implementations, `InvoiceCalculator`, `LateRiskFeatures` |
| `service/ml` | LogisticRegression, Evaluation, ModelMetrics ... (plain Java, no Spring) |
| `ws/facade` | REST controllers, `GlobalExceptionHandler` |
| `config` | SecurityConfig, ML start-up runner |
| `seed` | DataSeeder (training data generator) |
| `src/main/resources/static` | index.html, style.css, app.js |

Associations: **one-to-many** Vehicle -> Reservation (also Category -> Vehicle, Vehicle -> MaintenanceLog); **many-to-many** Reservation <-> Equipment (join table `reservation_equipment`).

Where to find the diagrams and the report:
- `docs/class-diagram.md`: entity class diagram (displays on GitHub; or paste into https://mermaid.live). The handout says Step 1 is **paper only**, so redraw it by hand.
- `docs/REPORT.md`: technical report draft (architecture, schema, full ML section). Fill in the `<...>` placeholders.
- `README.md`: how to run, API table, demo logins.

---

## 3. Who owns what (4 members)

Split the **work**, not the **knowledge**: at the defence every member must be able to explain the whole project.

| Member | Name | Owns | Files | Must be able to explain |
|---|---|---|---|---|
| **1. Foundation and security** | _________ | Users, roles, login, categories, settings | `config/SecurityConfig`, `UserServiceImpl`, `CategoryServiceImpl`, `SettingServiceImpl`, `AuthController`, `UserController`, `GlobalExceptionHandler`, DTOs with validation | How BCrypt and the session login work; how `@PreAuthorize` protects endpoints; how validation errors reach the form; why passwords are never stored in clear |
| **2. Fleet** | _________ | Vehicles, maintenance, equipment, search | `Vehicle`, `MaintenanceLog`, `Equipment`, `VehicleServiceImpl`, `EquipmentServiceImpl`, `VehicleController`, fleet screen in `app.js` | The dynamic search with the JPA Criteria API (including the "free on all these days" subquery); why status is not editable by hand except maintenance; one-to-many mapping |
| **3. Rentals and billing** | _________ | Reservation, conflict detection, pick-up, return, invoice, history, revenue | `Reservation`, `Rental`, `Invoice`, `ReservationServiceImpl`, `RentalServiceImpl`, `InvoiceCalculator`, `InvoiceServiceImpl`, controllers | The overlap rule (`start <= otherEnd and end >= otherStart`); why the vehicle row is locked; the invoice formula with a worked example; the many-to-many Reservation-Equipment |
| **4. Machine learning and data** | _________ | Seeder, ML service, metrics, report ML section | `DataSeeder`, `LateRiskServiceImpl`, `LateRiskFeatures`, `LogisticRegression`, `Evaluation`, `MlController`, ML screen | Which patterns were put in the data and why; features and why there is no leakage; train/test split; accuracy vs F1 vs AUC; the baseline; how the model is saved and retrained |

### Everyone must understand
1. The four layers and why a controller never touches the database directly.
2. The path of one request. Example (booking): browser -> `ReservationController` -> `IReservationService` -> `ReservationDao` -> MySQL.
3. What an entity, a DTO and a converter are, and why DTOs exist.
4. The three roles and what each can do.
5. The ML idea in a few sentences (task, features, split, baseline, result).
6. How to run the project and log in with the demo accounts.

### Likely defence questions
- Why is the conflict check in the service layer?
- How are two simultaneous bookings of the same car prevented?
- How is the invoice computed? Give an example with a late return.
- Why is accuracy alone a bad metric for the late-return model?
- Why synthetic training data, and how do you check the model found the patterns?
- How do you protect against SQL injection?
- What is the Spring Boot bonus here? (The whole project is already Spring Boot with Spring Data JPA, service facade/impl and REST with DTOs and converters.)

---

## 4. How we worked

1. **Design first**: read the handout, chose Option 2 (Spring Boot), chose the ML task (late-return classification), agreed on the entities and the layered structure.
2. **Initial project**: the first version of the whole project (entities, DAOs, services, REST controllers, security, seeder, ML, front-end, docs) was generated with the help of an AI assistant (Claude), then pushed to the repository by Hibatallah.
3. **Review and ownership**: each member takes one module (section 3), reads it line by line, runs it, and can explain it. Anything not understood is asked about before the defence.
4. **Git workflow**:
   - `main` is the shared branch; always `git pull` before starting.
   - One branch per task (`feature/fleet`, `feature/ml`, ...), then a Pull Request that another member reviews.
   - Small commits with clear messages. Never commit passwords.
5. **Testing together**: full scenario (register, book, conflict refused, pick-up, late return, invoice, revenue, retrain model), see section 6 of `docs/REPORT.md`.

> Note for the team: check what your teacher allows regarding AI assistance and be ready to explain every part of the code in your own words. Reading and modifying your module is the best preparation.

---

## 5. How to get and run the project

### Get it
```bash
git clone https://github.com/Mohamedelf/rental_agency.git
cd rental_agency
git checkout main
```
Mohamed (the owner) must add each member under **Settings -> Collaborators**, and each member must accept the invitation sent by email.

### Open in IntelliJ
1. **File -> Open**, select the `rental_agency` folder (the one containing `pom.xml`), **Trust Project**.
2. Wait for Maven to download the dependencies.
3. **File -> Project Structure -> Project**: SDK **17**.

### Run (option A: MySQL, the graded setup)
1. Start MySQL (the database `car_rental` is created automatically).
2. **Run -> Edit Configurations** for `CarRentalApplication`, add environment variables `DB_USER=root` and `DB_PASSWORD=your_password`.
3. Click the green arrow on `CarRentalApplication`. The first start seeds the history and trains the model (a few seconds).
4. Open http://localhost:8080

### Run (option B: no MySQL, quick test)
Same run configuration, field **Active profiles**: `h2`. Data is in memory and is lost when the app stops.

### Demo logins
| Role | Username | Password |
|---|---|---|
| Administrator | admin | admin123 |
| Agent | agent1 | agent123 |
| Customer | customer1 | customer123 |

### Daily Git commands
```bash
git pull                                   # get the latest work
git checkout -b feature/my-task            # new branch for your task
git add .
git commit -m "Describe what you did"
git push -u origin feature/my-task         # then open a Pull Request on GitHub
```

---

## 6. Known limits (be ready to explain them)

- **Days counting**: a reservation 10 -> 12 blocks the vehicle on the 10th, 11th **and 12th** (the car is still with the customer on the return day, so nobody else can book it that day), but the invoice counts **2 rental days** (12 - 10). Availability is by calendar day, billing by 24-hour periods.
- **Early return**: the customer pays the planned days even if he returns earlier (flat booking); only late days add fees.
- **Cancellation** is possible only for CONFIRMED reservations (before pick-up).
- **Maintenance** blocks the vehicle for all future dates until an agent clicks "Back in service" (no planned end date is stored).
- **Security choices**: CSRF protection is disabled because the API is used only by our own pages with a session cookie (explicit in `SecurityConfig`); in production we would enable it. The session id is regenerated at login (protection against session fixation). Registration is open but always creates a CUSTOMER.
- **MySQL**: the default password is empty, set `DB_PASSWORD`. `open-in-view` is enabled on purpose because the converters read LAZY relations after the service transaction.
- **ML model file**: `data/late-risk-model.bin` is ignored by Git. If you change or reset the database, delete this file (or click "Retrain model") so the model matches the data.
- **Equipment CRUD** is allowed to the agent and the administrator (code and guide are aligned).

## 7. To-do before 9 December

- [ ] Run the project on every member's machine and fix any error (the code was written without a full build in the generating environment, so a first compile or runtime error is possible).
- [ ] Redraw the class diagram by hand (paper), marking one one-to-many and one many-to-many.
- [x] Reference SQL schema delivered in `docs/schema.sql`; optionally replace it with the real export: `mysqldump -u root -p --no-data car_rental > docs/schema.sql`.
- [ ] Run `mvn test` (unit tests: overlap refused, maintenance refused, invoice with late days).
- [ ] Read the ML numbers on the admin screen and copy them into this guide and into `docs/REPORT.md`.
- [ ] Fill in the `<...>` parts of `docs/REPORT.md` (group names, real ML numbers, screenshots, conclusion).
- [ ] Rehearse the demo scenario (REPORT section 6) and the defence questions above.
- [ ] Mohamed: set `main` as the default branch and delete the extra branch `add-spring-boot-project`.
