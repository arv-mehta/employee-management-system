package com.force.employee_management.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI buildTrackOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("BuildTrack API")
                        .version("1.0")
                        .description("Construction Workforce & Employee Management System APIs"));
    }
}