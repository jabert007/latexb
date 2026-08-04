package com.example.app.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Adds subscription.mobile_number safely for databases created by older versions. */
@Component
@RequiredArgsConstructor
public class SubscriptionSchemaMigration implements ApplicationRunner {
    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        DatabaseMetaData metadata;
        try (var connection = dataSource.getConnection()) {
            metadata = connection.getMetaData();
            if (!hasColumn(metadata, "subscription", "mobile_number")) {
                jdbcTemplate.execute("ALTER TABLE subscription ADD COLUMN mobile_number VARCHAR(15)");
            }
            if (!hasColumn(metadata, "subscription", "sms_status")) {
                jdbcTemplate.execute("ALTER TABLE subscription ADD COLUMN sms_status VARCHAR(20) DEFAULT 'INACTIVE'");
            }
            if (metadata.getDatabaseProductName().toLowerCase().contains("mysql")) {
                jdbcTemplate.execute("ALTER TABLE subscription MODIFY COLUMN sms_status VARCHAR(20) NULL DEFAULT 'INACTIVE'");
            }
            jdbcTemplate.update("UPDATE subscription s SET mobile_number = (SELECT u.mobile_number FROM users u WHERE u.id = s.user_id) WHERE s.mobile_number IS NULL OR TRIM(s.mobile_number) = ''");
            jdbcTemplate.update("UPDATE subscription SET sms_status = CASE WHEN UPPER(status) IN ('ACTIVE', 'S') THEN 'ACTIVE' WHEN UPPER(status) IN ('PENDING', 'P') THEN 'PENDING' ELSE 'INACTIVE' END WHERE sms_status IS NULL OR TRIM(sms_status) = ''");
            removeDuplicateLegacySubscriptions();
            if (!hasUniqueIndex(metadata, "subscription", "uk_subscription_mobile")) {
                jdbcTemplate.execute("CREATE UNIQUE INDEX uk_subscription_mobile ON subscription(mobile_number)");
            }
        }
    }

    private void removeDuplicateLegacySubscriptions() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, mobile_number FROM subscription WHERE mobile_number IS NOT NULL AND TRIM(mobile_number) <> '' ORDER BY mobile_number, id DESC");
        Set<String> seenMobiles = new HashSet<>();
        for (Map<String, Object> row : rows) {
            String mobile = (String) row.get("mobile_number");
            Long id = ((Number) row.get("id")).longValue();
            if (!seenMobiles.add(mobile)) {
                // Keep the newest row for each mobile number; history is preserved separately in audit.
                jdbcTemplate.update("DELETE FROM subscription WHERE id = ?", id);
            }
        }
    }

    private boolean hasColumn(DatabaseMetaData metadata, String table, String column) throws Exception {
        try (ResultSet columns = metadata.getColumns(null, null, table, column)) {
            if (columns.next()) return true;
        }
        try (ResultSet columns = metadata.getColumns(null, null, table.toUpperCase(), column.toUpperCase())) {
            return columns.next();
        }
    }

    private boolean hasUniqueIndex(DatabaseMetaData metadata, String table, String indexName) throws Exception {
        try (ResultSet indexes = metadata.getIndexInfo(null, null, table, true, false)) {
            while (indexes.next()) {
                String existing = indexes.getString("INDEX_NAME");
                if (indexName.equalsIgnoreCase(existing)) return true;
            }
        }
        try (ResultSet indexes = metadata.getIndexInfo(null, null, table.toUpperCase(), true, false)) {
            while (indexes.next()) {
                String existing = indexes.getString("INDEX_NAME");
                if (indexName.equalsIgnoreCase(existing)) return true;
            }
        }
        return false;
    }
}
