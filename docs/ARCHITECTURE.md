# Architecture — Java / Spring Boot Stack

A quick map of how the Java code is organized. This is the Spring Boot counterpart to MERN's `ARCHITECTURE.md`.

---

## Top-level structure

```
javastack/
├── courtsync-backend/              Spring Boot 3 + Spring Data MongoDB
│   ├── pom.xml                     Maven dependencies
│   ├── mvnw / mvnw.cmd             Maven wrapper scripts
│   ├── .env.example
│   └── src/main/java/com/courtsync/
│       ├── CourtsyncApplication.java   @SpringBootApplication main class
│       ├── config/                     Beans: MongoConfig, SecurityConfig, CorsConfig
│       ├── models/                     @Document classes (11)
│       ├── repositories/               MongoRepository interfaces (11)
│       ├── services/                   Business logic layer (per controller)
│       ├── controllers/                @RestController classes (16)
│       ├── dto/                        Request/response DTOs
│       ├── security/                   JwtService, JwtAuthFilter, UserPrincipal
│       ├── exceptions/                 GlobalExceptionHandler, AppException
│       ├── utils/                      PricingUtil, SlotGenerator, HmacUtil
│       └── seed/                       SeedRunner (CommandLineRunner)
│   └── src/main/resources/
│       ├── application.yml             Default config
│       └── application-seed.yml        Seed profile overrides
│
├── courtsync-frontend/             IDENTICAL to merstack/courtsync-frontend/
└── docs/
```

Spring Boot's convention: **layers, not features**. Models / Repositories / Services / Controllers / DTOs are separate top-level folders. Each layer has a file per resource.

---

## Backend

### Request lifecycle

```
Request → CORS filter → Spring Security filter chain →
  JwtAuthFilter → extracts Authorization header, validates JWT, sets SecurityContext →
  DispatcherServlet → matches @RequestMapping → routes to @RestController →
    @PreAuthorize check (if present) → 403 on mismatch →
    Controller method →
      Service method (business logic) →
      Repository method (MongoDB query via Spring Data) →
      Returns domain object →
    Controller wraps in ApiResponse<T> + returns ResponseEntity →
  Jackson serializes to JSON →
  GlobalExceptionHandler (on throw) → ResponseEntity<ApiResponse<?>> with success=false
```

### Models (11 total)

`@Document`-annotated classes in `models/`:

```java
// models/User.java
@Document(collection = "users")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class User {
    @Id
    private String id;

    @NotBlank
    private String name;

    private String email;  // BUG: BE-01 — missing @Indexed(unique = true)

    private String password;  // BUG: BE-01 — stored plaintext

    @Builder.Default
    private String role = "player";

    private String avatar;
    private boolean isVerified;
    private boolean onboardingComplete;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Instant updatedAt = Instant.now();
}
```

| Model | Purpose |
|---|---|
| `User` | Auth subject |
| `Venue` | A facility |
| `Court` | A bookable court |
| `Slot` | Time slot |
| `Booking` | Player reservation |
| `Payment` | Payment record |
| `SplitPayment` | Multi-payer booking |
| `Review` | Venue review |
| `Notification` | In-app notification |
| `MockEmail` | Mock-sent email |
| `Holiday` | Holiday calendar |

### Repositories

`interface XRepository extends MongoRepository<X, String>` for each model:

```java
// repositories/UserRepository.java
public interface UserRepository extends MongoRepository<User, String> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
}
```

Spring Data auto-generates query implementations from method names.

### Services

Business logic layer. One service per controller (kept 1:1 for simplicity — no interfaces):

