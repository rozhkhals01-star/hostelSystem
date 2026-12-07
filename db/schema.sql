-- Hostel Management System — Initial MySQL Schema
-- Matches the domain model (staff, guest, room, bed, booking, charge, payment)

CREATE DATABASE IF NOT EXISTS hostel_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE hostel_db;

-- 1. Staff (Receptionist / Manager)
CREATE TABLE IF NOT EXISTS staff (
    staff_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    username VARCHAR(60) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('RECEPTIONIST', 'MANAGER') NOT NULL,
    shift VARCHAR(40) NULL,
    access_level INT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Guest (walk-in / phone / group guests; no login account required)
CREATE TABLE IF NOT EXISTS guest (
    guest_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    passport_id VARCHAR(60) NOT NULL UNIQUE,
    phone VARCHAR(30) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 3. Room
CREATE TABLE IF NOT EXISTS room (
    room_id INT AUTO_INCREMENT PRIMARY KEY,
    room_number VARCHAR(30) NOT NULL UNIQUE,
    floor INT NOT NULL,
    capacity INT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_room_capacity CHECK (capacity > 0)
);

-- 4. Bed (belongs to one room)
CREATE TABLE IF NOT EXISTS bed (
    bed_id INT AUTO_INCREMENT PRIMARY KEY,
    room_id INT NOT NULL,
    bed_number VARCHAR(30) NOT NULL,
    status ENUM('AVAILABLE', 'OCCUPIED') NOT NULL DEFAULT 'AVAILABLE',
    CONSTRAINT fk_bed_room FOREIGN KEY (room_id) REFERENCES room(room_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT uq_room_bed_number UNIQUE (room_id, bed_number)
);

-- 5. Booking
CREATE TABLE IF NOT EXISTS booking (
    booking_id VARCHAR(64) PRIMARY KEY,
    guest_id INT NOT NULL,
    staff_id INT NOT NULL,
    bed_id INT NULL,
    status ENUM('PENDING', 'CHECKED_IN', 'PAYMENT_DUE', 'COMPLETED', 'CANCELLED')
        NOT NULL DEFAULT 'PENDING',
    check_in_date DATE NOT NULL,
    check_out_date DATE NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_booking_guest FOREIGN KEY (guest_id) REFERENCES guest(guest_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_booking_staff FOREIGN KEY (staff_id) REFERENCES staff(staff_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_booking_bed FOREIGN KEY (bed_id) REFERENCES bed(bed_id)
        ON DELETE SET NULL ON UPDATE CASCADE
);

-- 6. Charge (composed in a booking; monetary values use DECIMAL)
CREATE TABLE IF NOT EXISTS charge (
    charge_id INT AUTO_INCREMENT PRIMARY KEY,
    booking_id VARCHAR(64) NOT NULL,
    description VARCHAR(255) NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    added_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_charge_booking FOREIGN KEY (booking_id) REFERENCES booking(booking_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_charge_amount CHECK (amount > 0)
);

-- 7. Payment (composed in a booking; monetary values use DECIMAL)
CREATE TABLE IF NOT EXISTS payment (
    payment_id INT AUTO_INCREMENT PRIMARY KEY,
    booking_id VARCHAR(64) NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    method VARCHAR(40) NOT NULL,
    paid_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_payment_booking FOREIGN KEY (booking_id) REFERENCES booking(booking_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_payment_amount CHECK (amount > 0)
);

-- Indexes to support daily check-in queries, occupancy checks, and retention cleanup
CREATE INDEX idx_booking_checkin_status ON booking(check_in_date, status);
CREATE INDEX idx_booking_checkout_status ON booking(check_out_date, status);
CREATE INDEX idx_bed_status ON bed(status);
CREATE INDEX idx_charge_booking ON charge(booking_id);
CREATE INDEX idx_payment_booking ON payment(booking_id);