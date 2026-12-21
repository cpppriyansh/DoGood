# DoGood development log

## December 21, 2026 — NGO service

The starting point was a working registration, login, and profile API in `user-service` and a proposed NGO API in `ngo-service/README.md`.

### Implementation decisions

- Run the independent NGO application on port 8081 with its own MySQL schema, `dogood_ngo_db`. Use the existing Spring Boot version and Java 21.
- Use the existing JWT issuer, audience, subject, and role. Both services need a common signing key to validate the same tokens. Keep local credentials outside version control.
- Give the two privileged demo accounts a dedicated, opt-in local setup. Public registration creates donors.
- Only an admin can resolve a pending submission. Only verified NGOs appear publicly. Store the representative ID from the token and omit it from public responses.
- Keep capacity and distribution records with the NGO service. Identify accepted allocations by their external allocation IDs. Validate spending against confirmed payments.

### Onboarding

- Created the Maven project, wrapper, security rules, JPA mapping and V1 migration. Flyway applied V1 to `dogood_ngo_db` on the local MySQL server.
- Added local-only demo provisioning in `user-service`. Login and profile calls confirmed the `NGO_REPRESENTATIVE` and `ADMIN` roles. Repeating setup checks existing accounts and refuses to overwrite a conflicting account.
- The five existing user-service tests passed. Both local servers started and OpenAPI exposed the five onboarding operations and the bearer scheme.
- Added ignored local configuration files. The local NGO connection uses the existing MySQL credentials. Both services use the same generated JWT key.

### Needs, reservations and reports

- Flyway applied `V2__needs_and_distribution.sql` to `dogood_ngo_db`. It created resource requests, reservations, payment confirmations and distribution records. Both migrations also ran against the separate `dogood_ngo_test` schema.
- Added representative-only writes for the verified organization's owner. Acceptance locks the need and checks its remaining quantity, closure and expiry. A receipt releases the full reservation and adds the quantity actually received.
- Added retry checks for allocations, receipts and record references. Distribution reports consume received stock. Utilization reports consume confirmed payments in integer paise.
- Added an opt-in Kafka listener for `dogood.payment.confirmed`. Replaying an identical payment leaves the balance intact.

### Checks and local data

| Check | Result |
| --- | --- |
| User-service Maven suite | 5 passed. |
| NGO-service Maven suite | 6 passed using MySQL and an embedded Kafka broker. |
| Swagger submission through Chrome | Donor received 403. Representative received 201. |
| Directory and profile | Pending demo hidden and profile returned 404. Admin approved it, then listing and profile showed it. |
| Role checks and repeat reviews | Automated tests confirmed donor denial, admin-only review, final review conflict and hidden rejected applications. |
| Concurrency and expiry | Two competing reservations of 7 against a need of 10 left 3 available. An expired request rejected new reservations. |
| Drop-off and distribution | Repeated acceptance of 8 kg counted once. Receipt of 5 kg released 3 kg. A 3 kg distribution appeared on the public record. |
| Payment consumer | A test message reached MySQL through embedded Kafka. Separate checks covered replay and spending above the confirmed amount. |

The running local example is **DoGood Demo Pantry**, NGO 1. Its rice request is request 1. Three local demo logins are available through user-service. Read their passwords in the ignored `.local/user.properties` file.

| Email | Password property |
| --- | --- |
| `donor@dogood.example` | `demo.donor.password` |
| `representative@dogood.example` | `demo.representative.password` |
| `admin@dogood.example` | `demo.admin.password` |

The donor was created through normal registration. The other two accounts came from the local demo initializer. The service guides describe how to restart the applications. [Open the NGO guide](ngo-service/README.md).

### Integration work still ahead

The donation service will own offers, matching and allocation IDs. The payment service will produce confirmed payment events from Razorpay test payments. The local NGO listener stays off until configured with a broker. The payment test used a synthetic event. The gateway and React frontend are separate milestones.
