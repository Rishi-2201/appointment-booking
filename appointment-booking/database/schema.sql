-- Run this in MySQL Workbench (open the file, then click the lightning-bolt "Execute" button).
-- WARNING: it drops and recreates booking_db, so any existing data in booking_db is erased.
DROP DATABASE IF EXISTS booking_db;
CREATE DATABASE booking_db CHARACTER SET utf8mb4;
USE booking_db;

CREATE TABLE users (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  name          VARCHAR(100) NOT NULL,
  email         VARCHAR(255) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NOT NULL,
  role          VARCHAR(20)  NOT NULL
);

CREATE TABLE services (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  name             VARCHAR(100)  NOT NULL,
  description      VARCHAR(500),
  duration_minutes INT           NOT NULL CHECK (duration_minutes > 0),
  price            DECIMAL(10,2) NOT NULL CHECK (price >= 0),
  active           BOOLEAN       NOT NULL DEFAULT TRUE
);

CREATE TABLE providers (
  id      BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL UNIQUE,
  title   VARCHAR(255),
  bio     VARCHAR(1000),
  FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE provider_services (
  provider_id BIGINT NOT NULL,
  service_id  BIGINT NOT NULL,
  PRIMARY KEY (provider_id, service_id),
  FOREIGN KEY (provider_id) REFERENCES providers(id),
  FOREIGN KEY (service_id)  REFERENCES services(id)
);

CREATE TABLE working_hours (
  provider_id BIGINT      NOT NULL,
  day_of_week VARCHAR(10) NOT NULL,
  start_time  TIME        NOT NULL,
  end_time    TIME        NOT NULL,
  PRIMARY KEY (provider_id, day_of_week, start_time),
  FOREIGN KEY (provider_id) REFERENCES providers(id)
);

CREATE TABLE provider_breaks (
  provider_id BIGINT      NOT NULL,
  day_of_week VARCHAR(10) NOT NULL,
  start_time  TIME        NOT NULL,
  end_time    TIME        NOT NULL,
  PRIMARY KEY (provider_id, day_of_week, start_time),
  FOREIGN KEY (provider_id) REFERENCES providers(id)
);

CREATE TABLE unavailable_dates (
  provider_id BIGINT NOT NULL,
  off_date    DATE   NOT NULL,
  PRIMARY KEY (provider_id, off_date),
  FOREIGN KEY (provider_id) REFERENCES providers(id)
);

-- All DATETIME values are stored in UTC
CREATE TABLE appointments (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  customer_id   BIGINT        NOT NULL,
  provider_id   BIGINT        NOT NULL,
  service_id    BIGINT        NOT NULL,
  start_at      DATETIME(6)   NOT NULL,
  end_at        DATETIME(6)   NOT NULL,
  status        VARCHAR(20)   NOT NULL,
  price         DECIMAL(10,2) NOT NULL,
  notes         VARCHAR(500),
  reminder_sent BOOLEAN       NOT NULL DEFAULT FALSE,
  created_at    DATETIME(6)   NOT NULL,
  CHECK (end_at > start_at),
  FOREIGN KEY (customer_id) REFERENCES users(id),
  FOREIGN KEY (provider_id) REFERENCES providers(id),
  FOREIGN KEY (service_id)  REFERENCES services(id),
  INDEX idx_provider_time (provider_id, start_at, end_at),
  INDEX idx_customer (customer_id, start_at)
);

CREATE TABLE waitlist (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  customer_id BIGINT      NOT NULL,
  provider_id BIGINT      NOT NULL,
  service_id  BIGINT      NOT NULL,
  start_at    DATETIME(6) NOT NULL,
  end_at      DATETIME(6) NOT NULL,
  notified    BOOLEAN     NOT NULL DEFAULT FALSE,
  UNIQUE (customer_id, provider_id, start_at),
  FOREIGN KEY (customer_id) REFERENCES users(id),
  FOREIGN KEY (provider_id) REFERENCES providers(id),
  FOREIGN KEY (service_id)  REFERENCES services(id)
);

-- ---------- Demo data. Every account's password is: Password@123 ----------
INSERT INTO users (id, name, email, password_hash, role) VALUES
 (1, 'Admin',          'admin@demo.com',     '$2a$10$4yfytlX4qANKaafwoZ/y7eLC6nePf3XqnogHxn6TI6jyou5hUEc6S', 'ADMIN'),
 (2, 'Dr. Asha Rao',   'asha@demo.com',      '$2a$10$4yfytlX4qANKaafwoZ/y7eLC6nePf3XqnogHxn6TI6jyou5hUEc6S', 'PROVIDER'),
 (3, 'Vikram Mehta',   'vikram@demo.com',    '$2a$10$4yfytlX4qANKaafwoZ/y7eLC6nePf3XqnogHxn6TI6jyou5hUEc6S', 'PROVIDER'),
 (4, 'Demo Customer',  'customer@demo.com',  '$2a$10$4yfytlX4qANKaafwoZ/y7eLC6nePf3XqnogHxn6TI6jyou5hUEc6S', 'CUSTOMER'),
 (5, 'Second Customer','customer2@demo.com', '$2a$10$4yfytlX4qANKaafwoZ/y7eLC6nePf3XqnogHxn6TI6jyou5hUEc6S', 'CUSTOMER');

INSERT INTO services (id, name, description, duration_minutes, price) VALUES
 (1, 'General Consultation', 'A 30 minute check-up', 30, 500.00),
 (2, 'Physiotherapy',        'One therapy session',  45, 900.00),
 (3, 'Haircut',              'Cut and styling',      30, 350.00);

INSERT INTO providers (id, user_id, title, bio) VALUES
 (1, 2, 'General Physician', '10 years of family practice'),
 (2, 3, 'Therapist and Stylist', 'Demo provider');

INSERT INTO provider_services VALUES (1,1), (2,2), (2,3);

-- Monday to Saturday, 09:00-17:00 with a lunch break
INSERT INTO working_hours (provider_id, day_of_week, start_time, end_time)
SELECT p.id, d.day, '09:00', '17:00'
FROM providers p CROSS JOIN (
  SELECT 'MONDAY' AS day UNION ALL SELECT 'TUESDAY' UNION ALL SELECT 'WEDNESDAY' UNION ALL
  SELECT 'THURSDAY' UNION ALL SELECT 'FRIDAY' UNION ALL SELECT 'SATURDAY') d;

INSERT INTO provider_breaks (provider_id, day_of_week, start_time, end_time)
SELECT provider_id, day_of_week, '13:00', '14:00' FROM working_hours;
