package com.trustlens.investigation.repository;

import com.trustlens.investigation.entity.Investigation;
import com.trustlens.investigation.entity.ProcessingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InvestigationRepository extends JpaRepository<Investigation, String> {

    Page<Investigation> findByOwnerIdOrderByCreatedAtDesc(String ownerId, Pageable pageable);

    Optional<Investigation> findByIdAndOwnerId(String id, String ownerId);

    long countByProcessingStatus(ProcessingStatus status);

    @Query("SELECT i FROM Investigation i WHERE " +
           "(:status IS NULL OR i.processingStatus = :status) AND " +
           "(:ownerId IS NULL OR i.ownerId = :ownerId)")
    Page<Investigation> searchInvestigations(
            @Param("status") ProcessingStatus status,
            @Param("ownerId") String ownerId,
            Pageable pageable);
}
