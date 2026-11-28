-- Reference SQL schema (MySQL 8), written from the JPA entities in ma.uir.awd.entity.
-- Hibernate creates the same tables automatically (spring.jpa.hibernate.ddl-auto=update).
-- To export the schema exactly as generated on your machine, after the first run:
--   mysqldump -u root -p --no-data car_rental > docs/schema.sql

CREATE DATABASE IF NOT EXISTS car_rental CHARACTER SET utf8mb4;
USE car_rental;

CREATE TABLE users (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  username      VARCHAR(50)  NOT NULL UNIQUE,
  email         VARCHAR(120) NOT NULL UNIQUE,
  full_name     VARCHAR(120) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,            -- BCrypt hash
  role          VARCHAR(20)  NOT NULL,            -- ADMIN | AGENT | CUSTOMER
  enabled       BIT(1)       NOT NULL
);

CREATE TABLE categories (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  name        VARCHAR(60) NOT NULL UNIQUE,
  description VARCHAR(255)
);

CREATE TABLE equipments (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  name        VARCHAR(60)    NOT NULL UNIQUE,
  daily_price DECIMAL(10,2)  NOT NULL
);

CREATE TABLE vehicles (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  brand         VARCHAR(60)   NOT NULL,
  model         VARCHAR(60)   NOT NULL,
  licence_plate VARCHAR(30)   NOT NULL UNIQUE,
  fuel_type     VARCHAR(20)   NOT NULL,           -- PETROL | DIESEL | HYBRID | ELECTRIC
  gearbox       VARCHAR(20)   NOT NULL,           -- MANUAL | AUTOMATIC
  seats         INT           NOT NULL,
  daily_rate    DECIMAL(10,2) NOT NULL,
  mileage       INT           NOT NULL,
  photo_url     VARCHAR(500),
  status        VARCHAR(20)   NOT NULL,           -- AVAILABLE | RENTED | MAINTENANCE
  category_id   BIGINT        NOT NULL,
  CONSTRAINT fk_vehicle_category FOREIGN KEY (category_id) REFERENCES categories(id)
);

CREATE TABLE maintenance_logs (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  vehicle_id   BIGINT        NOT NULL,
  performed_on DATE          NOT NULL,
  type         VARCHAR(80)   NOT NULL,
  cost         DECIMAL(10,2) NOT NULL,
  mileage      INT           NOT NULL,
  CONSTRAINT fk_maint_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id)
);

CREATE TABLE reservations (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  customer_id BIGINT      NOT NULL,
  vehicle_id  BIGINT      NOT NULL,
  start_date  DATE        NOT NULL,
  end_date    DATE        NOT NULL,
  status      VARCHAR(20) NOT NULL,               -- CONFIRMED | PICKED_UP | COMPLETED | CANCELLED
  created_at  DATETIME(6) NOT NULL,
  CONSTRAINT fk_res_customer FOREIGN KEY (customer_id) REFERENCES users(id),
  CONSTRAINT fk_res_vehicle  FOREIGN KEY (vehicle_id)  REFERENCES vehicles(id)
);

-- many-to-many: Reservation <-> Equipment
CREATE TABLE reservation_equipment (
  reservation_id BIGINT NOT NULL,
  equipment_id   BIGINT NOT NULL,
  PRIMARY KEY (reservation_id, equipment_id),
  CONSTRAINT fk_re_res FOREIGN KEY (reservation_id) REFERENCES reservations(id),
  CONSTRAINT fk_re_eq  FOREIGN KEY (equipment_id)   REFERENCES equipments(id)
);

CREATE TABLE rentals (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  reservation_id BIGINT NOT NULL UNIQUE,
  agent_id       BIGINT NOT NULL,
  pickup_date    DATE   NOT NULL,
  pickup_mileage INT    NOT NULL,
  pickup_fuel    INT    NOT NULL,
  return_date    DATE,
  return_mileage INT,
  return_fuel    INT,
  CONSTRAINT fk_rental_res   FOREIGN KEY (reservation_id) REFERENCES reservations(id),
  CONSTRAINT fk_rental_agent FOREIGN KEY (agent_id)       REFERENCES users(id)
);

CREATE TABLE invoices (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  rental_id        BIGINT        NOT NULL UNIQUE,
  rental_days      INT           NOT NULL,
  daily_rate       DECIMAL(10,2) NOT NULL,
  rental_amount    DECIMAL(10,2) NOT NULL,
  equipment_amount DECIMAL(10,2) NOT NULL,
  late_days        INT           NOT NULL,
  late_fees        DECIMAL(10,2) NOT NULL,
  vat_rate         DECIMAL(6,4)  NOT NULL,
  vat_amount       DECIMAL(10,2) NOT NULL,
  total            DECIMAL(10,2) NOT NULL,
  issued_at        DATETIME(6)   NOT NULL,
  CONSTRAINT fk_inv_rental FOREIGN KEY (rental_id) REFERENCES rentals(id)
);

CREATE TABLE app_settings (
  id            BIGINT PRIMARY KEY,
  vat_rate      DECIMAL(6,4) NOT NULL,
  late_fee_rate DECIMAL(6,2) NOT NULL
);
