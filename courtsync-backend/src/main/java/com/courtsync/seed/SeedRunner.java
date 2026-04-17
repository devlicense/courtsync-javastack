package com.courtsync.seed;

import com.courtsync.models.*;
import com.courtsync.repositories.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Seed runner — activated only with `--spring.profiles.active=seed`.
 * Wipes all collections and re-populates with data matching the MERN seed
 * (same 50 users, 10 venues, 30 courts, same deterministic test accounts).
 *
 * Run: ./mvnw spring-boot:run -Dspring-boot.run.arguments=--spring.profiles.active=seed
 */
@Component
@Profile("seed")
public class SeedRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedRunner.class);

    private final UserRepository userRepository;
    private final VenueRepository venueRepository;
    private final CourtRepository courtRepository;
    private final SlotRepository slotRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final SplitPaymentRepository splitPaymentRepository;
    private final ReviewRepository reviewRepository;
    private final NotificationRepository notificationRepository;
    private final MockEmailRepository mockEmailRepository;
    private final HolidayRepository holidayRepository;

    private final Random rand = new Random(42); // deterministic

    public SeedRunner(UserRepository userRepository,
                      VenueRepository venueRepository,
                      CourtRepository courtRepository,
                      SlotRepository slotRepository,
                      BookingRepository bookingRepository,
                      PaymentRepository paymentRepository,
                      SplitPaymentRepository splitPaymentRepository,
                      ReviewRepository reviewRepository,
                      NotificationRepository notificationRepository,
                      MockEmailRepository mockEmailRepository,
                      HolidayRepository holidayRepository) {
        this.userRepository = userRepository;
        this.venueRepository = venueRepository;
        this.courtRepository = courtRepository;
        this.slotRepository = slotRepository;
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.splitPaymentRepository = splitPaymentRepository;
        this.reviewRepository = reviewRepository;
        this.notificationRepository = notificationRepository;
        this.mockEmailRepository = mockEmailRepository;
        this.holidayRepository = holidayRepository;
    }

    private static final String[][] CITIES = {
        {"Mumbai", "Maharashtra", "72.8777", "19.0760"},
        {"Bangalore", "Karnataka", "77.5946", "12.9716"},
        {"Delhi", "Delhi", "77.1025", "28.7041"}
    };

    private static final String[] VENUE_NAMES = {
        "Shuttle Zone", "SmashPoint Arena", "NetPlay Sports", "CourtKings Hub",
        "Feather & Racket Club", "Ace Badminton Center", "Rally Point",
        "DriveShuttle Sports", "TopSpin Arena", "BirdieNest Courts"
    };

    private static final String[] STREETS = {
        "MG Road", "Park Street", "Brigade Road", "Linking Road", "FC Road",
        "Station Road", "Ring Road", "Lake View Road", "Sector 15", "Koramangala 4th Block"
    };

    private static final String[] AMENITIES = {
        "parking", "washroom", "cafeteria", "wifi", "water", "first_aid",
        "coaching", "equipment_rental", "changing_room", "locker",
        "lighting", "air_conditioning"
    };

    private static final String[] FIRST_NAMES = {
        "Arjun","Priya","Rahul","Sneha","Vikram","Anjali","Rohan","Meera","Karan","Divya",
        "Aditya","Neha","Siddharth","Pooja","Varun","Shreya","Nikhil","Riya","Akash","Ishita",
        "Gaurav","Kavya","Mohit","Tanvi","Harsh","Ananya","Jay","Simran","Dev","Nisha",
        "Raj","Komal","Aman","Sakshi","Kunal","Megha","Sahil","Tanya","Vivek","Bhavna",
        "Omar","Fatima","Kabir","Zara","Rishi","Aisha","Manav","Kiara","Yash","Diya"
    };
    private static final String[] LAST_NAMES = {
        "Sharma","Patel","Kumar","Singh","Reddy","Gupta","Nair","Joshi","Verma","Iyer"
    };

    private static final String[] REVIEW_COMMENTS = {
        "Great courts and facilities! Will definitely come back.",
        "Clean and well-maintained. Staff was friendly.",
        "Good lighting for evening games. Parking could be better.",
        "Excellent synthetic courts. Perfect for serious players.",
        "Affordable prices for the quality offered.",
        "Best badminton venue in the city. Highly recommend!",
        "Coaching facility is a great addition.",
        "Surface quality is excellent. No complaints.",
        "Friendly community of players. Good vibes overall.",
        "Location is convenient. Easy to reach by metro."
    };

    private static final double[] BASE_PRICES = {300, 400, 500, 600, 500, 350, 450, 700, 550, 800};

    @Override
    public void run(String... args) {
        log.info("Connecting to MongoDB for seeding...");

        // Wipe
        userRepository.deleteAll();
        venueRepository.deleteAll();
        courtRepository.deleteAll();
        slotRepository.deleteAll();
        bookingRepository.deleteAll();
        paymentRepository.deleteAll();
        splitPaymentRepository.deleteAll();
        reviewRepository.deleteAll();
        notificationRepository.deleteAll();
        mockEmailRepository.deleteAll();
        holidayRepository.deleteAll();
        log.info("Cleared all collections");

        // Users: admin, 5 owners, 44 players (50 total)
        List<User> users = new ArrayList<>();
        users.add(userRepository.save(User.builder()
            .name("Admin User").email("admin@courtsync.com").password("admin123")
            .role("admin").isVerified(true).phone("+91-9000000001")
            .avatar("https://api.dicebear.com/7.x/initials/svg?seed=AU&backgroundColor=6366f1")
            .build()));

        for (int i = 0; i < 5; i++) {
            String name = FIRST_NAMES[i] + " " + LAST_NAMES[i];
            users.add(userRepository.save(User.builder()
                .name(name).email("owner" + (i + 1) + "@courtsync.com")
                .password("owner123").role("owner").isVerified(true).onboardingComplete(true)
                .phone("+91-90000000" + (10 + i))
                .avatar("https://api.dicebear.com/7.x/initials/svg?seed=" + name.replace(" ", "+") + "&backgroundColor=8b5cf6")
                .build()));
        }
        for (int i = 5; i < 49; i++) {
            String name = FIRST_NAMES[i % FIRST_NAMES.length] + " " + LAST_NAMES[rand.nextInt(LAST_NAMES.length)];
            users.add(userRepository.save(User.builder()
                .name(name).email("player" + (i - 4) + "@courtsync.com")
                .password("player123").role("player").isVerified(i < 42)
                .phone("+91-9" + (100000000 + rand.nextInt(899999999)))
                .avatar("https://api.dicebear.com/7.x/initials/svg?seed=" + name.replace(" ", "+") + "&backgroundColor=3b82f6")
                .build()));
        }
        log.info("Created {} users", users.size());

        User admin = users.get(0);
        List<User> owners = users.subList(1, 6);
        List<User> players = users.subList(6, users.size());
        User player1 = players.get(0);
        User player2 = players.get(1);
        User player3 = players.get(2);

        // Venues: 10
        List<Venue> venues = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            String[] cityInfo = CITIES[i % CITIES.length];
            User owner = owners.get(i % owners.size());

            Venue venue = Venue.builder()
                .name(VENUE_NAMES[i])
                .description("Premium badminton facility with well-maintained courts.")
                .owner(owner.getId())
                .address(Venue.Address.builder()
                    .street((1 + rand.nextInt(500)) + " " + STREETS[i])
                    .city(cityInfo[0])
                    .state(cityInfo[1])
                    .zipCode("" + (100000 + rand.nextInt(900000)))
                    .build())
                .location(Venue.GeoPoint.builder()
                    .type("Point")
                    .coordinates(List.of(
                        Double.parseDouble(cityInfo[2]) + (rand.nextDouble() - 0.5) * 0.08,
                        Double.parseDouble(cityInfo[3]) + (rand.nextDouble() - 0.5) * 0.08))
                    .build())
                .phone("+91-" + (7000000000L + (long)(rand.nextDouble() * 2000000000L)))
                .email("info@" + VENUE_NAMES[i].toLowerCase().replaceAll("[^a-z]", "") + ".com")
                .photos(new ArrayList<>(List.of(
                    "https://images.unsplash.com/photo-1626224583764-f87db24ac4ea?w=800&h=500&fit=crop",
                    "https://images.unsplash.com/photo-1613918431703-aa50889e3be6?w=800&h=500&fit=crop",
                    "https://images.unsplash.com/photo-1554068865-24cecd4e34b8?w=800&h=500&fit=crop"
                )))
                .amenities(randomAmenities())
                .operatingHours(new Venue.OperatingHours("06:00", "22:00"))
                .basePrice(BASE_PRICES[i])
                .isActive(true)
                .avgRating(Math.round((3.5 + rand.nextDouble() * 1.4) * 10.0) / 10.0)
                .totalReviews(10 + rand.nextInt(30))
                .totalBookings(50 + rand.nextInt(250))
                .build();
            venues.add(venueRepository.save(venue));
        }
        log.info("Created {} venues", venues.size());

        // Courts: 3 per venue
        List<Court> courts = new ArrayList<>();
        String[][] courtCfg = {
            {"Court A", "doubles", "synthetic"},
            {"Court B", "singles", "wooden"},
            {"Court C", "multi", "mat"}
        };
        for (Venue v : venues) {
            for (String[] cfg : courtCfg) {
                courts.add(courtRepository.save(Court.builder()
                    .venue(v.getId()).name(cfg[0]).type(cfg[1]).surface(cfg[2])
                    .isActive(true).build()));
            }
        }
        log.info("Created {} courts", courts.size());

        // Slots: -7..+7 days, 06:00..21:00, 1-hour
        List<Slot> allSlots = new ArrayList<>();
        for (Court court : courts) {
            Venue venue = venues.stream().filter(v -> v.getId().equals(court.getVenue())).findFirst().orElseThrow();
            for (int day = -7; day <= 7; day++) {
                String date = LocalDate.now().plusDays(day).toString();
                for (int hour = 6; hour < 22; hour++) {
                    String status;
                    if (day < 0)       status = rand.nextDouble() < 0.4 ? "booked" : "available";
                    else if (day == 0) status = rand.nextDouble() < 0.3 ? "booked" : "available";
                    else               status = rand.nextDouble() < 0.25 ? "booked" : "available";
                    allSlots.add(Slot.builder()
                        .court(court.getId()).venue(venue.getId()).date(date)
                        .startTime(String.format("%02d:00", hour))
                        .endTime(String.format("%02d:00", hour + 1))
                        .price(venue.getBasePrice())
                        .basePrice(venue.getBasePrice())
                        .status(status)
                        .build());
                }
            }
        }
        List<Slot> createdSlots = slotRepository.saveAll(allSlots);
        log.info("Created {} slots", createdSlots.size());

        // Bookings
        List<Slot> bookedSlots = createdSlots.stream().filter(s -> "booked".equals(s.getStatus())).toList();
        List<Booking> bookings = new ArrayList<>();
        int idx = 0;
        String[] p1Statuses = {"confirmed","confirmed","completed","completed","completed","pending","cancelled"};

        for (int i = 0; i < 15 && idx < bookedSlots.size(); i++, idx++) {
            bookings.add(makeBooking(player1, bookedSlots.get(idx), p1Statuses[i % p1Statuses.length]));
        }
        for (int i = 0; i < 10 && idx < bookedSlots.size(); i++, idx++) {
            bookings.add(makeBooking(player2, bookedSlots.get(idx), null));
        }
        for (int i = 0; i < 8 && idx < bookedSlots.size(); i++, idx++) {
            bookings.add(makeBooking(player3, bookedSlots.get(idx), null));
        }
        for (; idx < Math.min(bookedSlots.size(), 300); idx++) {
            bookings.add(makeBooking(players.get(rand.nextInt(players.size())), bookedSlots.get(idx), null));
        }
        log.info("Created {} bookings", bookings.size());

        // Payments: one per booking
        List<Payment> payments = new ArrayList<>();
        String[] methods = {"card", "upi", "wallet", "net_banking"};
        for (Booking b : bookings) {
            payments.add(paymentRepository.save(Payment.builder()
                .booking(b.getId()).user(b.getUser()).amount(b.getTotalAmount())
                .status("refunded".equals(b.getPaymentStatus()) ? "refunded" : "completed")
                .method(methods[rand.nextInt(methods.length)])
                .gatewayOrderId("order_" + randomAlpha(16))
                .gatewayPaymentId("pay_" + randomAlpha(16))
                .gatewaySignature("sig_" + randomAlpha(16))
                .build()));
        }
        log.info("Created {} payments", payments.size());

        // Split payments: 5
        List<Booking> confirmed = bookings.stream().filter(b -> "confirmed".equals(b.getStatus())).toList();
        List<SplitPayment> splits = new ArrayList<>();
        for (int i = 0; i < Math.min(5, confirmed.size()); i++) {
            Booking b = confirmed.get(i);
            int splitCount = 2 + rand.nextInt(2);
            double perPerson = Math.ceil(b.getTotalAmount() / splitCount);
            List<SplitPayment.Participant> parts = new ArrayList<>();
            parts.add(SplitPayment.Participant.builder()
                .user(player2.getId()).email(player2.getEmail())
                .status("paid").paidAt(Instant.now()).build());
            if (splitCount > 2) {
                parts.add(SplitPayment.Participant.builder()
                    .user(player3.getId()).email(player3.getEmail())
                    .status("pending").build());
            }
            splits.add(splitPaymentRepository.save(SplitPayment.builder()
                .booking(b.getId()).initiator(b.getUser())
                .totalAmount(b.getTotalAmount()).splitCount(splitCount).perPersonAmount(perPerson)
                .participants(parts).status("partially_paid")
                .expiresAt(Instant.now().plus(30, ChronoUnit.MINUTES))
                .build()));
        }
        log.info("Created {} split payments", splits.size());

        // Reviews
        List<Review> reviews = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            Venue v = venues.get(i);
            reviews.add(reviewRepository.save(Review.builder()
                .user(player1.getId()).venue(v.getId())
                .rating(3 + rand.nextInt(3)).comment(REVIEW_COMMENTS[i])
                .isVisible(true).isFlagged(false).build()));
        }
        for (int i = 0; i < 95; i++) {
            Venue v = venues.get(i % venues.size());
            User p = players.get(rand.nextInt(players.size()));
            boolean flagged = rand.nextDouble() > 0.92;
            reviews.add(reviewRepository.save(Review.builder()
                .user(p.getId()).venue(v.getId())
                .rating(2 + rand.nextInt(4))
                .comment(REVIEW_COMMENTS[rand.nextInt(REVIEW_COMMENTS.length)])
                .isVisible(rand.nextDouble() > 0.05)
                .isFlagged(flagged)
                .flaggedBy(flagged ? players.get(rand.nextInt(players.size())).getId() : null)
                .flagReason(flagged ? "Inappropriate language" : "")
                .build()));
        }
        log.info("Created {} reviews", reviews.size());

        // Notifications
        int totalNotifs = 0;
        totalNotifs += seedNotifs(player1, new String[][]{
            {"booking_confirmed", "Booking Confirmed", "Your booking has been confirmed.", "false"},
            {"payment_success", "Payment Successful", "Payment completed.", "false"},
            {"reminder", "Upcoming Booking Tomorrow", "Don't forget your racket!", "false"},
            {"booking_cancelled", "Booking Cancelled", "Refund will be processed.", "true"},
            {"split_payment_request", "Split Payment Invite", "You were invited to split a booking.", "false"},
            {"review_response", "Review Appreciated", "The owner thanked you for your review.", "true"},
            {"system", "New Venues Added", "3 new venues in your city this week.", "true"},
            {"booking_confirmed", "Recurring Booking Set", "Weekly booking confirmed.", "true"},
            {"payment_success", "Wallet Topped Up", "Your wallet has been topped up.", "false"},
            {"slot_available", "Slot Now Available!", "A slot matching your interest is available.", "false"},
            {"reminder", "Rate Your Experience", "Leave a review to help other players.", "true"},
            {"system", "Welcome to CourtSync!", "Thanks for joining CourtSync!", "true"},
        });
        totalNotifs += seedNotifs(owners.get(0), new String[][]{
            {"booking_confirmed", "New Booking!", "A new booking was made.", "false"},
            {"payment_success", "Payment Received", "Payment received for your venue.", "true"},
            {"review_response", "New Review", "A new 5-star review was posted.", "false"},
            {"booking_cancelled", "Booking Cancelled", "A booking was cancelled.", "true"},
            {"system", "Weekly Report", "Your venue had 23 bookings this week.", "true"},
            {"system", "Payout Processed", "Payout has been transferred.", "true"},
            {"reminder", "Maintenance Due", "Court C is due for maintenance.", "false"},
            {"booking_confirmed", "New Booking!", "Another booking was made.", "false"}
        });
        totalNotifs += seedNotifs(admin, new String[][]{
            {"system", "Daily Report", "Yesterday stats summary.", "false"},
            {"system", "Flagged Review", "A review was flagged. Please moderate.", "false"},
            {"system", "New Venue Registered", "Pending verification.", "true"},
            {"system", "High Traffic Alert", "Weekend traffic is above normal.", "true"},
            {"system", "User Complaint", "Ticket #1042 created.", "false"},
            {"system", "Platform Update", "v1.2.0 deployed.", "true"}
        });
        for (int i = 0; i < 40; i++) {
            User p = players.get(3 + rand.nextInt(players.size() - 3));
            String[] types = {"booking_confirmed", "payment_success", "reminder", "system"};
            String t = types[rand.nextInt(types.length)];
            notificationRepository.save(Notification.builder()
                .user(p.getId()).type(t)
                .title(t.equals("booking_confirmed") ? "Booking Confirmed"
                    : t.equals("payment_success") ? "Payment Successful"
                    : t.equals("reminder") ? "Upcoming Booking" : "Welcome!")
                .message("Hi " + p.getName() + ", " + t.replace("_", " ") + " notification.")
                .isRead(rand.nextDouble() > 0.4)
                .build());
            totalNotifs++;
        }
        log.info("Created {} notifications", totalNotifs);

        // Mock emails
        int emailCount = 0;
        for (User u : new User[]{admin, owners.get(0), owners.get(1), player1, player2, player3}) {
            mockEmailRepository.save(MockEmail.builder()
                .to(u.getEmail()).subject("Welcome to CourtSync!")
                .body("Hi " + u.getName() + ", welcome to CourtSync!")
                .type("welcome").build());
            emailCount++;
        }
        for (int i = 0; i < 5 && i < bookings.size(); i++) {
            Booking b = bookings.get(i);
            Venue v = venues.stream().filter(x -> x.getId().equals(b.getVenue())).findFirst().orElse(null);
            mockEmailRepository.save(MockEmail.builder()
                .to(player1.getEmail())
                .subject("Booking Confirmed - " + (v != null ? v.getName() : "Venue"))
                .body("Your booking is confirmed.")
                .type("booking_confirmation")
                .metadata(Map.of("bookingId", b.getId()))
                .build());
            emailCount++;
        }
        log.info("Created {} mock emails", emailCount);

        // Holidays
        int year = LocalDate.now().getYear();
        holidayRepository.saveAll(List.of(
            Holiday.builder().name("Republic Day").date(year + "-01-26").multiplier(2.5).build(),
            Holiday.builder().name("Holi").date(year + "-03-14").multiplier(2.5).build(),
            Holiday.builder().name("Independence Day").date(year + "-08-15").multiplier(2.5).build(),
            Holiday.builder().name("Gandhi Jayanti").date(year + "-10-02").multiplier(2.0).build(),
            Holiday.builder().name("Diwali").date(year + "-10-31").multiplier(2.5).build(),
            Holiday.builder().name("Christmas").date(year + "-12-25").multiplier(2.5).build()
        ));
        log.info("Created 6 holidays ({})", year);

        log.info("========================================");
        log.info("SEED COMPLETE");
        log.info("  Admin:  admin@courtsync.com   / admin123");
        log.info("  Owner:  owner1@courtsync.com  / owner123");
        log.info("  Player: player1@courtsync.com / player123");
        log.info("========================================");
    }

    private Booking makeBooking(User user, Slot slot, String forcedStatus) {
        LocalDate bookingDate = LocalDate.parse(slot.getDate());
        boolean isPast = bookingDate.isBefore(LocalDate.now());
        String status = forcedStatus != null
            ? forcedStatus
            : (isPast
                ? pick(new String[]{"completed", "completed", "cancelled"})
                : pick(new String[]{"confirmed", "confirmed", "pending"}));

        return bookingRepository.save(Booking.builder()
            .user(user.getId())
            .venue(slot.getVenue())
            .court(slot.getCourt())
            .slot(slot.getId())
            .status(status)
            .totalAmount(slot.getPrice())
            .paymentStatus("cancelled".equals(status) ? "refunded" : "paid")
            .bookingDate(slot.getDate())
            .startTime(slot.getStartTime())
            .endTime(slot.getEndTime())
            .refundAmount("cancelled".equals(status) ? slot.getPrice() : 0.0)
            .refundPercentage("cancelled".equals(status) ? 100.0 : 0.0)
            .build());
    }

    private int seedNotifs(User user, String[][] rows) {
        for (String[] r : rows) {
            notificationRepository.save(Notification.builder()
                .user(user.getId()).type(r[0]).title(r[1]).message(r[2])
                .isRead(Boolean.parseBoolean(r[3]))
                .build());
        }
        return rows.length;
    }

    private List<String> randomAmenities() {
        List<String> pool = new ArrayList<>(Arrays.asList(AMENITIES));
        Collections.shuffle(pool, rand);
        int n = 5 + rand.nextInt(5);
        return new ArrayList<>(pool.subList(0, n));
    }

    private String pick(String[] arr) {
        return arr[rand.nextInt(arr.length)];
    }

    private String randomAlpha(int len) {
        StringBuilder sb = new StringBuilder();
        String chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        for (int i = 0; i < len; i++) sb.append(chars.charAt(rand.nextInt(chars.length())));
        return sb.toString();
    }
}
