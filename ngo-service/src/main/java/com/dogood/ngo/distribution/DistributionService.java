package com.dogood.ngo.distribution;

import com.dogood.ngo.verification.Ngo;
import com.dogood.ngo.verification.NgoRepository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

import static org.springframework.http.HttpStatus.*;

@Service
public class DistributionService {
    private final JdbcClient db;
    private final NgoRepository ngos;

    public DistributionService(JdbcClient db, NgoRepository ngos) {
        this.db = db;
        this.ngos = ngos;
    }

    public record Record(long recordId, String description, String item, String unit, Integer quantity,
                         Long amountPaise, Instant recordedAt) {}

    public List<Record> records(long ngoId) {
        ngos.findById(ngoId).filter(Ngo::isVerified).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        return db.sql("""
                SELECT d.record_id, d.description, r.item, r.unit, d.quantity, d.amount_paise, d.recorded_at
                FROM distribution_records d LEFT JOIN resource_requests r ON r.request_id = d.request_id
                WHERE d.ngo_id = ? ORDER BY d.record_id
                """).param(ngoId).query(Record.class).list();
    }

    @Transactional
    public void record(long ngoId, long userId, String reference, DistributionController.Report report) {
        if (!report.isValid()) {
            throw new ResponseStatusException(BAD_REQUEST, "Supply one item distribution or one payment utilization");
        }
        var ngo = ngos.findForUpdateByNgoId(ngoId).filter(Ngo::isVerified)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        if (!ngo.belongsTo(userId)) {
            throw new ResponseStatusException(FORBIDDEN);
        }
        var previous = db.sql("""
                SELECT description, request_id, quantity, payment_id, amount_paise FROM distribution_records
                WHERE ngo_id = ? AND reference_id = ? FOR UPDATE
                """).params(ngoId, reference).query(DistributionController.Report.class).optional();
        if (previous.isPresent()) {
            if (!previous.get().equals(report)) {
                throw new ResponseStatusException(CONFLICT, "Record reference already used");
            }
            return;
        }

        int changed;
        if (report.requestId() != null) {
            changed = db.sql("""
                    UPDATE resource_requests SET distributed = distributed + ?
                    WHERE ngo_id = ? AND request_id = ? AND received - distributed >= ?
                    """).params(report.quantity(), ngoId, report.requestId(), report.quantity()).update();
        } else {
            changed = db.sql("""
                    UPDATE confirmed_payments SET used_paise = used_paise + ?
                    WHERE ngo_id = ? AND payment_id = ? AND amount_paise - used_paise >= ?
                    """).params(report.amountPaise(), ngoId, report.paymentId(), report.amountPaise()).update();
        }
        if (changed == 0) {
            throw new ResponseStatusException(CONFLICT, "Insufficient confirmed funds or received items");
        }
        db.sql("""
                INSERT INTO distribution_records
                    (ngo_id, reference_id, description, request_id, quantity, payment_id, amount_paise)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """).params(ngoId, reference, report.description(), report.requestId(), report.quantity(),
                        report.paymentId(), report.amountPaise()).update();
    }
}
