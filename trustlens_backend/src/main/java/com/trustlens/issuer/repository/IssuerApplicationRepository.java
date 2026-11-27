package com.trustlens.issuer.repository;

import com.trustlens.issuer.entity.IssuerApplication;
import com.trustlens.issuer.entity.IssuerApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IssuerApplicationRepository extends JpaRepository<IssuerApplication, String> {
    List<IssuerApplication> findByApplicantIdOrderByCreatedAtDesc(String applicantId);
    Page<IssuerApplication> findByStatus(IssuerApplicationStatus status, Pageable pageable);
    long countByStatus(IssuerApplicationStatus status);
}
