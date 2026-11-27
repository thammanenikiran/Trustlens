package com.trustlens.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI trustLensOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("TrustLens Backend API")
                        .version("1.0.0")
                        .description("TrustLens – AI-Powered Multimodal Digital Content Authentication and Provenance Verification System.\n\n" +
                                "Research Concept: Provenance Not Detection.\n" +
                                "Tagline: Trace the Origin. Verify the Evidence. Establish Trust.")
                        .contact(new Contact()
                                .name("TrustLens Engineering Team")
                                .email("engineering@trustlens.internal"))
                        .license(new License()
                                .name("Commercial Proprietary")
                                .url("https://trustlens.internal/license")))
                .components(new Components()
                        .addSecuritySchemes("CookieAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.COOKIE)
                                .name("TRUSTLENS_SESSION")
                                .description("HttpOnly Session Cookie authentication."))
                        .addSecuritySchemes("CsrfToken", new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("X-XSRF-TOKEN")
                                .description("CSRF Protection Token (obtained from XSRF-TOKEN cookie or GET /api/v1/auth/csrf).")))
                .addSecurityItem(new SecurityRequirement()
                        .addList("CookieAuth")
                        .addList("CsrfToken"));
    }
}
