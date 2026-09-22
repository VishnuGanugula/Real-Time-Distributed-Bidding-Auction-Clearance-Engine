package com.klef.soa.sdp.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI biddingServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Bidding Service API")
                        .description("REST API for managing bids in the Online Auction System")
                        .version("1.0"));
    }
}

