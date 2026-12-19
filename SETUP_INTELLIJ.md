# Setup guide: run the project in IntelliJ (with XAMPP / MySQL)

## 0. What you need installed
| Tool | Needed for | Check |
|---|---|---|
| **IntelliJ IDEA** (Community is enough) | opening and running the project | |
| **JDK 17** | the project uses Java 17 | IntelliJ can download it for you (step 3) |
| **XAMPP** (only the **MySQL** module) | the database | |
| **Git** | already installed | |

You do **not** need to install Maven separately: IntelliJ has it built in.
You do **not** need XAMPP's Apache, Tomcat, or phpMyAdmin to run the project (phpMyAdmin is only handy to look at the data).

---

## 1. Open the project in IntelliJ
1. Start IntelliJ. On the welcome screen click **Open** (or **File -> Open**).
2. Select the folder **`rental_agency`**, the one that directly contains `pom.xml`. (Not a parent folder and not a subfolder.)
3. Click **OK**, then **Trust Project**.
4. Bottom right, IntelliJ says it found a Maven project: click **Load Maven Project** if asked. Wait until the progress bar at the bottom finishes (a few minutes the first time, it downloads libraries).

You know it worked when the left panel shows `src > main > java > ma.uir.awd ...` and there are **no red** package names.

## 2. Check the Maven import
Open the **Maven** tab on the right side. If it is empty or shows errors, click the **Reload All Maven Projects** button (two circular arrows).

## 3. Set Java 17
1. **File -> Project Structure -> Project**.
2. **SDK**: choose **17**. If it is not in the list: click the dropdown -> **Download JDK** -> Version **17**, Vendor *Eclipse Temurin* (or any) -> **Download**.
3. **Language level**: 17. Click **OK**.

## 4. Start MySQL with XAMPP
1. Open the **XAMPP Control Panel**.
2. Click **Start** next to **MySQL** only. It must turn green and show port **3306**.
3. Nothing else is needed. The database `car_rental` is created automatically by the application.

XAMPP's MySQL has user `root` and an **empty password** by default. That already matches the project defaults, so you set nothing.
If you gave root a password, add it in step 5.

> If XAMPP's Tomcat (or any program) already uses port 8080, stop it, or add `server.port=8081` to `src/main/resources/application.properties`.

## 5. Run the application
1. In the left panel open `src/main/java/ma/uir/awd/CarRentalApplication.java`.
2. Click the green **play** arrow next to `public static void main` -> **Run 'CarRentalApplication'**.
3. Watch the **Run** console. The **first start takes longer**: it creates the tables, generates the 2 years of rentals and trains the ML model. Wait for:
   `Started CarRentalApplication in ... seconds` and `Seeding done: ...`.
4. Open **http://localhost:8080** in your browser.

**If MySQL has a password:** top right of IntelliJ click the run configuration dropdown -> **Edit Configurations** -> select `CarRentalApplication` -> **Modify options -> Environment variables** -> add `DB_PASSWORD=yourpassword` -> OK -> run again.

**No MySQL / quick test:** same screen, **Modify options -> Add VM options / Active profiles** -> in *Active profiles* write `h2` -> OK. The data lives in memory and disappears when you stop the app.

## 6. Log in (demo accounts)
| Role | Username | Password |
|---|---|---|
| Administrator | `admin` | `admin123` |
| Agent | `agent1` | `agent123` |
| Customer | `customer1` | `customer123` |

Things to try as **admin**: *Revenue*, *Late-return model* (read the real ML numbers here), *Settings*, *Users*.
As **agent1**: *Pick-ups* -> "Late-return risk" -> "Pick up"; *Rentals in progress* (the overdue one is red) -> "Record return".
As **customer1**: *Book a vehicle* -> choose dates -> *Book*; try the same dates again to see the conflict refused.

## 7. Run the tests
Right-click the folder `src/test` -> **Run 'All Tests'**.
Or in the **Maven** tab: **car-rental -> Lifecycle -> test** (double click).
Expected: 6 tests green. If a test fails, copy the red message and send it.

## 8. Look at the database (optional)
In XAMPP click **Admin** next to MySQL (opens phpMyAdmin) -> database `car_rental` -> see the tables `users`, `vehicles`, `reservations`, `invoices`...
To export the real schema: in phpMyAdmin choose the database -> **Export** -> *Custom* -> *Structure only* -> save as `docs/schema.sql`.

## 9. Start from zero (reset the data)
1. In phpMyAdmin, **drop** the database `car_rental`.
2. **Delete the file `data/late-risk-model.bin`** in the project (the saved ML model).
3. Run the application again: it recreates and re-seeds everything.

---

## Common errors and fixes
| Message in the console | Meaning | Fix |
|---|---|---|
| `Communications link failure` / `Connection refused` | MySQL is not running | Start MySQL in XAMPP (step 4) |
| `Access denied for user 'root'@'localhost'` | root has a password | Set `DB_PASSWORD` (step 5) |
| `Port 8080 was already in use` | another program uses 8080 | Stop it, or set `server.port=8081` |
| `release version 17 not supported` / `Unsupported class file` | wrong JDK | Set the SDK to 17 (step 3) |
| Red code / `Cannot resolve symbol` everywhere | Maven not imported | Maven tab -> Reload All Maven Projects |
| `Table ... doesn't exist` after changing code | old database | Reset the data (step 9) |
| Page loads but login fails with "Invalid username or password" | the seeder did not run (database not empty or seeding disabled) | Reset the data (step 9) and read the console for errors |
| Any other red error | | Copy the **first** `Caused by:` line of the stack trace and send it to the team |

## Working with Git inside IntelliJ (instead of Git Bash)
- **Git -> Pull** before starting work.
- **Git -> New Branch...** for each task.
- **Git -> Commit...** tick the files, write a message, **Commit**. Then **Git -> Push**.
- If IntelliJ asks you to log in to GitHub: **Settings -> Version Control -> GitHub -> +** and sign in with your GitHub account (browser login).
