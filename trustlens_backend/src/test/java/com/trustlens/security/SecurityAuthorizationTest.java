package com.trustlens.security;

import com.trustlens.asset.entity.AssetStatus;
import com.trustlens.asset.entity.AssetVisibility;
import com.trustlens.asset.entity.DigitalAsset;
import com.trustlens.asset.repository.AssetVersionRepository;
import com.trustlens.asset.repository.DigitalAssetRepository;
import com.trustlens.asset.service.DigitalAssetServiceImpl;
import com.trustlens.exception.AccessDeniedException;
import com.trustlens.storage.DefaultMalwareScanner;
import com.trustlens.storage.FileValidationService;
import com.trustlens.storage.StorageService;
import com.trustlens.user.entity.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SecurityAuthorizationTest {

    @Mock
    private DigitalAssetRepository assetRepository;

    @Mock
    private AssetVersionRepository versionRepository;

    @Mock
    private StorageService storageService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private DigitalAssetServiceImpl assetService;

    @BeforeEach
    void setUp() {
        FileValidationService validationService = new FileValidationService();
        DefaultMalwareScanner malwareScanner = new DefaultMalwareScanner();
        assetService = new DigitalAssetServiceImpl(
                assetRepository,
                versionRepository,
                storageService,
                validationService,
                malwareScanner,
                eventPublisher
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Should prevent Insecure Direct Object Reference (IDOR): User A cannot access User B private asset")
    void shouldPreventIdorCrossUserAccess() {
        User userA = new User();
        userA.setId("user-a-uuid");
        userA.setEmail("usera@trustlens.internal");
        CustomUserDetails userDetailsA = new CustomUserDetails(userA);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(userDetailsA, null, userDetailsA.getAuthorities())
        );

        DigitalAsset assetOwnedByUserB = new DigitalAsset();
        assetOwnedByUserB.setId("asset-b-uuid");
        assetOwnedByUserB.setOwnerId("user-b-uuid");
        assetOwnedByUserB.setVisibility(AssetVisibility.PRIVATE);
        assetOwnedByUserB.setStatus(AssetStatus.ACTIVE);

        when(assetRepository.findByIdAndStatusNot("asset-b-uuid", AssetStatus.DELETED))
                .thenReturn(Optional.of(assetOwnedByUserB));

        assertThrows(AccessDeniedException.class, () -> assetService.getAssetById("asset-b-uuid"));
    }
}
