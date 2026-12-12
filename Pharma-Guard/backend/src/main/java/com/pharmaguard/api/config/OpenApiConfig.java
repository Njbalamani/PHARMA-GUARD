package com.pharmaguard.api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI pharmaGuardOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("PharmaGuard AI API")
                        .version("1.0.0")
                        .description("""
                                Pharmacovigilance, drug intelligence and batch traceability API.
                                AI endpoints are decision-support only and never confirmed medical conclusions.
                                Demonstration data is synthetic and not clinical evidence.
                                """)
                        .license(new License().name("Proprietary - demo")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
