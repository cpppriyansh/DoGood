
package com.dogood.donation.serviceimplementation;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.dogood.donation.dto.CreateDonationRequest;
import com.dogood.donation.dto.CreateItemDonationRequest;
import com.dogood.donation.dto.CreatePaymentRequest;
import com.dogood.donation.dto.DonationItemResponse;
import com.dogood.donation.dto.DonationResponse;
import com.dogood.donation.dto.DonationStatusHistoryResponse;
import com.dogood.donation.dto.PaymentResponse;
import com.dogood.donation.entity.Donation;
import com.dogood.donation.entity.DonationItem;
import com.dogood.donation.entity.DonationStatusHistory;
import com.dogood.donation.entity.Payment;
import com.dogood.donation.enums.DonationStatus;
import com.dogood.donation.enums.DonationType;
import com.dogood.donation.exception.ResourceNotFoundException;
import com.dogood.donation.repository.DonationItemRepository;
import com.dogood.donation.repository.DonationRepository;
import com.dogood.donation.repository.DonationStatusHistoryRepository;
import com.dogood.donation.repository.PaymentRepository;
import com.dogood.donation.service.DonationService;

import jakarta.transaction.Transactional;

@Service
public class DonationServiceImpl implements DonationService {

    private final DonationRepository donationRepository;
    private final DonationItemRepository donationItemRepository;
    private final DonationStatusHistoryRepository donationStatusHistoryRepository;
    private final PaymentRepository paymentRepository;

    // Constructor Injection
    public DonationServiceImpl(
            DonationRepository donationRepository,
            DonationItemRepository donationItemRepository,
            DonationStatusHistoryRepository donationStatusHistoryRepository,
            PaymentRepository paymentRepository) {

        this.donationRepository = donationRepository;
        this.donationItemRepository = donationItemRepository;
        this.donationStatusHistoryRepository = donationStatusHistoryRepository;
        this.paymentRepository = paymentRepository;
    }

    // Create Donation
    @Override
    public DonationResponse createDonation(CreateDonationRequest request) {

        Donation donation = new Donation();

        donation.setDonorId(request.getDonorId());
        donation.setNgoId(request.getNgoId());
        donation.setDonationType(request.getDonationType());
        donation.setAmount(request.getAmount());

        Donation savedDonation = donationRepository.save(donation);

        return convertToResponse(savedDonation);
    }

    // Convert Entity into DTO
    private DonationResponse convertToResponse(Donation donation) {

        DonationResponse response = new DonationResponse();

        response.setDonationId(donation.getDonationId());
        response.setDonorId(donation.getDonorId());
        response.setNgoId(donation.getNgoId());
        response.setDonationType(donation.getDonationType());
        response.setAmount(donation.getAmount());
        response.setStatus(donation.getStatus());
        response.setCreatedAt(donation.getCreatedAt());

        return response;
    }

