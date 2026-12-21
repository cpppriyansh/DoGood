# DoGood NGO Service

`ngo-service` lets NGO representatives submit organizations, admins review them, and donors find verified NGOs and open requests. It runs as an independent Java 21 / Spring Boot Maven project on port 8081.

## First milestone

1. A user with the `NGO_REPRESENTATIVE` role submits an organization. The service records the representative's user ID from the JWT and starts the organization in `PENDING` status.
2. An `ADMIN` reviews the submission and marks it `VERIFIED` or `REJECTED`.
3. Donors can browse verified organizations and open their public profiles.

## Onboarding API

| Endpoint | Who can use it | Behavior |
| --- | --- | --- |
| `POST /api/ngos` | `NGO_REPRESENTATIVE` | Submit an organization and return `201 Created`. |
| `GET /api/admin/ngos?status=PENDING` | `ADMIN` | List submissions waiting for review. |
| `PATCH /api/admin/ngos/{ngoId}/verification` | `ADMIN` | Mark a pending submission `VERIFIED` or `REJECTED`. |
| `GET /api/ngos` | Public | List verified organizations. |
| `GET /api/ngos/{ngoId}` | Public | Return a verified organization's public profile. |

## Run both services

Open each `pom.xml` as a Maven project. Start MySQL on port 3306 and use Java 21. The NGO service uses `dogood_ngo_db` and Flyway migrations V1 and V2. Its data includes the representative's user ID from the token. The user service owns the account and password.

The local setup uses two ignored files in the repository root. On a fresh checkout, create these files or supply equivalent environment variables. Keep the credentials private.

| Local file | Properties |
| --- | --- |
| `.local/user.properties` | `dogood.jwt.secret`, `demo.representative.password`, `demo.admin.password` |
| `.local/ngo.properties` | `dogood.jwt.secret`, `spring.datasource.username`, `spring.datasource.password` |

Set `dogood.jwt.secret` to the same Base64-encoded random key of at least 32 bytes in both files. Use separate random demo passwords of 12–128 characters. MySQL credentials must allow schema creation or refer to precreated databases. The JWT issuer is `dogood-user-service`, the audience is `dogood-api`, and access tokens last 15 minutes.

Start `UserServiceApplication` with profiles `local,demo`. In IntelliJ, link `ngo-service/pom.xml` as a Maven project and select **NGO Service Local** from the Run dropdown. The configuration launches `NgoApplication` with the `local` profile and looks for the ignored settings from the NGO module directory.

From PowerShell, the equivalent commands in separate terminals are

```powershell
# From user-service
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=local,demo'

# From ngo-service
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=local'
```

The demo initializer creates `representative@dogood.example` and `admin@dogood.example` on first startup. If a matching email already exists with a different password or role, startup reports a conflict. Once provisioned, the accounts can log in with just the `local` profile. Register a donor through the public registration endpoint.

## Test the workflow in Swagger

1. In [user Swagger](http://localhost:8080/swagger-ui.html), execute `POST /api/users/login` with the representative email and password. Copy the `accessToken` value.
2. In [NGO Swagger](http://localhost:8081/swagger-ui.html), click **Authorize** and paste just the token. Execute `POST /api/ngos` with the example below. Give each new submission a unique registration number. Save the returned `ngo.ngoId`.
3. While the submission is pending, the public profile returns `404`. Use the admin login and replace the token in NGO Swagger. Execute `GET /api/admin/ngos` and then the review PATCH with `{"status":"VERIFIED"}` or `{"status":"REJECTED"}`.
4. Look up the organization in the public directory. Only verified entries appear. Repeating the review returns `409`. A donor attempting submission gets `403`. Missing or invalid credentials on a protected endpoint give `401`.

```json
{
  "name": "Community Pantry",
  "registrationNumber": "PANTRY-002",
  "description": "Distributes food to local families",
  "contactEmail": "contact@pantry.example",
  "phone": "5550100",
  "street": "Park Road",
  "city": "Pune",
  "state": "Maharashtra",
  "pincode": "411001",
  "latitude": 18.52,
  "longitude": 73.85
}
```

## Resource requests and drop-offs

All routes below start with `/api/ngos/{ngoId}`. GET operations are public. Writes require the verified NGO's own representative. Use a future UTC timestamp for `expiresAt`. The first request can use `{"item":"Rice","unit":"kg","quantity":10,"urgency":"HIGH","expiresAt":"2028-01-01T00:00:00Z"}`.

| Endpoint | Purpose |
| --- | --- |
| `POST /requests` | Create a need with urgency `LOW`, `NORMAL` or `HIGH`. |
| `GET /requests` | Show open, unexpired needs with positive available quantity. |
| `PUT /requests/{requestId}/close` | Stop new reservations. |
| `PUT /requests/{requestId}/reservations/{allocationId}` | Accept an allocation with a body such as `{"quantity":8}`. |
| `PUT /requests/{requestId}/reservations/{allocationId}/receipt` | Record the drop-off with `{"actualQuantity":5}`. Zero releases the entire reservation. |
| `PUT /records/{referenceId}` | Record a distribution or utilization with a unique reference for the NGO. |
| `GET /records` | List public reports with quantities or amounts. |

Offers consume no capacity. Acceptance checks capacity and expiry inside a transaction. A need for 10 kg with 8 kg accepted has 2 kg available. Receiving 5 kg releases 3 kg, bringing availability to 5 kg. Previously accepted allocations can still be received after closure. Retrying the same allocation, receipt or report with the same values is safe. Conflicting retries return `409`.

For manual testing, use a positive allocation ID unique within the request. The future donation service will supply these IDs. To report items, use `{"requestId":1,"quantity":3,"description":"Community kitchen"}`. The total distributed quantity cannot exceed the actual receipts.

## Confirmed payments and utilization

Set `DOGOOD_PAYMENTS_ENABLED=true` and `SPRING_KAFKA_BOOTSTRAP_SERVERS` to connect a broker. The consumer listens on `dogood.payment.confirmed` for JSON such as `{"paymentId":"pay_demo_1","ngoId":1,"amountPaise":5000}`. Only the trusted payment producer should write confirmations. A repeated payment ID with the same details is safe. Conflicting confirmations raise an error.

Submit `{"paymentId":"pay_demo_1","amountPaise":3000,"description":"School supplies"}` through the records endpoint. Amounts use integer paise. Reports exceeding the confirmed balance or referring to another NGO's payment return `409`. The payment producer and donation orchestration belong to the upcoming services.

## Verification

From this directory run `.\mvnw.cmd test`. The tests use MySQL schema `dogood_ngo_test` and an embedded Kafka broker. See [the development log](../WORKLOG.md) for the local demo and test results.
