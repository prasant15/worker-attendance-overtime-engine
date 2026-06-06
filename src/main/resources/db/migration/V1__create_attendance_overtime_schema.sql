CREATE TABLE workers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    designation VARCHAR(30) NOT NULL,
    daily_wage_rate DECIMAL(10, 2) NOT NULL,
    active BIT(1) NOT NULL DEFAULT b'1',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_worker_phone UNIQUE (phone),
    CONSTRAINT chk_worker_designation CHECK (designation IN ('MASON', 'ELECTRICIAN', 'PLUMBER', 'SUPERVISOR', 'HELPER')),
    CONSTRAINT chk_worker_daily_wage CHECK (daily_wage_rate >= 0)
);

CREATE INDEX idx_worker_active ON workers(active);
CREATE INDEX idx_worker_designation ON workers(designation);

CREATE TABLE sites (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    site_name VARCHAR(150) NOT NULL,
    location VARCHAR(255) NOT NULL,
    active BIT(1) NOT NULL DEFAULT b'1',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_site_name_location UNIQUE(site_name, location)
);

CREATE INDEX idx_site_active ON sites(active);
CREATE INDEX idx_site_name ON sites(site_name);

CREATE TABLE attendance_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    worker_id BIGINT NOT NULL,
    site_id BIGINT NOT NULL,
    clock_in_timestamp DATETIME(6) NOT NULL,
    clock_out_timestamp DATETIME(6) NULL,
    total_hours_worked DECIMAL(6, 2),
    overtime_hours DECIMAL(6, 2),
    flagged BIT(1) NOT NULL DEFAULT b'0',
    open_worker_id BIGINT GENERATED ALWAYS AS (CASE WHEN clock_out_timestamp IS NULL THEN worker_id ELSE NULL END) STORED,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_attendance_worker FOREIGN KEY (worker_id) REFERENCES workers(id),
    CONSTRAINT fk_attendance_site FOREIGN KEY (site_id) REFERENCES sites(id),
    CONSTRAINT chk_clock_order CHECK (clock_out_timestamp IS NULL OR clock_out_timestamp >= clock_in_timestamp),
    CONSTRAINT chk_total_hours_non_negative CHECK (total_hours_worked IS NULL OR total_hours_worked >= 0),
    CONSTRAINT chk_overtime_non_negative CHECK (overtime_hours IS NULL OR overtime_hours >= 0)
);

CREATE INDEX idx_attendance_worker_clock_in ON attendance_logs(worker_id, clock_in_timestamp);
CREATE INDEX idx_attendance_site_clock_in ON attendance_logs(site_id, clock_in_timestamp);
CREATE INDEX idx_attendance_clock_out ON attendance_logs(clock_out_timestamp);
CREATE INDEX idx_attendance_flagged ON attendance_logs(flagged);

-- MySQL does not support PostgreSQL-style partial indexes.
-- This generated-column unique index enforces: one open attendance row per worker.
-- Multiple NULL values are allowed after clock-out, so old records do not conflict.
CREATE UNIQUE INDEX uq_attendance_open_worker ON attendance_logs(open_worker_id);

CREATE TABLE overtime_entries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    worker_id BIGINT NOT NULL,
    attendance_id BIGINT NOT NULL,
    overtime_date DATE NOT NULL,
    overtime_hours DECIMAL(6, 2) NOT NULL,
    overtime_rate_applied DECIMAL(10, 2) NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    settlement_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_overtime_attendance UNIQUE (attendance_id),
    CONSTRAINT fk_overtime_worker FOREIGN KEY (worker_id) REFERENCES workers(id),
    CONSTRAINT fk_overtime_attendance FOREIGN KEY (attendance_id) REFERENCES attendance_logs(id),
    CONSTRAINT chk_settlement_status CHECK (settlement_status IN ('PENDING', 'SETTLED')),
    CONSTRAINT chk_overtime_entry_hours CHECK (overtime_hours >= 0),
    CONSTRAINT chk_overtime_rate CHECK (overtime_rate_applied >= 0),
    CONSTRAINT chk_overtime_amount CHECK (amount >= 0)
);

CREATE INDEX idx_overtime_worker_date ON overtime_entries(worker_id, overtime_date);
CREATE INDEX idx_overtime_worker_status ON overtime_entries(worker_id, settlement_status);
CREATE INDEX idx_overtime_status_date ON overtime_entries(settlement_status, overtime_date);