    // Find Donation Entity by ID
    private Donation findDonationEntityById(Long donationId) {

        return donationRepository.findById(donationId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Donation not found with ID: " + donationId));
    }
    // Get All Donations
    @Override
    public List<DonationResponse> getAllDonations() {

        return donationRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // Get Donation by ID
    @Override
    public DonationResponse getDonationById(Long donationId) {

        Donation donation = findDonationEntityById(donationId);

        return convertToResponse(donation);
    }

    // Get Donations by Donor ID
    @Override
    public List<DonationResponse> getDonationsByDonorId(Long donorId) {

        return donationRepository.findByDonorId(donorId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // Get Donations by NGO ID
    @Override
    public List<DonationResponse> getDonationsByNgoId(Long ngoId) {

        return donationRepository.findByNgoId(ngoId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // Update Donation
    @Override
    public Donation updateDonation(Long donationId, Donation donation) {

        Donation existingDonation =
                findDonationEntityById(donationId);

        existingDonation.setDonationType(donation.getDonationType());
        existingDonation.setAmount(donation.getAmount());

        return donationRepository.save(existingDonation);
    }

    // Cancel Donation
    @Override
    @Transactional
    public void cancelDonation(Long donationId) {

        // Step 1: Find donation
        Donation donation = findDonationEntityById(donationId);

        // Step 2: Check current status
        if (donation.getStatus() != DonationStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending donations can be cancelled");
        }

        // Step 3: Store old status
        DonationStatus oldStatus = donation.getStatus();

        // Step 4: Update status
        donation.setStatus(DonationStatus.CANCELLED);

        // Step 5: Save donation
        donationRepository.save(donation);

        // Step 6: Save history
        saveStatusHistory(
                donation,
                oldStatus,
                DonationStatus.CANCELLED);
    }
    @Override
    @Transactional
    public DonationResponse createItemDonation(CreateItemDonationRequest request) {

        // Step 1: Create donation
        Donation donation = new Donation();

        donation.setDonorId(request.getDonorId());
        donation.setNgoId(request.getNgoId());
        donation.setDonationType(DonationType.ITEM);

        // Step 2: Save donation
        Donation savedDonation = donationRepository.save(donation);

        // Step 3: Create multiple donation items
        List<DonationItem> items = new ArrayList<>();

        for (CreateItemDonationRequest.ItemRequest itemRequest : request.getItems()) {

            DonationItem item = new DonationItem();

            item.setDonation(savedDonation);
            item.setItemName(itemRequest.getItemName());
            item.setQuantity(itemRequest.getQuantity());
            item.setUnit(itemRequest.getUnit());
            item.setDescription(itemRequest.getDescription());

            items.add(item);
        }

        // Step 4: Save all items
        donationItemRepository.saveAll(items);

        // Step 5: Return donation response
        return convertToResponse(savedDonation);
    }
    
    @Override
    public List<DonationItemResponse> getDonationItems(Long donationId) {

        // Check whether donation exists
        findDonationEntityById(donationId);

        // Fetch all items for this donation
        return donationItemRepository
                .findByDonationDonationId(donationId)
                .stream()
                .map(item -> {

                    DonationItemResponse response = new DonationItemResponse();

                    response.setItemId(item.getItemId());
                    response.setItemName(item.getItemName());
                    response.setQuantity(item.getQuantity());
                    response.setUnit(item.getUnit());
                    response.setDescription(item.getDescription());

                    return response;

                }).toList();
    }
    
    @Override
    @Transactional
    public DonationResponse acceptDonation(Long donationId) {

        Donation donation = findDonationEntityById(donationId);

        if (donation.getStatus() != DonationStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending donations can be accepted");
        }

        // Store old status
        DonationStatus oldStatus = donation.getStatus();

        // Update status
        donation.setStatus(DonationStatus.ACCEPTED);

        // Save donation
        Donation updatedDonation = donationRepository.save(donation);

        // Save status history
        saveStatusHistory(
                donation,
                oldStatus,
                DonationStatus.ACCEPTED);

        return convertToResponse(updatedDonation);
    }
    
    @Override
    @Transactional
    public DonationResponse declineDonation(Long donationId) {

        Donation donation = findDonationEntityById(donationId);

        if (donation.getStatus() != DonationStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending donations can be declined");
        }

        // Store old status
        DonationStatus oldStatus = donation.getStatus();

        // Update status
        donation.setStatus(DonationStatus.DECLINED);

        // Save donation
        Donation updatedDonation = donationRepository.save(donation);

        // Save history
        saveStatusHistory(
                donation,
                oldStatus,
                DonationStatus.DECLINED);

        return convertToResponse(updatedDonation);
    }
    
    @Override
    @Transactional
    public DonationResponse markDonationAsReceived(Long donationId) {

        Donation donation = findDonationEntityById(donationId);

        if (donation.getStatus() != DonationStatus.ACCEPTED) {
            throw new IllegalStateException(
                    "Only accepted donations can be marked as received");
        }

        // Store old status
        DonationStatus oldStatus = donation.getStatus();

        // Update status
        donation.setStatus(DonationStatus.RECEIVED);

        // Save donation
        Donation updatedDonation = donationRepository.save(donation);

        // Save history
        saveStatusHistory(
                donation,
                oldStatus,
                DonationStatus.RECEIVED);

        return convertToResponse(updatedDonation);
    }
    
    private void saveStatusHistory(
            Donation donation,
            DonationStatus oldStatus,
            DonationStatus newStatus) {

        DonationStatusHistory history = new DonationStatusHistory();

        history.setDonation(donation);
        history.setOldStatus(oldStatus.name());
        history.setNewStatus(newStatus.name());

        donationStatusHistoryRepository.save(history);
    }
    
    @Override
    public List<DonationStatusHistoryResponse> getDonationStatusHistory(Long donationId) {

        // Check whether donation exists
        findDonationEntityById(donationId);

        // Fetch history and convert Entity into DTO
        return donationStatusHistoryRepository
                .findByDonationDonationIdOrderByChangedAtDesc(donationId)
                .stream()
                .map(history -> {

                    DonationStatusHistoryResponse response =
                            new DonationStatusHistoryResponse();

                    response.setHistoryId(history.getHistoryId());
                    response.setOldStatus(history.getOldStatus());
                    response.setNewStatus(history.getNewStatus());
                    response.setChangedAt(history.getChangedAt());

                    return response;

                }).toList();
    }
    
    private PaymentResponse convertToPaymentResponse(Payment payment) {

        PaymentResponse response = new PaymentResponse();

        response.setPaymentId(payment.getPaymentId());
        response.setDonationId(payment.getDonation().getDonationId());
        response.setAmount(payment.getAmount());
        response.setRazorpayOrderId(payment.getRazorpayOrderId());
        response.setRazorpayPaymentId(payment.getRazorpayPaymentId());
        response.setPaymentStatus(payment.getPaymentStatus());
        response.setCreatedAt(payment.getCreatedAt());
        response.setPaidAt(payment.getPaidAt());

        return response;
    }
    
    @Override
    @Transactional
    public PaymentResponse createPayment(CreatePaymentRequest request) {

        // Step 1: Find donation
        Donation donation = findDonationEntityById(request.getDonationId());

        // Step 2: Check donation type
        if (donation.getDonationType() != DonationType.MONEY) {
            throw new IllegalStateException(
                    "Payment is allowed only for money donations");
        }

        // Step 3: Check whether payment already exists
        if (paymentRepository.findByDonationDonationId(
                request.getDonationId()).isPresent()) {

            throw new IllegalStateException(
                    "Payment already exists for this donation");
        }

        // Step 4: Create payment
        Payment payment = new Payment();

        payment.setDonation(donation);
        payment.setAmount(request.getAmount());
        payment.setPaymentStatus("PENDING");

        // Step 5: Save payment
        Payment savedPayment = paymentRepository.save(payment);

        // Step 6: Convert Entity into DTO
        return convertToPaymentResponse(savedPayment);
    }
    
    @Override
    public PaymentResponse getPaymentByDonationId(Long donationId) {

        // Step 1: Check whether donation exists
        findDonationEntityById(donationId);

        // Step 2: Find payment
        Payment payment = paymentRepository
                .findByDonationDonationId(donationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment not found for donation ID: " + donationId));

        // Step 3: Convert Entity into DTO
        return convertToPaymentResponse(payment);
    }
    
    @Override
    @Transactional
    public PaymentResponse updatePaymentStatus(Long paymentId, String status) {

        // Step 1: Find payment
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment not found with ID: " + paymentId));

        // Step 2: Validate status
        if (!status.equals("SUCCESS") && !status.equals("FAILED")) {
            throw new IllegalArgumentException(
                    "Payment status must be SUCCESS or FAILED");
        }

        // Step 3: Update payment status
        payment.setPaymentStatus(status);

        // Step 4: If payment succeeds, update paidAt
        if (status.equals("SUCCESS")) {
            payment.setPaidAt(java.time.LocalDateTime.now());
        }

        // Step 5: Save payment
        Payment updatedPayment = paymentRepository.save(payment);

        // Step 6: Return response
        return convertToPaymentResponse(updatedPayment);
    }
}
