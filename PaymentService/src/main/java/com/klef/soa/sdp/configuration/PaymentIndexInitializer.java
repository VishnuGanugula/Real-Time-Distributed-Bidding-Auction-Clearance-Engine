package com.klef.soa.sdp.configuration;

import java.sql.Connection;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * Ensures PostgreSQL enforces a partial unique index preventing concurrent active payments
 * for the same auction while still allowing retries after FAILED or REFUNDED attempts.
 */
@Component
@RequiredArgsConstructor
public class PaymentIndexInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PaymentIndexInitializer.class);

    private static final String PARTIAL_UNIQUE_INDEX_SQL = """
            CREATE UNIQUE INDEX IF NOT EXISTS uq_active_payment_per_auction
            ON payments_table (auction_id)
            WHERE status IN ('PENDING', 'COMPLETED')
            """;

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        try (Connection connection = dataSource.getConnection()) {
            String productName = connection.getMetaData().getDatabaseProductName();
            if (productName != null && productName.toLowerCase().contains("postgresql")) {
                jdbcTemplate.execute(PARTIAL_UNIQUE_INDEX_SQL);
                log.info("Verified partial unique index uq_active_payment_per_auction on payments_table");
            }
        } catch (Exception ex) {
            log.warn("Could not initialize partial unique index uq_active_payment_per_auction: {}", ex.getMessage());
        }
    }
}
