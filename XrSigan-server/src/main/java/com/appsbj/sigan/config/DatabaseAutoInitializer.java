package com.appsbj.sigan.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 容器部署时自动初始化空的 PostgreSQL 库，让单个 Compose 文件就能启动。
 * 仅在设置了 app.db.auto-init-dir 时生效，在 JPA 建表之前执行。
 * 基础表和已开启模块的表不存在时才执行对应脚本，不会覆盖现有数据。
 */
public class DatabaseAutoInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final Logger logger = LoggerFactory.getLogger(DatabaseAutoInitializer.class);
    private static final long LOCK_ID = 0x58725369L;

    record Script(String file, String markerTable) {
    }

    @Override
    public void initialize(ConfigurableApplicationContext context) {
        Environment env = context.getEnvironment();
        String dir = env.getProperty("app.db.auto-init-dir");
        if (!StringUtils.hasText(dir)) {
            return;
        }
        String url = env.getProperty("spring.datasource.url", "");
        if (!url.startsWith("jdbc:postgresql:")) {
            throw new IllegalStateException("app.db.auto-init-dir 仅支持 PostgreSQL，请启用 postgresql profile");
        }
        try (Connection connection = DriverManager.getConnection(url,
                env.getProperty("spring.datasource.username"), env.getProperty("spring.datasource.password"))) {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                statement.execute("SELECT pg_advisory_xact_lock(" + LOCK_ID + ")");
                for (Script script : scripts(env)) {
                    if (!tableExists(connection, script.markerTable())) {
                        logger.info("初始化数据库: {}", script.file());
                        statement.execute(read(dir, script.file()));
                    }
                }
            }
            connection.commit();
        } catch (SQLException | IOException e) {
            throw new IllegalStateException("自动初始化数据库失败: " + e.getMessage(), e);
        }
    }

    static List<Script> scripts(Environment env) {
        List<Script> scripts = new ArrayList<>();
        scripts.add(new Script("init_sigan.sql", "users"));
        if (env.getProperty("app.cms.enabled", Boolean.class, false)) {
            scripts.add(new Script("init_cms.sql", "cms_menus"));
        }
        if (env.getProperty("app.workflow.enabled", Boolean.class, false)) {
            scripts.add(new Script("init_workflow.sql", "approval_processes"));
        }
        if (env.getProperty("app.ai.enabled", Boolean.class, false)) {
            scripts.add(new Script("init_ai.sql", "ai_chat_conversations"));
        }
        return scripts;
    }

    private static String read(String dir, String file) throws IOException {
        return Files.readString(Path.of(dir, file), StandardCharsets.UTF_8);
    }

    private static boolean tableExists(Connection connection, String table) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT to_regclass(?) IS NOT NULL")) {
            statement.setString(1, table);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }
}
