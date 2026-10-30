package com.klef.soa.sdp.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI auctionServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Auction Service API")
                        .description("REST API for managing auctions in the Online Auction System")
                        .version("1.0"));
    }
}