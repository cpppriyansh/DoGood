# DoGood

DoGood helps donors find verified NGOs, offer items for personal drop-off, and make monetary donations through Razorpay test mode. The project is currently building `user-service` first.

## Progress

- [x] Generated the Maven `user-service` project with Java 21, Spring Boot, Spring Data JPA, Spring Security, MySQL, and Flyway.
- [x] Connected the service to the local MySQL database `dogood_user_db`.
- [x] Added Flyway V1 to create `users` and V2 to rename the primary key to `user_id`, add phone and status, and create `addresses`.
- [x] Mapped `User` and `Address` with a one-to-one relationship. MySQL enforces at most one address per user.
- [x] Added the `DONOR`, `NGO_REPRESENTATIVE`, and `ADMIN` roles and the `ACTIVE` and `INACTIVE` user statuses.
- [x] Added `UserRepository` with email lookup for registration and login.
- [x] Added donor registration with input validation, duplicate-email handling, and password hashing.
- [ ] Add login, JWTs, and profile endpoints.

## Run locally

Use Java 21 and a local MySQL server. Open `user-service/pom.xml` as a Maven project in IntelliJ, configure the MySQL connection in `user-service/src/main/resources/application.properties`, and run `UserServiceApplication`. Keep database credentials out of version control.

Flyway runs migrations on startup and Hibernate validates the resulting schema. Add a new versioned migration for future schema changes.

## Donor registration

Send JSON to `POST /api/users/register` with `fullName`, `email`, `password` (8–128 characters), and optional `phone`. A successful request returns `201 Created` with `userId`. Invalid input returns `400 Bad Request`, and an existing email returns `409 Conflict`.

New accounts start as `DONOR` and `ACTIVE`. Donors can provide an address later when the profile or physical donation flow is built.
