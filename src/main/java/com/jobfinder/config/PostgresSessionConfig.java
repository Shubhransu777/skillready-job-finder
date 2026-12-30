package com.jobfinder.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.session.config.SessionRepositoryCustomizer;
import org.springframework.session.jdbc.JdbcIndexedSessionRepository;

/**
 * Prevents PostgreSQL duplicate-key 500 errors on concurrent requests (e.g. double-clicked
 * form submissions) sharing the same session by making attribute inserts atomic upserts.
 */
@Configuration
@Profile("prod")
public class PostgresSessionConfig {

    @Bean
    public SessionRepositoryCustomizer<JdbcIndexedSessionRepository> postgresUpsertCustomizer() {
        return repository -> repository.setCreateSessionAttributeQuery(
                "INSERT INTO %TABLE_NAME%_ATTRIBUTES (SESSION_PRIMARY_ID, ATTRIBUTE_NAME, ATTRIBUTE_BYTES) "
                        + "VALUES (?, ?, ?) "
                        + "ON CONFLICT (SESSION_PRIMARY_ID, ATTRIBUTE_NAME) "
                        + "DO UPDATE SET ATTRIBUTE_BYTES = EXCLUDED.ATTRIBUTE_BYTES"
        );
    }
}
