package com.dogood.ngo.verification;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "ngos")
public class Ngo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long ngoId;
    private String name;
    private String registrationNumber;
    private String description;
    private String contactEmail;
    private String phone;
    private String street;
    private String city;
    private String state;
    private String pincode;
    @Column(precision = 9, scale = 6)
    private BigDecimal latitude;
    @Column(precision = 9, scale = 6)
    private BigDecimal longitude;
    private long representativeId;
    @Enumerated(EnumType.STRING)
    private VerificationStatus status = VerificationStatus.PENDING;
    private Long reviewedBy;
    private Instant reviewedAt;

    protected Ngo() {
    }

    Ngo(NgoSubmission submission, long representativeId) {
        this.representativeId = representativeId;
        name = submission.name().strip();
        registrationNumber = submission.registrationNumber().strip();
        description = submission.description().strip();
        contactEmail = submission.contactEmail();
        phone = submission.phone().strip();
        street = submission.street().strip();
        city = submission.city().strip();
        state = submission.state().strip();
        pincode = submission.pincode().strip();
        latitude = submission.latitude();
        longitude = submission.longitude();
    }

    public record Profile(Long ngoId, String name, String description, String contactEmail, String phone,
                          String street, String city, String state, String pincode,
                          BigDecimal latitude, BigDecimal longitude) {}

    public record Application(Profile ngo, String registrationNumber, long representativeId,
                              VerificationStatus status, Long reviewedBy, Instant reviewedAt) {}

    Profile profile() {
        return new Profile(ngoId, name, description, contactEmail, phone, street, city,
                state, pincode, latitude, longitude);
    }

    Application application() {
        return new Application(profile(), registrationNumber, representativeId, status, reviewedBy, reviewedAt);
    }

    public boolean belongsTo(long userId) {
        return representativeId == userId;
    }

    public boolean isVerified() {
        return status == VerificationStatus.VERIFIED;
    }

    boolean isPending() {
        return status == VerificationStatus.PENDING;
    }

    void review(VerificationStatus decision, long adminId) {
        status = decision;
        reviewedAt = Instant.now();
        reviewedBy = adminId;
    }
}
