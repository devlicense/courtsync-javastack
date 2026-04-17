# CourtSync — Java / Spring Boot Stack

A full-stack badminton court booking platform, built as a **realistic buggy codebase** for students to learn by fixing. Same product as the MERN/FastAPI/Django versions, same database, same frontend — but the backend is **Spring Boot 3 + Spring Data MongoDB** instead of Express + Mongoose.

Fork it, clone it, get it running, then pick up tickets one by one.

---

## What's inside

```
javastack/
├── courtsync-backend/          Spring Boot 3 + Spring Data MongoDB
├── courtsync-frontend/         Next.js 16 (App Router) + Tailwind + Shadcn
└── docs/
    ├── API.md                  Full API reference — identical contract to MERN
    ├── FEATURES.md             Product features + user roles + main flows
    ├── ARCHITECTURE.md         Spring Boot-specific code organization
    └── SEED_DATA.md            Seed accounts + sample data overview
```

---

## The stack

| Layer | Choice | Why |
|---|---|---|
| **Database** | MongoDB Atlas | Shared with other stacks |
| **Cache / Locks** | Upstash Redis | Optional |
| **Backend** | Spring Boot 3.3 + Java 21 | Industry standard for Java REST APIs |
| **Data** | Spring Data MongoDB | Official, well-supported |
| **Web layer** | Spring WebMVC (classic, synchronous) | Simpler than WebFlux for learning |
| **Auth** | Spring Security 6 + jjwt | Standard Java JWT stack |
| **Build tool** | Maven (`pom.xml`) | Most common in learning material |
| **Frontend** | Next.js 16 (App Router) | Identical to other stacks |

---

## Prerequisites

- **Java 21 (LTS)** — [Temurin](https://adoptium.net/) recommended
- **Maven 3.9+** (or just use the bundled `./mvnw` wrapper)
- **Node.js 20+** (for the frontend)
- **A MongoDB Atlas account** (free M0 cluster is enough)
- **Git**

Check: `java -version` should print `openjdk version "21.x.x"`.

---

## First-time setup

### 1. Clone the repo

```bash
git clone <your-fork-url> javastack
cd javastack
```

### 2. Spin up MongoDB Atlas

Same instructions as MERN. You can point this backend at the same cluster.

### 3. Backend setup

```bash
cd courtsync-backend
cp .env.example .env
```

Open `.env` and fill in:

```ini
MONGODB_URI=mongodb+srv://<user>:<pass>@<cluster>.mongodb.net/courtsync
JWT_SECRET=courtsync-dev-secret-change-me-must-be-at-least-256-bits-long-for-jjwt
FRONTEND_URL=http://localhost:3000
PORT=5000
```

Seed the database (one-time):

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--spring.profiles.active=seed
# Wait for "🏸 Seed complete" then Ctrl+C
```

Run the server:

```bash
./mvnw spring-boot:run
```

You should see:
```
Tomcat started on port 5000
CourtSync API ready
```

### 4. Frontend setup

In a new terminal:

```bash
cd courtsync-frontend
cp .env.example .env.local
```

Open `.env.local`:

```ini
NEXT_PUBLIC_API_URL=http://localhost:5000/api
```

Install and run:

```bash
npm install
npm run dev     # starts on port 3000
```

Open [http://localhost:3000](http://localhost:3000).

### 5. Log in with seeded accounts

Same as MERN:

| Role | Email | Password |
|---|---|---|
| Admin | `admin@courtsync.com` | `admin123` |
| Owner | `owner1@courtsync.com` | `owner123` |
| Player | `player1@courtsync.com` | `player123` |

---

## Useful commands

### Backend

```bash
./mvnw spring-boot:run                                           # dev (default profile)
./mvnw spring-boot:run -Dspring-boot.run.arguments=--spring.profiles.active=seed   # seed DB
./mvnw clean package                                              # build JAR
./mvnw test                                                       # run tests
java -jar target/courtsync-backend-0.0.1-SNAPSHOT.jar            # run built JAR
```

### Frontend

```bash
npm run dev         # Turbopack dev server on :3000
npm run build
npm run lint
```

---

## Troubleshooting

<details>
<summary><strong>Backend won't start / port 5000 in use</strong></summary>

- Check another backend isn't running (MERN/FastAPI/Django use the same port)
- Kill stale: Windows `netstat -ano | findstr :5000` → `taskkill /PID <pid> /F`. Mac/Linux `lsof -i :5000` → `kill -9 <pid>`
</details>

<details>
<summary><strong>Java version mismatch</strong></summary>

- `java -version` must show 21 or higher
- If you have multiple JDKs, set `JAVA_HOME` to the 21 install
- Maven needs the same: `mvn -v` should show the Java 21 path
</details>

<details>
<summary><strong>JWT_SECRET too short error</strong></summary>

- jjwt requires a 256-bit secret for HS256 — the `.env.example` has a long-enough default
- If you customize, use a 32+ character string
</details>

<details>
<summary><strong>MongoDB connection refused</strong></summary>

- Verify `MONGODB_URI` in `.env`
- Atlas Network Access: allowlist your IP
- URL-encode special chars in password
</details>

<details>
<summary><strong>Long first compile</strong></summary>

The first `./mvnw spring-boot:run` downloads all Maven deps (~80-150MB). Subsequent runs are fast.
</details>

---

## Docs

- **[docs/API.md](docs/API.md)** — All REST endpoints (identical contract to MERN)
- **[docs/FEATURES.md](docs/FEATURES.md)** — Product features
- **[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)** — Spring Boot code organization, patterns, gotchas
- **[docs/SEED_DATA.md](docs/SEED_DATA.md)** — Seed accounts, sample data

---

## Why Spring Boot?

This stack is for students who want classical enterprise Java:

- **Industry default for Java REST APIs** — 80%+ of Java backend jobs use Spring Boot
- **Strict separation of concerns** — Controllers / Services / Repositories / DTOs / Models — you'll see the pattern everywhere
- **Type-safe everywhere** — no Pydantic-style runtime validation needed; the compiler does it
- **Spring Security is battle-tested** — JWT auth, role-based access, filter chains — all Spring primitives
- **Strong IDE support** — IntelliJ IDEA Community is free and gives the best experience

If you've done MERN/FastAPI/Django, the feel is different here: **much more ceremony, much more structure**. That's Java's trade-off — verbose but unambiguous.

---

## A note on verbosity

Java requires classes, imports, annotations, getters/setters for everything. We use **Lombok** to cut the boilerplate:

```java
@Data                    // generates getters, setters, equals, hashCode, toString
@Builder                 // generates builder pattern
@AllArgsConstructor      // generates all-args constructor
@NoArgsConstructor       // generates no-args constructor
public class User { ... }
```

If your IDE complains about missing methods, install the Lombok plugin. IntelliJ: `Preferences → Plugins → Lombok`.

---

## A note on "bugs"

Some things are intentionally broken or incomplete. Don't fix bugs you weren't assigned. Stay inside your ticket's scope.

Happy shipping. 🏸☕
