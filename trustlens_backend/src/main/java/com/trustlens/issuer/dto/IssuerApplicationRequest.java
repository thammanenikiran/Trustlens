package com.trustlens.issuer.dto;

import com.trustlens.organization.entity.OrganizationType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record IssuerApplicationRequest(
        @NotBlank(message = "Organization name is required")
        String organizationName,

        @NotNull(message = "Organization type is required")
        OrganizationType organizationType,

        @NotBlank(message = "Official organization email is required")
        @Email(message = "Invalid official email format")
        String officialEmail,

        String website,

        @NotBlank(message = "Registration identifier (e.g. tax/accreditation ID) is required")
        String registrationIdentifier,

        String contactPhone,
        String address,
        String supportingDocsMeta
) {}
