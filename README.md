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
- [x] Added login that verifies the email, password, and active account status.
- [x] Issue signed JWT access tokens on login and validate them on protected requests.
- [ ] Add protected profile endpoints.

## Run locally

Use Java 21 and a local MySQL server. Open `user-service/pom.xml` as a Maven project in IntelliJ, configure the MySQL connection in `user-service/src/main/resources/application.properties`, and run `UserServiceApplication`. Keep database credentials out of version control.

Flyway runs migrations on startup and Hibernate validates the resulting schema. Add a new versioned migration for future schema changes.

## Donor registration

Send JSON to `POST /api/users/register` with `fullName`, `email`, `password` (8–128 characters), and optional `phone`. A successful request returns `201 Created` with `userId`. Invalid input returns `400 Bad Request`, and an existing email returns `409 Conflict`.

New accounts start as `DONOR` and `ACTIVE`. Donors can provide an address later when the profile or physical donation flow is built.

## Login

Send `email` and `password` as JSON to `POST /api/users/login`. Valid credentials for an active user return `200 OK` with `accessToken`, `tokenType` (`Bearer`), and `expiresIn` (`900` seconds). Send the token as `Authorization: Bearer <accessToken>` on protected requests. Invalid input returns `400 Bad Request`. An unknown email, wrong password, or inactive account returns `401 Unauthorized`.

The `local` profile generates a signing key on startup when `DOGOOD_JWT_SECRET` is unset, so those tokens expire on restart. Set `DOGOOD_JWT_SECRET` to a Base64 value generated from at least 32 random bytes to keep tokens valid across restarts. The secret is required outside the `local` profile.

## Test endpoints in Swagger UI

In IntelliJ, open **Run → Edit Configurations → UserServiceApplication** and set **Active profiles** to `local`. Restart the service and open `http://localhost:8080/swagger-ui.html`. Expand an endpoint, choose **Try it out**, and click **Execute** to see its response.
