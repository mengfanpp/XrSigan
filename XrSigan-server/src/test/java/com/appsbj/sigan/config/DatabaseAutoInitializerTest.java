package com.appsbj.sigan.config;

import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.env.MockEnvironment;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseAutoInitializerTest {

    @Test
    void disabledByDefault() {
        assertDoesNotThrow(() -> new DatabaseAutoInitializer().initialize(new GenericApplicationContext()));
    }

    @Test
    void rejectsOtherDatabases() {
        GenericApplicationContext context = new GenericApplicationContext();
        context.setEnvironment(new MockEnvironment()
                .withProperty("app.db.auto-init-dir", "docs/db/postgresql")
                .withProperty("spring.datasource.url", "jdbc:mysql://localhost/xrsigan"));
        assertThrows(IllegalStateException.class, () -> new DatabaseAutoInitializer().initialize(context));
    }

    @Test
    void eachScriptCreatesItsMarkerTable() throws Exception {
        assertEquals(1, DatabaseAutoInitializer.scripts(new MockEnvironment()).size());

        var scripts = DatabaseAutoInitializer.scripts(new MockEnvironment()
                .withProperty("app.cms.enabled", "true")
                .withProperty("app.workflow.enabled", "true")
                .withProperty("app.ai.enabled", "true"));
        assertEquals(4, scripts.size());
        for (var script : scripts) {
            assertTrue(Pattern.compile("CREATE TABLE (IF NOT EXISTS )?" + script.markerTable() + "\\b")
                    .matcher(read(script.file())).find(), script.file());
        }
    }

    @Test
    void scriptsMatchEntityMappings() throws Exception {
        // 这些实体用 @JdbcTypeCode(SqlTypes.CHAR) 存储 UUID
        Pattern uuidColumn = Pattern.compile("(?im)^\\s+\\w+\\s+UUID\\b");
        assertFalse(uuidColumn.matcher(read("init_cms.sql")).find());
        assertFalse(uuidColumn.matcher(read("init_ai.sql")).find());
        String base = read("init_sigan.sql");
        assertFalse(uuidColumn.matcher(base.substring(base.indexOf("CREATE TABLE IF NOT EXISTS stored_files"))).find());

        // 新建会话时该字段为空
        for (String db : new String[] {"postgresql", "mysql"}) {
            String sql = Files.readString(Path.of("docs/db", db, "init_ai.sql"));
            assertFalse(sql.contains("summary_covered_count INT NOT NULL"), db);
        }
    }

    @Test
    void lobFieldsDeclareJdbcType() throws Exception {
        try (var files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                assertFalse(Pattern.compile("@Lob\\s+@Column").matcher(Files.readString(file)).find(),
                        file + " 的 @Lob 字段缺少 @JdbcTypeCode");
            }
        }
    }

    private static String read(String file) throws Exception {
        return Files.readString(Path.of("docs/db/postgresql", file));
    }
}