```java
// services/AuthService.java
@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;  // injected but BUG: BE-01 not used
    private final MockEmailSender emailSender;

    public LoginResponse register(RegisterRequest request) {
        // BUG: BE-01 — no uniqueness check, plaintext password
        User user = User.builder()
            .name(request.getName())
            .email(request.getEmail())
            .password(request.getPassword())  // should be passwordEncoder.encode(...)
            .role("player")
            .build();
        User saved = userRepository.save(user);

        String token = jwtService.generateToken(saved);
        emailSender.send(saved.getEmail(), "Welcome to CourtSync!", "...", "welcome");

        return LoginResponse.from(saved, token);
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
            .orElseThrow(() -> new AppException(401, "Invalid credentials"));

        // BUG: BE-01 — plaintext compare instead of passwordEncoder.matches(...)
        if (!user.getPassword().equals(request.getPassword())) {
            throw new AppException(401, "Invalid credentials");
        }

        String token = jwtService.generateToken(user);
        return LoginResponse.from(user, token);
    }
}
```

### Controllers

`@RestController` classes with `@RequestMapping` prefix:

```java
// controllers/VenueController.java
@RestController
@RequestMapping("/api/venues")
@RequiredArgsConstructor
public class VenueController {
    private final VenueService venueService;

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> list(
        @RequestParam(required = false) String city
    ) {
        // BUG: BE-05 — hardcoded 'Mumbai' ignoring query param
        List<Venue> venues = venueService.list("Mumbai");
        return ResponseEntity.ok(ApiResponse.success(Map.of("venues", venues)));
    }

    @PostMapping
    // BUG: BE-02 — missing @PreAuthorize("hasAnyRole('OWNER','ADMIN')")
    public ResponseEntity<ApiResponse<Venue>> create(
        @RequestBody @Valid CreateVenueRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Venue created = venueService.create(request, principal.getUser());
        return ResponseEntity.status(201).body(ApiResponse.success(created));
    }
}
```

16 controllers total, one per resource.

### DTOs

Request/response shapes, separate from models:

```java
// dto/ApiResponse.java — the universal response wrapper
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ApiResponse<T> {
    private boolean success;
    private T data;
    private String message;

    public static <T> ApiResponse<T> success(T data) {
        return ApiResponse.<T>builder().success(true).data(data).build();
    }

    public static <T> ApiResponse<T> error(String message) {
        return ApiResponse.<T>builder().success(false).message(message).build();
    }
}
```

### Security

`security/` contains:
- `JwtService` — generate/parse tokens (uses jjwt library)
- `JwtAuthFilter` — `OncePerRequestFilter` that reads Authorization header, validates, sets SecurityContext
- `UserPrincipal` — `UserDetails` adapter wrapping `User`
- `SecurityConfig` — filter chain, `PasswordEncoder` bean, `@PreAuthorize` enabled

```java
// config/SecurityConfig.java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity  // enables @PreAuthorize
@RequiredArgsConstructor
public class SecurityConfig {
    private final JwtAuthFilter jwtAuthFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
            .csrf(c -> c.disable())
            .cors(Customizer.withDefaults())
            .sessionManagement(s -> s.sessionCreationPolicy(STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**", "/api/venues", "/api/search/**").permitAll()
                .anyRequest().authenticated())
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
            .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        // BUG: BE-01 — bean configured but never injected/used in AuthService
        return new BCryptPasswordEncoder();
    }
}
```

### Error handling

