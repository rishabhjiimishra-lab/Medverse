package com.tcs.medverse.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
@Profile("!api-test")
@ConditionalOnProperty(name = "medverse.schema-compat.enabled", havingValue = "true", matchIfMissing = true)
public class SchemaCompatibilityConfig {

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    CommandLineRunner widenLegacyIdColumns(JdbcTemplate jdbcTemplate) {
        return args -> {
            jdbcTemplate.execute("ALTER TABLE IF EXISTS dev.doctor ALTER COLUMN doctor_id TYPE varchar(8)");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS dev.patient ALTER COLUMN patient_id TYPE varchar(8)");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS dev.access_notification ALTER COLUMN patient_id TYPE varchar(8)");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS dev.access_notification ALTER COLUMN doctor_id TYPE varchar(8)");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS dev.patient_medical_profile ALTER COLUMN patient_id TYPE varchar(8)");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS dev.patient_medical_profile ALTER COLUMN last_updated_by_doctor_id TYPE varchar(8)");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS dev.medical_profile_update ALTER COLUMN patient_id TYPE varchar(8)");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS dev.medical_profile_update ALTER COLUMN doctor_id TYPE varchar(8)");
        };
    }
}
