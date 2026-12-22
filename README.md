# DoGood

DoGood helps donors find verified NGOs and their current needs. This repository contains the user and NGO services. The donation and Razorpay services are planned.

| Service | Local Swagger UI | Responsibilities |
| --- | --- | --- |
| `user-service` | [Port 8080](http://localhost:8080/swagger-ui.html) | Registration, login, JWTs, profiles and local test accounts |
| [`ngo-service`](ngo-service/README.md) | [Port 8081](http://localhost:8081/swagger-ui.html) | NGO verification, directory, requests, capacity and reporting |
| Service | Local Swagger UI | Responsibilities |
|---|---|---|
| `donation-service` | [Port 8082](http://localhost:8082/swagger-ui/index.html) | Money and item donations, donation status management, donation history and payment records |

See the [development log](WORKLOG.md) for decisions and verification results. The [NGO setup guide](ngo-service/README.md) explains how to run both services together.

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
- [x] Added `GET /api/users/me` to read the signed-in user's profile.
- [x] Added opt-in demo accounts for representatives and admins.
- [x] Added NGO submission, admin review and the public verified directory.
- [x] Added item requests, reservations, receipts, distribution records and payment utilization checks.
- [ ] Connect the donation and payment services to the NGO APIs and payment event consumer.

## Run locally

Use Java 21 and a local MySQL server. Open `user-service/pom.xml` as a Maven project in IntelliJ, configure the MySQL connection in `user-service/src/main/resources/application.properties`, and run `UserServiceApplication`. Keep database credentials out of version control.

Flyway runs migrations on startup and Hibernate validates the resulting schema. Add a new versioned migration for future schema changes.

## Donor registration

Send JSON to `POST /api/users/register` with `fullName`, `email`, `password` (8–128 characters), and optional `phone`. A successful request returns `201 Created` with `userId`. Invalid input returns `400 Bad Request`, and an existing email returns `409 Conflict`.

New accounts start as `DONOR` and `ACTIVE`. Donors can provide an address later when the profile or physical donation flow is built.

## Login

Send `email` and `password` as JSON to `POST /api/users/login`. Valid credentials for an active user return `200 OK` with `accessToken`, `tokenType` (`Bearer`), and `expiresIn` (`900` seconds). Send the token as `Authorization: Bearer <accessToken>` on protected requests. Invalid input returns `400 Bad Request`. An unknown email, wrong password, or inactive account returns `401 Unauthorized`.

For both services, use the same Base64 signing key generated from at least 32 random bytes. The `local` profile reads the ignored configuration files in `.local/`. Set `DOGOOD_JWT_SECRET` to override the key in both processes. When run alone under `local` without any key, the user service generates one at startup and those tokens expire on restart.

## Test endpoints in Swagger UI

In IntelliJ, open **Run → Edit Configurations → UserServiceApplication** and set **Active profiles** to `local`. Restart the service and open `http://localhost:8080/swagger-ui.html`. Expand an endpoint, choose **Try it out**, and click **Execute** to see its response.

To test `GET /api/users/me`, log in through Swagger and copy the `accessToken`. Click **Authorize**, paste the token value, and execute `GET /api/users/me`. The endpoint returns the current user's ID, full name, email, phone, role, and status. A missing or invalid token or an inactive account returns `401 Unauthorized`.

### Donation Service

- [x] Created the Maven `donation-service` project using Java 21 and Spring Boot.
- [x] Configured the service to run on port `8082`.
- [x] Connected the service to the local MySQL database `dogood_donation_db`.
- [x] Configured Flyway database migration and Hibernate schema validation.
- [x] Created database tables for `donations`, `donation_items`, `payments`, and `donation_status_history`.
- [x] Created Donation, DonationItem, Payment, and DonationStatusHistory entities.
- [x] Added DonationType and DonationStatus enums.
- [x] Implemented donation creation for money donations.
- [x] Implemented item donation creation with support for multiple items in a single donation.
- [x] Added APIs to retrieve all donations, donations by ID, donor ID, and NGO ID.
- [x] Implemented donation update and cancellation functionality.
- [x] Added an API to retrieve all items associated with a donation.
- [x] Implemented NGO donation decision APIs to accept or decline donations.
- [x] Added an API to mark accepted item donations as received.
- [x] Implemented automatic donation status history tracking for accept, decline, receive, and cancel operations.
- [x] Added an API to retrieve donation status history using a response DTO.
- [x] Implemented payment creation for money donations with an initial `PENDING` status.
- [x] Added an API to retrieve payment details using donation ID.
- [x] Implemented payment status updates for development and testing (`SUCCESS` and `FAILED`).
- [x] Created request and response DTOs for donation, item donation, payment, and status history operations.
- [x] Added repositories, service interfaces, service implementations, controllers, validation, and exception handling.
- [x] Tested the implemented APIs using Swagger UI and verified database records in MySQL.

**Pending work:**
- [ ] Integrate a real payment gateway such as Razorpay.
- [ ] Implement secure payment verification and webhook handling.
- [ ] Synchronize successful payment events with the donation workflow.
- [ ] Implement donation allocation and distribution workflows.
- [ ] Integrate Donation Service with User Service and NGO Service.
