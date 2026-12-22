package com.dogood.donation.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.dogood.donation.entity.DonationStatusHistory;

@Repository
public interface DonationStatusHistoryRepository
        extends JpaRepository<DonationStatusHistory, Long> {

    List<DonationStatusHistory> findByDonationDonationIdOrderByChangedAtDesc(
            Long donationId);

}