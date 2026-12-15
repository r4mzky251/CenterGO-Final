-- Center GO — MySQL schema for accounts, sessions, audit, inventory and the bulletin.
-- The Java backend applies this file on every start (it skips CREATE DATABASE
-- and USE because it connects as the application user). To run it by hand:
--   mysql --defaults-extra-file=database/root.ini < database/schema.sql
--
-- Conventions:
--   * Codes are the app's own codes (BRG-01, ACC-0001, MED-0001).
--   * Stock is one row per medicine per barangay, never a single total.
--   * Password values are the existing PBKDF2-SHA256 salt and hash, not text.
--   * Deletions are soft: deleted_at is set and the row (with its stock) stays,
--     so the console's Archive tab can restore it. NULL means still in use.

SET NAMES utf8mb4;
SET time_zone = '+00:00';
CREATE DATABASE IF NOT EXISTS center_go
  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE center_go;

CREATE TABLE IF NOT EXISTS barangays (
  code CHAR(6) NOT NULL,
  name VARCHAR(60) NOT NULL,
  slug VARCHAR(40) NOT NULL,
  is_main_station TINYINT(1) NOT NULL DEFAULT 0,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (code),
  UNIQUE KEY uq_barangays_name (name),
  UNIQUE KEY uq_barangays_slug (slug),
  CONSTRAINT ck_barangays_main_station CHECK (is_main_station IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS accounts (
  id VARCHAR(12) NOT NULL,
  name VARCHAR(60) NOT NULL,
  username VARCHAR(24) NOT NULL,
  role ENUM('admin', 'staff') NOT NULL DEFAULT 'staff',
  active TINYINT(1) NOT NULL DEFAULT 1,
  created_on DATE NOT NULL,
  barangay_code CHAR(6) NULL,
  password_salt VARBINARY(16) NOT NULL,
  password_hash VARBINARY(32) NOT NULL,
  password_iterations INT UNSIGNED NOT NULL DEFAULT 120000,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted_at TIMESTAMP(3) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_accounts_username (username),
  KEY ix_accounts_barangay (barangay_code),
  KEY ix_accounts_active (active),
  KEY ix_accounts_deleted (deleted_at),
  CONSTRAINT fk_accounts_barangay
    FOREIGN KEY (barangay_code) REFERENCES barangays (code)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT ck_accounts_active CHECK (active IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS account_audit (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  account_id VARCHAR(12) NOT NULL,
  account_name VARCHAR(60) NOT NULL,
  account_username VARCHAR(24) NOT NULL,
  action VARCHAR(20) NOT NULL,
  detail VARCHAR(400) NOT NULL DEFAULT '',
  actor_id VARCHAR(12) NOT NULL,
  actor_name VARCHAR(60) NOT NULL,
  actor_username VARCHAR(24) NOT NULL,
  recorded_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY ix_account_audit_time (recorded_at),
  KEY ix_account_audit_account (account_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS sessions (
  token_hash VARCHAR(64) NOT NULL,
  account_id VARCHAR(12) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  expires_at TIMESTAMP NOT NULL,
  PRIMARY KEY (token_hash),
  KEY ix_sessions_account (account_id),
  KEY ix_sessions_expires (expires_at),
  CONSTRAINT fk_sessions_account
    FOREIGN KEY (account_id) REFERENCES accounts (id)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS medicines (
  code VARCHAR(12) NOT NULL,
  name VARCHAR(120) NOT NULL,
  category VARCHAR(40) NOT NULL,
  form VARCHAR(40) NOT NULL,
  unit VARCHAR(20) NOT NULL,
  reorder_level INT UNSIGNED NOT NULL DEFAULT 0,
  expiry DATE NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
    ON UPDATE CURRENT_TIMESTAMP(3),
  deleted_at TIMESTAMP(3) NULL,
  PRIMARY KEY (code),
  KEY ix_medicines_category (category),
  KEY ix_medicines_expiry (expiry),
  KEY ix_medicines_deleted (deleted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS station_stock (
  medicine_code VARCHAR(12) NOT NULL,
  barangay_code CHAR(6) NOT NULL,
  units INT UNSIGNED NOT NULL DEFAULT 0,
  updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
    ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (medicine_code, barangay_code),
  KEY ix_station_stock_barangay (barangay_code),
  CONSTRAINT fk_station_stock_medicine
    FOREIGN KEY (medicine_code) REFERENCES medicines (code)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_station_stock_barangay
    FOREIGN KEY (barangay_code) REFERENCES barangays (code)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS announcements (
  id VARCHAR(12) NOT NULL,
  category VARCHAR(20) NOT NULL DEFAULT 'Health',
  barangay_code CHAR(6) NULL,
  title VARCHAR(180) NOT NULL,
  published_on DATE NOT NULL,
  image VARCHAR(200) NOT NULL DEFAULT '',
  excerpt VARCHAR(400) NOT NULL DEFAULT '',
  body TEXT NOT NULL,
  metric_value VARCHAR(32) NOT NULL DEFAULT '',
  metric_label VARCHAR(60) NOT NULL DEFAULT '',
  pinned TINYINT(1) NOT NULL DEFAULT 0,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
    ON UPDATE CURRENT_TIMESTAMP(3),
  deleted_at TIMESTAMP(3) NULL,
  PRIMARY KEY (id),
  KEY ix_announcements_pinned_date (pinned, published_on),
  KEY ix_announcements_barangay (barangay_code),
  KEY ix_announcements_deleted (deleted_at),
  CONSTRAINT ck_announcements_pinned CHECK (pinned IN (0, 1)),
  CONSTRAINT fk_announcements_barangay
    FOREIGN KEY (barangay_code) REFERENCES barangays (code)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS stock_movements (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  medicine_code VARCHAR(12) NOT NULL,
  medicine_name VARCHAR(120) NOT NULL,
  barangay_code CHAR(6) NOT NULL,
  barangay_name VARCHAR(60) NOT NULL,
  delta INT NOT NULL,
  units_after INT UNSIGNED NOT NULL,
  recorded_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY ix_stock_movements_station_time (barangay_code, recorded_at),
  KEY ix_stock_movements_medicine_time (medicine_code, recorded_at),
  CONSTRAINT ck_stock_movements_delta CHECK (delta <> 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
