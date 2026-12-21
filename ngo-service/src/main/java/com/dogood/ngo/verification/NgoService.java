package com.dogood.ngo.verification;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.springframework.http.HttpStatus.*;

@Service
public class NgoService {
    private final NgoRepository ngos;

    public NgoService(NgoRepository ngos) {
        this.ngos = ngos;
    }

    public Ngo.Application submit(NgoSubmission request, long representativeId) {
        try {
            return ngos.save(new Ngo(request, representativeId)).application();
        } catch (DataIntegrityViolationException duplicate) {
            throw new ResponseStatusException(CONFLICT, "Registration number already submitted", duplicate);
        }
    }

    public List<Ngo.Application> applications(VerificationStatus status) {
        return ngos.findByStatusOrderByNgoIdAsc(status).stream().map(Ngo::application).toList();
    }

    @Transactional
    public Ngo.Application review(long ngoId, VerificationStatus decision, long adminId) {
        if (decision == VerificationStatus.PENDING) {
            throw new ResponseStatusException(BAD_REQUEST, "Choose VERIFIED or REJECTED");
        }
        Ngo ngo = ngos.findForUpdateByNgoId(ngoId).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        if (!ngo.isPending()) {
            throw new ResponseStatusException(CONFLICT, "Submission already reviewed");
        }
        ngo.review(decision, adminId);
        return ngo.application();
    }

    public List<Ngo.Profile> directory() {
        return ngos.findByStatusOrderByNgoIdAsc(VerificationStatus.VERIFIED).stream().map(Ngo::profile).toList();
    }

    public Ngo verified(long ngoId) {
        return ngos.findById(ngoId).filter(Ngo::isVerified)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    public void requireOwner(long ngoId, long userId) {
        if (!verified(ngoId).belongsTo(userId)) {
            throw new ResponseStatusException(FORBIDDEN);
        }
    }
}
