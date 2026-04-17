# CourtSync Backend — Spring Boot 3

Spring Boot 3.3 + Spring Data MongoDB + Spring Security 6 + JWT. Classic WebMVC (synchronous).

## Requirements

- **Java 21** (LTS)
- **Maven** (or use the bundled wrapper `./mvnw`)
- **MongoDB Atlas** or a local MongoDB instance

## Quick start

1. Copy `.env.example` and set your `MONGODB_URI`:

   ```bash
   cp .env.example .env
   ```

2. Export environment variables (or use a `.env` loader of your choice — Spring Boot reads them via `${...}` in `application.yml`):

   ```bash
   export MONGODB_URI="mongodb+srv://user:pass@cluster.mongodb.net/courtsync"
   export JWT_SECRET="courtsync-dev-secret-change-me-must-be-at-least-256-bits-long"
   export FRONTEND_URL="http://localhost:3000"
   export PAYMENT_SECRET="courtsync-payment-mock-secret"
   ```

3. Seed the database (wipes and re-populates the `courtsync` DB):

   ```bash
   ./mvnw spring-boot:run -Dspring-boot.run.arguments=--spring.profiles.active=seed
   ```

4. Start the API server:

   ```bash
   ./mvnw spring-boot:run
   ```

The server listens on **http://localhost:5000**.

## Test credentials (after seeding)

| Role   | Email                      | Password    |
|--------|----------------------------|-------------|
| Admin  | admin@courtsync.com        | admin123    |
| Owner  | owner1@courtsync.com       | owner123    |
| Player | player1@courtsync.com      | player123   |

## Project layout

```
src/main/java/com/courtsync/
├── CourtsyncApplication.java   Entry point
├── config/                     Mongo, Security, CORS, shared beans
├── models/                     @Document classes (11)
├── repositories/               MongoRepository interfaces
├── services/                   Business logic
├── controllers/                @RestController (16)
├── dto/                        Request/response DTOs + ApiResponse
├── security/                   JWT filter + service + UserDetails
├── exceptions/                 Global handler + AppException
├── utils/                      Pricing, slot generation, HMAC, mock email
└── seed/                       CommandLineRunner (profile=seed)
```

## API

See `docs/API.md` in the parent repo. Routes mirror the MERN backend at `/api/...`.
Response shape:

```json
{ "success": true, "data": { ... }, "message": "..." }
```

## Notes for students

This project deliberately ships with 25 realistic bugs for you to hunt down and fix — the same bugs the MERN and FastAPI versions ship with, translated to Spring Boot idioms. Don't look for them upfront; just work through the tickets.
