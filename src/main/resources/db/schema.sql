-- Hostel Management System - MySQL schema (NFR-03). Tables match the domain model (Figure 8).
-- The app runs this file at start-up. "IF NOT EXISTS" makes it safe to run many times.

CREATE TABLE IF NOT EXISTS staff (
    staff_id      INT AUTO_INCREMENT PRIMARY KEY,
    full_name     VARCHAR(100) NOT NULL,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(200) NOT NULL,      -- salted hash only, never the password (NFR-07)
    staff_role    VARCHAR(20)  NOT NULL,      -- RECEPTIONIST or MANAGER
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    shift_name    VARCHAR(20)  NULL,          -- Receptionist.shift
    access_level  INT          NULL,          -- Manager.accessLevel
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS guest (
    guest_id    INT AUTO_INCREMENT PRIMARY KEY,
    full_name   VARCHAR(100) NOT NULL,
    passport_id VARCHAR(50)  NOT NULL UNIQUE,
    phone       VARCHAR(30)  NULL
);

CREATE TABLE IF NOT EXISTS room (
    room_id     INT AUTO_INCREMENT PRIMARY KEY,
    room_number VARCHAR(20) NOT NULL UNIQUE,
    floor_no    INT         NOT NULL,
    capacity    INT         NOT NULL,
    active      BOOLEAN     NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS bed (
    bed_id     INT AUTO_INCREMENT PRIMARY KEY,
    room_id    INT         NOT NULL,
    bed_number VARCHAR(30) NOT NULL,
    status     VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',   -- AVAILABLE or OCCUPIED
    active     BOOLEAN     NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_bed_room FOREIGN KEY (room_id) REFERENCES room (room_id),
    CONSTRAINT uq_bed_number UNIQUE (room_id, bed_number)
);

-- booking_id is random and not sequential so guests cannot guess other bookings (risk R-08)
CREATE TABLE IF NOT EXISTS booking (
    booking_id     VARCHAR(10) PRIMARY KEY,
    guest_id       INT         NOT NULL,
    bed_id         INT         NULL,
    created_by     INT         NULL,
    arrival_date   DATE        NOT NULL,
    arrival_time   TIME        NULL,
    status         VARCHAR(20) NOT NULL,       -- PENDING, CHECKED_IN, PAYMENT_DUE, COMPLETED, CANCELLED
    check_in_date  DATETIME    NULL,
    check_out_date DATETIME    NULL,
    cancelled_at   DATETIME    NULL,
    no_show        BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_booking_guest FOREIGN KEY (guest_id) REFERENCES guest (guest_id),
    CONSTRAINT fk_booking_bed FOREIGN KEY (bed_id) REFERENCES bed (bed_id),
    CONSTRAINT fk_booking_staff FOREIGN KEY (created_by) REFERENCES staff (staff_id),
    INDEX idx_booking_arrival_status (arrival_date, status)   -- fast daily check-in list (NFR-01, R-05)
);

-- Charge and Payment are composed in Booking: deleted together with it (NFR-05)
CREATE TABLE IF NOT EXISTS charge (
    charge_id   INT AUTO_INCREMENT PRIMARY KEY,
    booking_id  VARCHAR(10)   NOT NULL,
    description VARCHAR(200)  NOT NULL,
    amount      DECIMAL(10,2) NOT NULL,
    added_at    DATETIME      NOT NULL,
    added_by    INT           NULL,
    CONSTRAINT fk_charge_booking FOREIGN KEY (booking_id) REFERENCES booking (booking_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS payment (
    payment_id INT AUTO_INCREMENT PRIMARY KEY,
    booking_id VARCHAR(10)   NOT NULL,
    amount     DECIMAL(10,2) NOT NULL,
    paid_at    DATETIME      NOT NULL,
    pay_method VARCHAR(20)   NOT NULL,
    CONSTRAINT fk_payment_booking FOREIGN KEY (booking_id) REFERENCES booking (booking_id) ON DELETE CASCADE
);
