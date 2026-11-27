package com.trustlens.organization.repository;

import com.trustlens.organization.entity.Organization;
import com.trustlens.organization.entity.OrganizationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OrganizationRepository extends JpaRepository<Organization, String> {
    Optional<Organization> findByOfficialEmailIgnoreCase(String email);
    Optional<Organization> findByRegistrationIdentifier(String registrationIdentifier);
    boolean existsByRegistrationIdentifier(String registrationIdentifier);
    Page<Organization> findByStatus(OrganizationStatus status, Pageable pageable);
}
