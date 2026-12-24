package com.dogood.donation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.dogood.donation.enums.DonationType;
import com.dogood.donation.enums.DonationStatus;

public class DonationResponse {

    private Long donationId;
    private Long donorId;
    private Long ngoId;
    private DonationType donationType;
    private BigDecimal amount;
    private DonationStatus status;
    private LocalDateTime createdAt;
    // Generate getters and setters
	public Long getDonationId() {
		return donationId;
	}
	public void setDonationId(Long donationId) {
		this.donationId = donationId;
	}
	public Long getDonorId() {
		return donorId;
	}
	public void setDonorId(Long donorId) {
		this.donorId = donorId;
	}
	public Long getNgoId() {
		return ngoId;
	}
	public void setNgoId(Long ngoId) {
		this.ngoId = ngoId;
	}
	public DonationType getDonationType() {
		return donationType;
	}
	public void setDonationType(DonationType donationType) {
		this.donationType = donationType;
	}
	public BigDecimal getAmount() {
		return amount;
	}
	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}
	public DonationStatus getStatus() {
		return status;
	}
	public void setStatus(DonationStatus status) {
		this.status = status;
	}
	public LocalDateTime getCreatedAt() {
		return createdAt;
	}
	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}


    
}