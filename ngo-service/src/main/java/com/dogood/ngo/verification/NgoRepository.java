package com.dogood.ngo.verification;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface NgoRepository extends JpaRepository<Ngo, Long> {
    List<Ngo> findByStatusOrderByNgoIdAsc(VerificationStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Ngo> findForUpdateByNgoId(Long ngoId);
}
