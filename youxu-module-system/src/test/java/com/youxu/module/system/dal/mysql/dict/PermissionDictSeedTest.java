package com.youxu.module.system.dal.mysql.dict;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;

import static org.assertj.core.api.Assertions.assertThat;

class PermissionDictSeedTest {

    private static final Path SQL = Path.of("..", "sql");

    @Test
    void freshDatabaseOffersAllMenuTypesAndDataScopes() throws Exception {
        try (var db = DriverManager.getConnection("jdbc:h2:mem:;MODE=MySQL");
             var sql = db.createStatement()) {
            createTables(sql);
            for (String statement : Files.readString(SQL.resolve("youxu.sql")).split(";")) {
                if (statement.stripLeading().startsWith("INSERT INTO `system_dict_")) {
                    sql.execute(statement);
                }
            }
            assertOptions(sql);
        }
    }

    @Test
    void upgradeFillsGapsWithoutOverwritingExistingLabelsOrDuplicatingRows() throws Exception {
        try (var db = DriverManager.getConnection("jdbc:h2:mem:;MODE=MySQL");
             var sql = db.createStatement()) {
            createTables(sql);
            sql.execute("INSERT INTO system_dict_type(name,type,status) VALUES ('自定义','system_menu_type',0)");
            sql.execute("""
                    INSERT INTO system_dict_data(sort,label,`value`,dict_type,status)
                    VALUES (1,'自定义目录','1','system_menu_type',0)
                    """);
            // H2 的 MySQL 模式只识别 BEGIN，真实事务边界另由 MySQL 验证。
            String upgrade = Files.readString(SQL.resolve("upgrades/upgrade-permission-dicts.sql"))
                    .replace("START TRANSACTION;", "BEGIN;");
            sql.execute(upgrade);
            sql.execute(upgrade);
            assertOptions(sql);
            try (var row = sql.executeQuery("SELECT label FROM system_dict_data WHERE id = 1")) {
                assertThat(row.next()).isTrue();
                assertThat(row.getString(1)).isEqualTo("自定义目录");
            }
        }
    }

    private static void createTables(Statement sql) throws Exception {
        sql.execute("""
                CREATE TABLE system_dict_type(id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR,
                    type VARCHAR, status INT, deleted INT DEFAULT 0)
                """);
        sql.execute("""
                CREATE TABLE system_dict_data(id BIGINT AUTO_INCREMENT PRIMARY KEY, sort INT, label VARCHAR,
                    `value` VARCHAR, dict_type VARCHAR, status INT, color_type VARCHAR, css_class VARCHAR,
                    deleted INT DEFAULT 0)
                """);
    }

    private static void assertOptions(Statement sql) throws Exception {
        var options = new ArrayList<String>();
        try (var rows = sql.executeQuery("""
                SELECT d.dict_type, d.`value` FROM system_dict_data d JOIN system_dict_type t ON t.type = d.dict_type
                WHERE d.status = 0 AND t.status = 0 AND d.deleted = 0 AND t.deleted = 0
                  AND d.dict_type IN ('system_menu_type', 'system_data_scope')
                ORDER BY d.dict_type, d.sort
                """)) {
            while (rows.next()) {
                options.add(rows.getString(1) + ":" + rows.getString(2));
            }
        }
        assertThat(options).containsExactly(
                "system_data_scope:1", "system_data_scope:2", "system_data_scope:3",
                "system_data_scope:4", "system_data_scope:5",
                "system_menu_type:1", "system_menu_type:2", "system_menu_type:3");
    }
}
