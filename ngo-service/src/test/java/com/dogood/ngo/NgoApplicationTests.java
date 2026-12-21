package com.dogood.ngo;

import com.dogood.ngo.payments.PaymentEvents;
import com.dogood.ngo.resources.ResourceController;
import com.dogood.ngo.resources.ResourceService;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/dogood_ngo_test?createDatabaseIfNotExist=true",
        "dogood.payments.enabled=true"
})
@ActiveProfiles("local")
@EmbeddedKafka(partitions = 1, topics = "dogood.payment.confirmed", bootstrapServersProperty = "spring.kafka.bootstrap-servers")
@AutoConfigureMockMvc
class NgoApplicationTests {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired PaymentEvents events;
    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired ResourceService resources;

    private RequestPostProcessor as(long id, String role) {
        return jwt().jwt(token -> token.subject(Long.toString(id)))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private final String submission = """
            {"name":"Community Pantry","registrationNumber":"%s","description":"Food distribution",
             "contactEmail":"test@example.org","phone":"5550100","street":"Park Road","city":"Pune",
             "state":"Maharashtra","pincode":"411001","latitude":18.52,"longitude":73.85,
             "representativeId":9876,"status":"VERIFIED"}
            """.formatted(UUID.randomUUID());

    private long submit() throws Exception {
        String response = mvc.perform(post("/api/ngos").with(as(12, "NGO_REPRESENTATIVE"))
                        .contentType("application/json").content(submission))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.representativeId").value(12))
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.ngo.ngoId")).longValue();
    }

    private void review(long id, String decision, int expected) throws Exception {
        mvc.perform(patch("/api/admin/ngos/{id}/verification", id).with(as(9, "ADMIN"))
                        .contentType("application/json").content("{\"status\":\"" + decision + "\"}"))
                .andExpect(status().is(expected));
    }

    @Test
    @Transactional
    void verifiesRolesAndVisibility() throws Exception {
        mvc.perform(post("/api/ngos").contentType("application/json").content(submission))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/ngos").with(as(1, "DONOR")).contentType("application/json").content(submission))
                .andExpect(status().isForbidden());
        long id = submit();
        mvc.perform(get("/api/ngos/{id}", id)).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/ngos").with(as(12, "NGO_REPRESENTATIVE"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/ngos").with(as(9, "ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$[?(@.ngo.ngoId == " + id + ")]").isNotEmpty());
        review(id, "PENDING", 400);
        review(id, "VERIFIED", 200);
        review(id, "REJECTED", 409);
        mvc.perform(get("/api/ngos/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.representativeId").doesNotExist())
                .andExpect(jsonPath("$.registrationNumber").doesNotExist());
    }

    @Test
    @Transactional
    void rejectedSubmissionsStayPrivate() throws Exception {
        long id = submit();
        review(id, "REJECTED", 200);
        mvc.perform(get("/api/ngos/{id}", id)).andExpect(status().isNotFound());
        mvc.perform(get("/api/ngos")).andExpect(jsonPath("$[?(@.ngoId == " + id + ")]").isEmpty());
    }

    private long openNeed(long ngo) throws Exception {
        review(ngo, "VERIFIED", 200);
        var need = new ResourceController.Need("Rice", "kg", ResourceController.Urgency.HIGH,
                10, Instant.now().plusSeconds(3600));
        return resources.create(ngo, 12, need).requestId();
    }

    @Test
    @Transactional
    void receiptReleasesCapacityAndReportsCannotExceedStock() throws Exception {
        long ngo = submit();
        long need = openNeed(ngo);
        assertThrows(ResponseStatusException.class, () -> resources.accept(ngo, need, 45, 1, 8));
        resources.accept(ngo, need, 12, 1, 8);
        resources.accept(ngo, need, 12, 1, 8);
        assertEquals(2, resources.openRequests(ngo).getFirst().available());
        resources.receive(ngo, need, 12, 1, 5);
        resources.receive(ngo, need, 12, 1, 5);
        assertEquals(5, resources.openRequests(ngo).getFirst().available());
        String report = "{\"description\":\"Meal parcels\",\"requestId\":" + need + ",\"quantity\":5}";
        record(ngo, "first", report, 204);
        record(ngo, "first", report, 204);
        record(ngo, "second", report, 409);
        mvc.perform(get("/api/ngos/{id}/records", ngo)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].quantity").value(5));
        resources.close(ngo, need, 12);
        assertThrows(ResponseStatusException.class, () -> resources.accept(ngo, need, 12, 2, 1));
    }

