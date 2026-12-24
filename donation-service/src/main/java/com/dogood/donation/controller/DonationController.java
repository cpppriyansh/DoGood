
package com.dogood.donation.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.dogood.donation.dto.CreateDonationRequest;
import com.dogood.donation.dto.CreateItemDonationRequest;
import com.dogood.donation.dto.CreatePaymentRequest;
import com.dogood.donation.dto.DonationItemResponse;
import com.dogood.donation.dto.DonationResponse;
import com.dogood.donation.dto.DonationStatusHistoryResponse;
import com.dogood.donation.dto.PaymentResponse;
import com.dogood.donation.entity.Donation;
import com.dogood.donation.entity.DonationStatusHistory;
import com.dogood.donation.service.DonationService;

@RestController
@RequestMapping("/donations")
public class DonationController {

    private final DonationService donationService;

    // Constructor Injection
    public DonationController(DonationService donationService) {
        this.donationService = donationService;
    }

    // 1. Create Donation
    @PostMapping
    public ResponseEntity<DonationResponse> createDonation(
            @Valid @RequestBody CreateDonationRequest request) {

        DonationResponse response =
                donationService.createDonation(request);

        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    // 2. Get All Donations
    @GetMapping
    public ResponseEntity<List<DonationResponse>> getAllDonations() {

        return ResponseEntity.ok(
                donationService.getAllDonations());
    }

    // 3. Get Donation by ID
    @GetMapping("/{id}")
    public ResponseEntity<DonationResponse> getDonationById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                donationService.getDonationById(id));
    }

    // 4. Get Donations by Donor ID
    @GetMapping("/donor/{donorId}")
    public ResponseEntity<List<DonationResponse>> getDonationsByDonorId(
            @PathVariable Long donorId) {

        return ResponseEntity.ok(
                donationService.getDonationsByDonorId(donorId));
    }

    // 5. Get Donations by NGO ID
    @GetMapping("/ngo/{ngoId}")
    public ResponseEntity<List<DonationResponse>> getDonationsByNgoId(
            @PathVariable Long ngoId) {

        return ResponseEntity.ok(
                donationService.getDonationsByNgoId(ngoId));
    }

    // 6. Update Donation
    @PutMapping("/{id}")
    public ResponseEntity<Donation> updateDonation(
            @PathVariable Long id,
            @RequestBody Donation donation) {

        Donation updatedDonation =
                donationService.updateDonation(id, donation);

        return ResponseEntity.ok(updatedDonation);
    }

    // 7. Cancel Donation
    @PutMapping("/{id}/cancel")
    public ResponseEntity<String> cancelDonation(
            @PathVariable Long id) {

        donationService.cancelDonation(id);

        return ResponseEntity.ok(
                "Donation cancelled successfully");
    }
    
    @PostMapping("/item")
    public ResponseEntity<DonationResponse> createItemDonation(
            @Valid @RequestBody CreateItemDonationRequest request) {

        DonationResponse response =
                donationService.createItemDonation(request);

        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
    
    @GetMapping("/{id}/items")
    public ResponseEntity<List<DonationItemResponse>> getDonationItems(
            @PathVariable Long id) {

        List<DonationItemResponse> items =
                donationService.getDonationItems(id);

        return ResponseEntity.ok(items);
    }
    
    @PutMapping("/{id}/accept")
    public ResponseEntity<DonationResponse> acceptDonation(
            @PathVariable Long id) {

        DonationResponse response =
                donationService.acceptDonation(id);

        return ResponseEntity.ok(response);
    }
    
    @PutMapping("/{id}/decline")
    public ResponseEntity<DonationResponse> declineDonation(
            @PathVariable Long id) {

        DonationResponse response =
                donationService.declineDonation(id);

        return ResponseEntity.ok(response);
    }
    
    @PutMapping("/{id}/receive")
    public ResponseEntity<DonationResponse> markDonationAsReceived(
            @PathVariable Long id) {

        DonationResponse response =
                donationService.markDonationAsReceived(id);

        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/{id}/history")
    public ResponseEntity<List<DonationStatusHistoryResponse>> getDonationStatusHistory(
            @PathVariable Long id) {

        List<DonationStatusHistoryResponse> history =
                donationService.getDonationStatusHistory(id);

        return ResponseEntity.ok(history);
    }
    
    @PostMapping("/payments")
    public ResponseEntity<PaymentResponse> createPayment(
            @Valid @RequestBody CreatePaymentRequest request) {

        PaymentResponse response =
                donationService.createPayment(request);

        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
    
    @GetMapping("/{donationId}/payment")
    public ResponseEntity<PaymentResponse> getPaymentByDonationId(
            @PathVariable Long donationId) {

        PaymentResponse response =
                donationService.getPaymentByDonationId(donationId);

        return ResponseEntity.ok(response);
    }
    
    @PutMapping("/payments/{paymentId}/status")
    public ResponseEntity<PaymentResponse> updatePaymentStatus(
            @PathVariable Long paymentId,
            @RequestParam String status) {

        PaymentResponse response =
                donationService.updatePaymentStatus(paymentId, status);

        return ResponseEntity.ok(response);
    }
}
