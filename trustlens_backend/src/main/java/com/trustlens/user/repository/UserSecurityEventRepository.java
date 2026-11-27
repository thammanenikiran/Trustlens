package com.trustlens.user.repository;

import com.trustlens.user.entity.UserSecurityEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserSecurityEventRepository extends JpaRepository<UserSecurityEvent, String> {
    Page<UserSecurityEvent> findByUserIdOrderByCreatedAtDesc(String userId, Pageable pageable);
    List<UserSecurityEvent> findTop10ByUserIdOrderByCreatedAtDesc(String userId);
}
