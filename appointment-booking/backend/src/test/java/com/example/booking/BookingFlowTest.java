package com.example.booking;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.booking.entity.*;
import com.example.booking.service.AuthService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/** End-to-end API test: real HTTP, real security, in-memory database. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class BookingFlowTest {
    @Autowired AuthService auth;
    @Autowired ObjectMapper json;
    @LocalServerPort int port;

    String admin, provider, alice, bob;
    long serviceId, providerId;
    final LocalDate day = LocalDate.now(ZoneId.of("Asia/Kolkata")).plusDays(7);

    record Res(int status, JsonNode body) {}

    Res call(String method, String path, String token, Object body) {
        try {
            var b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                    .header("Content-Type", "application/json")
                    .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
            if (token != null) b.header("Authorization", "Bearer " + token);
            var r = HttpClient.newHttpClient().send(b.build(), HttpResponse.BodyHandlers.ofString());
            return new Res(r.statusCode(), r.body().isEmpty() ? null : json.readTree(r.body()));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    String login(String email) {
        return call("POST", "/api/auth/login", null,
                Map.of("email", email, "password", "Password@123")).body().get("token").asText();
    }

    @BeforeAll
    void setUp() {
        auth.createUser("Admin", "admin@test.com", "Password@123", Role.ADMIN);
        auth.createUser("Alice", "alice@test.com", "Password@123", Role.CUSTOMER);
        auth.createUser("Bob", "bob@test.com", "Password@123", Role.CUSTOMER);
        admin = login("admin@test.com");
        alice = login("alice@test.com");
        bob = login("bob@test.com");

        serviceId = call("POST", "/api/services", admin, Map.of("name", "Consultation",
                "description", "General", "durationMinutes", 30, "price", 500)).body().get("id").asLong();
        providerId = call("POST", "/api/providers", admin, Map.of("name", "Dr Rao", "email", "rao@test.com",
                "password", "Password@123", "title", "Physician", "serviceIds", List.of(serviceId)))
                .body().get("id").asLong();
        provider = login("rao@test.com");

        var schedule = Map.of(
                "workingHours", List.of(Map.of("dayOfWeek", day.getDayOfWeek(), "startTime", "09:00", "endTime", "12:00")),
                "breaks", List.of(Map.of("dayOfWeek", day.getDayOfWeek(), "startTime", "10:00", "endTime", "10:30")),
                "unavailableDates", List.of());
        assertEquals(200, call("PUT", "/api/providers/" + providerId + "/availability", provider, schedule).status());
    }

    JsonNode slots() {
        return call("GET", "/api/availability?providerId=" + providerId + "&serviceId=" + serviceId
                + "&date=" + day, null, null).body();
    }

    Map<String, Object> booking(String start) {
        return Map.of("providerId", providerId, "serviceId", serviceId, "start", start);
    }

    @Test
    void fullLifecycle() throws Exception {
        assertEquals(5, slots().size(), "6 half hours minus 1 break");
        String start = slots().get(0).get("start").asText();

        // two customers request the same slot at the same moment: exactly one wins
        var pool = Executors.newFixedThreadPool(2);
        var gate = new CountDownLatch(1);
        List<Future<Res>> results = new ArrayList<>();
        for (String token : List.of(alice, bob)) {
            results.add(pool.submit(() -> { gate.await(); return call("POST", "/api/bookings", token, booking(start)); }));
        }
        gate.countDown();
        Res a = results.get(0).get(), b = results.get(1).get();
        pool.shutdown();
        assertEquals(Set.of(201, 409), Set.of(a.status(), b.status()));

        String winner = a.status() == 201 ? alice : bob;
        String loser = a.status() == 201 ? bob : alice;
        long id = (a.status() == 201 ? a : b).body().get("id").asLong();
        String path = "/api/bookings/" + id;

        // privacy: another customer can neither read nor change it
        assertEquals(404, call("GET", path, loser, null).status());
        assertEquals(404, call("PATCH", path + "/status", loser, Map.of("status", "CANCELLED")).status());
        assertEquals(403, call("PATCH", path + "/status", winner, Map.of("status", "CONFIRMED")).status());

        assertEquals(201, call("POST", "/api/waitlist", loser, booking(start)).status());
        assertEquals(200, call("PATCH", path + "/status", provider, Map.of("status", "CONFIRMED")).status());
        assertEquals(409, call("PATCH", path + "/status", provider, Map.of("status", "COMPLETED")).status(),
                "cannot complete a future appointment");

        String second = slots().get(1).get("start").asText();
        assertEquals("PENDING", call("PUT", path + "/reschedule", winner, Map.of("start", second))
                .body().get("status").asText());
        assertTrue(slots().get(0).get("available").asBoolean(), "old slot is free again");
        assertTrue(call("GET", "/api/me/waitlist", loser, null).body().get(0).get("slotOpen").asBoolean());

        assertEquals(200, call("PATCH", path + "/status", winner, Map.of("status", "CANCELLED")).status());
        assertTrue(slots().get(1).get("available").asBoolean());
        assertEquals(1, call("GET", "/api/me/bookings?scope=upcoming", winner, null).body().size());
        assertEquals(200, call("GET", "/api/reports/utilization?from=" + day + "&to=" + day, admin, null).status());
        assertEquals(403, call("GET", "/api/reports/utilization?from=" + day + "&to=" + day, alice, null).status());
        assertEquals(401, call("GET", "/api/me/bookings", null, null).status());
    }
}
