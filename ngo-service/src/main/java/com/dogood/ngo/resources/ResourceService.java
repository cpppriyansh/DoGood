package com.dogood.ngo.resources;

import com.dogood.ngo.verification.NgoService;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

import static org.springframework.http.HttpStatus.*;

@Service
public class ResourceService {
    private final JdbcClient db;
    private final NgoService ngos;

    public ResourceService(JdbcClient db, NgoService ngos) {
        this.db = db;
        this.ngos = ngos;
    }

    public record Request(long requestId, String item, String unit, String urgency, int quantity,
                          int reserved, int received, int available, Instant expiresAt) {}
    private record Allocation(int quantity, Integer actualQuantity) {}

    private static final String REQUEST_FIELDS = """
            SELECT request_id, item, unit, urgency, quantity, reserved, received,
                   quantity - reserved - received AS available, expires_at FROM resource_requests
            """;

    public List<Request> openRequests(long ngoId) {
        ngos.verified(ngoId);
        return db.sql(REQUEST_FIELDS + """
                WHERE ngo_id = ? AND closed = FALSE AND expires_at > CURRENT_TIMESTAMP(6)
                    AND quantity > received + reserved ORDER BY expires_at, request_id
                """).param(ngoId).query(Request.class).list();
    }

    @Transactional
    public Request create(long ngoId, long userId, ResourceController.Need need) {
        ngos.requireOwner(ngoId, userId);
        var keys = new GeneratedKeyHolder();
        db.sql("""
                INSERT INTO resource_requests (ngo_id, item, unit, urgency, quantity, expires_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """).params(ngoId, need.item().strip(), need.unit().strip(), need.urgency().name(),
                        need.quantity(), Timestamp.from(need.expiresAt())).update(keys);
        return db.sql(REQUEST_FIELDS + "WHERE request_id = ?").param(keys.getKey().longValue())
                .query(Request.class).single();
    }

    @Transactional
    public void close(long ngoId, long requestId, long userId) {
        lockRequest(ngoId, requestId, userId);
        db.sql("UPDATE resource_requests SET closed = TRUE WHERE request_id = ?").param(requestId).update();
    }

    // Serialize acceptance and receipts for the same need before checking for a retry.
    private void lockRequest(long ngoId, long requestId, long userId) {
        ngos.requireOwner(ngoId, userId);
        db.sql("SELECT request_id FROM resource_requests WHERE ngo_id = ? AND request_id = ? FOR UPDATE")
                .params(ngoId, requestId).query(Long.class).optional()
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    private java.util.Optional<Allocation> allocation(long requestId, long allocationId) {
        return db.sql("""
                SELECT quantity, actual_quantity FROM reservations
                WHERE request_id = ? AND allocation_id = ? FOR UPDATE
                """).params(requestId, allocationId).query(Allocation.class).optional();
    }

    @Transactional
    public void accept(long ngoId, long requestId, long userId, long allocationId, int quantity) {
        lockRequest(ngoId, requestId, userId);
        var existing = allocation(requestId, allocationId);
        if (existing.isPresent()) {
            if (existing.get().quantity() != quantity) {
                throw new ResponseStatusException(CONFLICT, "Allocation already accepted with a different quantity");
            }
            return;
        }
        int changed = db.sql("""
                UPDATE resource_requests SET reserved = reserved + ?
                WHERE request_id = ? AND closed = FALSE AND expires_at > CURRENT_TIMESTAMP(6)
                    AND quantity - received - reserved >= ?
                """).params(quantity, requestId, quantity).update();
        if (changed == 0) {
            throw new ResponseStatusException(CONFLICT, "Request closed, expired or insufficient capacity");
        }
        db.sql("INSERT INTO reservations (request_id, allocation_id, quantity) VALUES (?, ?, ?)")
                .params(requestId, allocationId, quantity).update();
    }

    @Transactional
    public void receive(long ngoId, long requestId, long userId, long allocationId, int actual) {
        lockRequest(ngoId, requestId, userId);
        var accepted = allocation(requestId, allocationId).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        if (accepted.actualQuantity() != null) {
            if (accepted.actualQuantity() != actual) {
                throw new ResponseStatusException(CONFLICT, "Receipt already recorded");
            }
            return;
        }
        if (actual > accepted.quantity()) {
            throw new ResponseStatusException(CONFLICT, "Receipt exceeds the reservation");
        }
        db.sql("UPDATE reservations SET actual_quantity = ? WHERE request_id = ? AND allocation_id = ?")
                .params(actual, requestId, allocationId).update();
        db.sql("UPDATE resource_requests SET reserved = reserved - ?, received = received + ? WHERE request_id = ?")
                .params(accepted.quantity(), actual, requestId).update();
    }
}