    private void record(long ngo, String reference, String report, int expected) throws Exception {
        mvc.perform(put("/api/ngos/{id}/records/{ref}", ngo, reference).with(as(12, "NGO_REPRESENTATIVE"))
                .contentType("application/json").content(report)).andExpect(status().is(expected));
    }

    @Test
    @Transactional
    void paymentReplayDoesNotIncreaseAvailableFunds() throws Exception {
        long ngo = submit();
        review(ngo, "VERIFIED", 200);
        String paymentId = UUID.randomUUID().toString();
        String message = """
                {"paymentId":"%s","ngoId":%d,"amountPaise":5000}
                """.formatted(paymentId, ngo);
        String report = """
                {"description":"School supplies","paymentId":"%s","amountPaise":3000}
                """.formatted(paymentId);
        events.recordPayment(message);
        record(ngo, "first", report, 204);
        events.recordPayment(message);
        record(ngo, "second", report, 409);
        mvc.perform(get("/api/ngos/{id}/records", ngo)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].amountPaise").value(3000))
                .andExpect(jsonPath("$[0].paymentId").doesNotExist());
    }

    @Test
    void confirmedPaymentArrivesViaKafka() throws Exception {
        long ngo = submit();
        String paymentId = UUID.randomUUID().toString();
        try {
            review(ngo, "VERIFIED", 200);
            String event = """
                    {"paymentId":"%s","ngoId":%d,"amountPaise":1200}
                    """.formatted(paymentId, ngo);
            kafka.send("dogood.payment.confirmed", paymentId, event).get(15, TimeUnit.SECONDS);
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
            while (System.nanoTime() < deadline) {
                if (db.queryForObject("SELECT COUNT(*) FROM confirmed_payments WHERE payment_id = ? AND ngo_id = ? AND amount_paise = 1200",
                        Integer.class, paymentId, ngo) == 1) {
                    return;
                }
                Thread.sleep(100);
            }
            fail("Timed out waiting for the payment consumer");
        } finally {
            db.update("DELETE FROM confirmed_payments WHERE payment_id = ?", paymentId);
            db.update("DELETE FROM ngos WHERE ngo_id = ?", ngo);
        }
    }

    @Test
    void competingReservationsCannotOverbook() throws Exception {
        long ngo = submit();
        try (var workers = Executors.newFixedThreadPool(2)) {
            long need = openNeed(ngo);
            var start = new CountDownLatch(1);
            var first = workers.submit(() -> reserveWhenReady(start, ngo, need, 1));
            var second = workers.submit(() -> reserveWhenReady(start, ngo, need, 2));
            start.countDown();
            assertNotEquals(first.get(), second.get());
            assertEquals(3, resources.openRequests(ngo).getFirst().available());
            db.update("UPDATE resource_requests SET expires_at = CURRENT_TIMESTAMP - INTERVAL 1 DAY WHERE request_id = ?", need);
            assertTrue(resources.openRequests(ngo).isEmpty());
            assertThrows(ResponseStatusException.class, () -> resources.accept(ngo, need, 12, 3, 1));
        } finally {
            db.update("DELETE FROM reservations WHERE request_id IN (SELECT request_id FROM resource_requests WHERE ngo_id=?)", ngo);
            db.update("DELETE FROM resource_requests WHERE ngo_id = ?", ngo);
            db.update("DELETE FROM ngos WHERE ngo_id = ?", ngo);
        }
    }

    private boolean reserveWhenReady(CountDownLatch start, long ngo, long need, long allocation) throws Exception {
        start.await();
        try {
            resources.accept(ngo, need, 12, allocation, 7);
            return true;
        } catch (ResponseStatusException failure) {
            assertEquals(409, failure.getStatusCode().value());
            return false;
        }
    }
}
