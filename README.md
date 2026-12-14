# Apartment Maintenance Payment System

A Java + JDBC + MySQL console application that lets an apartment society collect monthly
maintenance from its residents. Admins create the building and the bills; members register
into their room, see only their own bills and pay them.

> Next edition: Spring Boot REST API + React web UI on the same database design.

## Features

**Apartment administrator**
- Register an apartment (state / city / pincode, wings, floors, rooms) - all rooms are created automatically
- Set the monthly bill for all rooms at once or for a single room
- Check payments: pending, paid, by month, by room, monthly summary, member list
- Mark a bill Paid (cash) or back to Pending
- Add the society bank account; change username / password

**Member (resident)**
- Join with the apartment Unique Key, or find the apartment by state / district / city / name
- Pay pending bills (demo UPI flow) and see the paid-bill history - only their own bills
- Change username / password

## Project structure

```
src/Maintainance/
  Running/run.java            entry point and main menu
  Client/                     apartment administrator (registration, login, dashboard)
  User/                       apartment member (registration, login, dashboard)
  Payment/                    Payment model + loader
  Database/                   Database (connection, tables, safe queries), RetrievingAll
  Util/                       Input (keyboard), Validator (rules), PasswordUtil (hashing)
```

## Database design

`buildingregistered` (apartment) 1 --- n `buildingmember` (one row per room) ... `payment` (one row per room per month)

- `payment` primary key is (UID, Month, Year): history is kept, a new month never overwrites an old one
- `buildingmember` primary key is (AptKey, Wing, RoomNo): a room exists only once
- See `schema.sql` (the app creates the tables itself on first run)

## Security and quality

- All SQL with user input uses `PreparedStatement` (no SQL injection)
- Passwords are salted PBKDF2-HMAC-SHA256 hashes, never plain text
- No credentials in the code: use `db.properties` or env vars `DB_URL`, `DB_USER`, `DB_PASSWORD`
- A member can only pay a bill that belongs to their own room and is still pending
- Registering an apartment and its rooms is one database transaction (all or nothing)
- Wrong keyboard input never crashes the program; typing `exit` cancels any form
- Payments are a **demo gateway** - no real money moves

## Run it

1. Install JDK 17+ and MySQL; make sure MySQL is running.
2. Copy `db.properties.example` to `db.properties` and put your MySQL password.
3. Add the MySQL Connector/J jar as a library, and run `Maintainance.Running.run`
   (working directory = the project folder, so `db.properties` is found).

## Manual test checklist

- [ ] Register an apartment with wings and another one without wings
- [ ] Wrong username/password is rejected; 3 failed attempts return to the menu
- [ ] Member registration rejects a wrong room, a taken room, a taken username and a bad phone
- [ ] Set a bill for all rooms, then a different amount for one room
- [ ] A member sees only their own bills; paying twice is impossible
- [ ] Bill a new month: the previous month is still in the history
- [ ] Re-billing a month never changes a bill that is already paid
- [ ] Typing letters where a number is expected never crashes the program

## Roadmap

Spring Boot REST API + JWT, React dashboard (charts, PDF receipts, dark mode), real payment gateway (Razorpay test mode), e-mail / SMS reminders.
