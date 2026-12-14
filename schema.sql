-- Apartment Maintenance Payment System - database schema
-- The application creates these tables by itself on first run (Database.createTables()).
-- This file is for reference, or if you prefer to create them manually.

CREATE DATABASE IF NOT EXISTS maintenance_db;
USE maintenance_db;

CREATE TABLE IF NOT EXISTS buildingregistered (
    UniqueKey     VARCHAR(20)  PRIMARY KEY,
    Pincode       CHAR(6)      NOT NULL,
    State         VARCHAR(50)  NOT NULL,
    District      VARCHAR(50)  NOT NULL,
    City          VARCHAR(50)  NOT NULL,
    Apartment     VARCHAR(100) NOT NULL,
    Username      VARCHAR(30)  NOT NULL UNIQUE,
    Password      VARCHAR(255) NOT NULL,          -- salted PBKDF2 hash, never plain text
    AccountNumber VARCHAR(18)  NULL UNIQUE,
    AccountName   VARCHAR(100) NULL
);

-- One row per ROOM. A room becomes a registered member when Username is filled in.
CREATE TABLE IF NOT EXISTS buildingmember (
    AptKey    VARCHAR(20) NOT NULL,
    Wing      VARCHAR(20) NOT NULL,               -- '-' means the building has no wings
    RoomNo    INT         NOT NULL,
    FirstName VARCHAR(50) NULL,
    LastName  VARCHAR(50) NULL,
    PhoneNo   VARCHAR(10) NULL,
    Username  VARCHAR(30) NULL UNIQUE,
    Password  VARCHAR(255) NULL,
    PRIMARY KEY (AptKey, Wing, RoomNo),
    FOREIGN KEY (AptKey) REFERENCES buildingregistered(UniqueKey) ON DELETE CASCADE
);

-- One row per room per month: a new month adds a row, it never overwrites the old one,
-- so the full payment history is kept.
CREATE TABLE IF NOT EXISTS payment (
    UK      VARCHAR(20)   NOT NULL,
    UID     VARCHAR(80)   NOT NULL,               -- key|wing|room
    Month   VARCHAR(20)   NOT NULL,
    Year    INT           NOT NULL,
    Amount  DECIMAL(10,2) NOT NULL,
    Date    DATE          NULL,                   -- paid on
    Status  ENUM('paid','pending') NOT NULL DEFAULT 'pending',
    PaidVia VARCHAR(30)   NULL,
    TxnRef  VARCHAR(40)   NULL,
    PRIMARY KEY (UID, Month, Year),
    FOREIGN KEY (UK) REFERENCES buildingregistered(UniqueKey) ON DELETE CASCADE
);
