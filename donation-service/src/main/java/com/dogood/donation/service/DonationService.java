package com.dogood.donation.service;

import java.util.List;

import com.dogood.donation.dto.CreateDonationRequest;
import com.dogood.donation.dto.CreateItemDonationRequest;
import com.dogood.donation.dto.CreatePaymentRequest;
import com.dogood.donation.dto.DonationItemResponse;
import com.dogood.donation.dto.DonationResponse;
import com.dogood.donation.dto.DonationStatusHistoryResponse;
import com.dogood.donation.dto.PaymentResponse;
//import com.dogood.donation.dto.PaymentVerificationRequest;
import com.dogood.donation.entity.Donation;


public interface DonationService {

	DonationResponse createDonation(CreateDonationRequest request);

    List<DonationResponse> getAllDonations();

    DonationResponse getDonationById(Long donationId);

    List<DonationResponse> getDonationsByDonorId(Long donorId);

    List<DonationResponse> getDonationsByNgoId(Long ngoId);

    Donation updateDonation(Long donationId, Donation donation);

    void cancelDonation(Long donationId);
    
    DonationResponse createItemDonation(CreateItemDonationRequest request);
    List<DonationItemResponse> getDonationItems(Long donationId);
    DonationResponse acceptDonation(Long donationId);
    DonationResponse declineDonation(Long donationId);
    DonationResponse markDonationAsReceived(Long donationId);
    
    List<DonationStatusHistoryResponse> getDonationStatusHistory(Long donationId);
    
    PaymentResponse createPayment(CreatePaymentRequest request);

    PaymentResponse getPaymentByDonationId(Long donationId);
    
   // PaymentResponse verifyPayment(PaymentVerificationRequest request);
    PaymentResponse updatePaymentStatus(Long paymentId, String status);
}