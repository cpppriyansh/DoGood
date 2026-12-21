package com.dogood.ngo.payments;

import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Component
public class PaymentEvents {
    private final ObjectMapper mapper;
    private final Validator validator;
    private final JdbcClient db;

    public PaymentEvents(ObjectMapper mapper, Validator validator, JdbcClient db) {
        this.mapper = mapper;
        this.validator = validator;
        this.db = db;
    }

    public record Payment(@NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{1,100}") String paymentId,
                          @Positive long ngoId, @Positive long amountPaise) {}

    @KafkaListener(topics = "dogood.payment.confirmed", autoStartup = "${dogood.payments.enabled:false}")
    @Transactional
    public void recordPayment(String message) {
        Payment payment = mapper.readValue(message, Payment.class);
        if (payment == null || !validator.validate(payment).isEmpty()) {
            throw new IllegalArgumentException("Invalid confirmed payment event");
        }
        db.sql("""
                INSERT INTO confirmed_payments (payment_id, ngo_id, amount_paise) VALUES (?, ?, ?)
                ON DUPLICATE KEY UPDATE payment_id = payment_id
                """).params(payment.paymentId(), payment.ngoId(), payment.amountPaise()).update();
        Payment saved = db.sql("""
                SELECT payment_id, ngo_id, amount_paise FROM confirmed_payments WHERE payment_id = ? FOR UPDATE
                """).param(payment.paymentId()).query(Payment.class).single();
        if (!saved.equals(payment)) {
            throw new IllegalStateException("Conflicting payment confirmation");
        }
    }
}
