package com.example.ecommerce.persistence;

import jakarta.persistence.Entity;
import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.mapping.Column;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class BusinessEntityMappingTest {

    private static final String[] MODULES = {
            "user", "seller", "product", "cart", "order", "inventory", "payment", "promotion", "notification"
    };
    private static final Pattern TABLE = Pattern.compile("^CREATE TABLE (\\w+) \\(\\R(.*?)^\\) ENGINE=", Pattern.MULTILINE | Pattern.DOTALL);
    private static final Pattern COLUMN = Pattern.compile(
            "^    (\\w+) (?:CHAR\\(|VARCHAR\\(|DECIMAL\\(|TIMESTAMP\\(|TEXT\\b|JSON\\b|DATE\\b|BOOLEAN\\b|INT\\b|BIGINT\\b)",
            Pattern.MULTILINE);

    @Test
    void businessEntitiesMatchMigration() throws IOException, ClassNotFoundException {
        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.dialect", "org.hibernate.dialect.MySQLDialect")
                .applySetting("hibernate.boot.allow_jdbc_metadata_access", false)
                .build();
        try {
            MetadataSources sources = new MetadataSources(registry);
            var scanner = new ClassPathScanningCandidateComponentProvider(false);
            scanner.addIncludeFilter(new AnnotationTypeFilter(Entity.class));
            for (String module : MODULES) {
                for (var definition : scanner.findCandidateComponents("com.example.ecommerce." + module + ".model")) {
                    sources.addAnnotatedClass(Class.forName(definition.getBeanClassName()));
                }
            }
            Metadata metadata = sources.buildMetadata();
            Map<String, Set<String>> mapped = new HashMap<>();
            metadata.getEntityBindings().forEach(entity -> mapped.put(entity.getTable().getName(),
                    entity.getTable().getColumns().stream().map(Column::getName).collect(Collectors.toSet())));
            assertEquals(expectedColumns(), mapped);
            try (var ignored = metadata.buildSessionFactory()) {
                // Building the factory also validates the entity associations.
            }
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }

    private Map<String, Set<String>> expectedColumns() throws IOException {
        try (var input = getClass().getResourceAsStream("/db/migration/V1__create_ecommerce_schema.sql")) {
            assertNotNull(input);
            String sql = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            sql = sql.substring(sql.indexOf("CREATE TABLE user_profiles"));
            Map<String, Set<String>> result = new HashMap<>();
            var tables = TABLE.matcher(sql);
            while (tables.find()) {
                Set<String> columns = new HashSet<>();
                var matcher = COLUMN.matcher(tables.group(2));
                while (matcher.find()) {
                    columns.add(matcher.group(1));
                }
                result.put(tables.group(1), columns);
            }
            return result;
        }
    }
}
