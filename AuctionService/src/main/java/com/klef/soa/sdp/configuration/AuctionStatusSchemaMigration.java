package com.klef.soa.sdp.configuration;

import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * Hibernate's update mode does not reliably refresh PostgreSQL enum check
 * constraints when an enum gains a value. Keep the persisted auction statuses
 * aligned with AuctionStatus so a CLOSED auction can transition to PAID.
 */
@Component
@RequiredArgsConstructor
public class AuctionStatusSchemaMigration implements ApplicationRunner {

    private static final String POSTGRES_MIGRATION = """
            DO $$
            DECLARE
                auction_table regclass := to_regclass(format('%I.%I', current_schema(), 'auction_table'));
                status_constraint record;
            BEGIN
                IF auction_table IS NULL THEN
                    RETURN;
                END IF;

                FOR status_constraint IN
                    SELECT conname
                    FROM pg_constraint
                    WHERE conrelid = auction_table
                      AND contype = 'c'
                      AND pg_get_constraintdef(oid) ILIKE '%status%'
                LOOP
                    EXECUTE format('ALTER TABLE %s DROP CONSTRAINT %I', auction_table, status_constraint.conname);
                END LOOP;

                EXECUTE format(
                    'ALTER TABLE %s ADD CONSTRAINT auction_table_status_check '
                    || 'CHECK (status IN (''SCHEDULED'', ''ACTIVE'', ''CLOSED'', ''UNSOLD'', ''CANCELLED'', ''PAID''))',
                    auction_table
                );
            END $$
            """;

    private final JdbcTemplate jdbcTemplate;
    private final DataSource dataSource;

    @Override
    public void run(ApplicationArguments args) throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            if (!"PostgreSQL".equalsIgnoreCase(connection.getMetaData().getDatabaseProductName())) {
                return;
            }
        }
        jdbcTemplate.execute(POSTGRES_MIGRATION);
    }
}
