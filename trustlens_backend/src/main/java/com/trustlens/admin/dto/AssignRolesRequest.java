package com.trustlens.admin.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.Set;

public record AssignRolesRequest(
        Set<String> roleNames
) {}