`exceptions/GlobalExceptionHandler.java`:

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ApiResponse<?>> handleApp(AppException ex) {
        return ResponseEntity.status(ex.getStatus())
            .body(ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<?>> handleValidation(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
            .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
            .collect(Collectors.joining(", "));
        return ResponseEntity.status(400).body(ApiResponse.error(msg));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<?>> handleGeneric(Exception ex) {
        // BUG: FS-06 — generic handler masks real errors
        return ResponseEntity.status(500).body(ApiResponse.error("Something went wrong"));
    }
}
```

### Utilities

`utils/`:

| File | Purpose |
|---|---|
| `PricingUtil.java` | `calculatePrice()` + `calculateRefund()` |
| `SlotGenerator.java` | Generate slots for a court+date range |
| `HmacUtil.java` | HMAC-SHA256 signing/verification |
| `MockEmailSender.java` | Saves to MockEmail collection |

### Seed

`seed/SeedRunner.java` is a `CommandLineRunner` activated by `--spring.profiles.active=seed`:

```java
@Component
@Profile("seed")
@RequiredArgsConstructor
public class SeedRunner implements CommandLineRunner {
    private final UserRepository userRepository;
    // ... all repositories

    @Override
    public void run(String... args) {
        System.out.println("🌱 Seeding database...");
        wipeAll();
        seedUsers();
        seedVenues();
        seedCourts();
        seedSlots();
        seedBookings();
        // ...
        System.out.println("🏸 Seed complete");
    }
}
```

Run: `./mvnw spring-boot:run -Dspring-boot.run.arguments=--spring.profiles.active=seed`

---

## Frontend

Identical to MERN — see `merstack/docs/ARCHITECTURE.md`.

---

## Database patterns

### References

Spring Data MongoDB uses `@DBRef` for references:

```java
@Document("bookings")
@Data
public class Booking {
    @Id private String id;
    @DBRef private User user;
    @DBRef private Venue venue;
    @DBRef private Court court;
    @DBRef private Slot slot;
    // ...
}
```

`@DBRef` is eagerly fetched by default. For lazy loading: `@DBRef(lazy = true)`. Prefer storing references as plain `String` IDs and fetching manually when you need control — it's faster and avoids surprises.

### Indexes

Declarative on the field or class:

```java
@Document("slots")
@CompoundIndexes({
    @CompoundIndex(name = "court_date_time", def = "{'court':1, 'date':1, 'startTime':1}", unique = true)
})
public class Slot {
    @Indexed private String courtId;
    // ...
}
```

### Transactions

Require a MongoDB replica set (Atlas M0 works). Use `@Transactional`:

```java
@Transactional
public void completeOnboarding(...) {
    venueRepository.save(venue);
    courtRepository.saveAll(courts);
    userRepository.save(user);
}
```

---

## Conventions & gotchas

### Lombok

Heavily used. Install the Lombok plugin in your IDE or none of the generated methods will be visible.

### Jackson serialization

Spring Boot uses Jackson. Date fields serialize as ISO strings by default. For MongoDB-camelCase → JSON-camelCase: no config needed.

### Profiles

- Default: regular server
- `seed`: runs the seeder then exits
- Add more profiles for staging/prod if needed

### Environment variables

`.env.example` for reference, but Spring Boot prefers `application.yml`:

```yaml
server:
  port: ${PORT:5000}

spring:
  data:
    mongodb:
      uri: ${MONGODB_URI}

app:
  jwt:
    secret: ${JWT_SECRET}
    ttl-hours: 24
  frontend-url: ${FRONTEND_URL:http://localhost:3000}
```

### Response shape

Every controller returns `ResponseEntity<ApiResponse<T>>`. The `ApiResponse` wrapper matches MERN: `{ success, data, message }`.

### No WebFlux

We use classic WebMVC. All handlers are synchronous. If a student wants to learn async Java, they can migrate to WebFlux later — but the learning curve is steep.

---

## Coming from MERN?

| Express/Mongoose | Spring Boot |
|---|---|
| `app.get('/path', auth, handler)` | `@GetMapping("/path")` on `@RestController` method |
| `authenticate` middleware | `JwtAuthFilter` + Spring Security |
| `authorize('admin')` | `@PreAuthorize("hasRole('ADMIN')")` |
| `req.user` | `@AuthenticationPrincipal UserPrincipal user` |
| `res.json(data)` | `return ResponseEntity.ok(ApiResponse.success(data))` |
| `throw new AppError(msg, 409)` | `throw new AppException(409, msg)` |
| Mongoose schema | `@Document public class X { ... }` |
| `Model.findById(id)` | `repository.findById(id).orElseThrow()` |
| `Model.find(filter)` | `repository.findAll()` or custom query method |
| Mongoose schema `unique: true` | `@Indexed(unique = true)` |
| Mongoose `index({ a:1, b:1 }, { unique: true })` | `@CompoundIndex(def = "{...}", unique = true)` |
| Middleware error handler | `@RestControllerAdvice` + `@ExceptionHandler` |
| `npm run seed` | `./mvnw spring-boot:run -Dspring-boot.run.arguments=--spring.profiles.active=seed` |

Bugs translate — same conceptual issues, different syntax and annotations.
