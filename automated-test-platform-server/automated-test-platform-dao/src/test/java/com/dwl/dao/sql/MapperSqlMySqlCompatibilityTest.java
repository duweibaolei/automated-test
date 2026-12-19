package com.dwl.dao.sql;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Mapper 静态 SQL 真实 MySQL 兼容性测试
 * <p>
 * 通过 {@code -Datp.mysql.url=} 指向已执行 Flyway 迁移的 MySQL 8.4 实例后启用；
 * 未提供地址时整类跳过，避免没有数据库的环境误判为已验证。
 * <p>
 * 建议在 Linux（{@code lower_case_table_names=0}）上执行一次：该配置下大写表名会报 1146，
 * 函数名与左括号之间带空白的写法会报 1064，两类问题都能在本测试中复现。
 * <p>
 * 参数占位符替换为字面量后执行，语句只读取结构、不改动业务数据。
 *
 * @Author ByDWL
 */
@EnabledIfSystemProperty(named = "atp.mysql.url", matches = ".+")
class MapperSqlMySqlCompatibilityTest {

    /**
     * 全部 Mapper 静态 SQL 应能在真实 MySQL 上执行
     */
    @Test
    void shouldExecuteEveryMapperSqlOnRealMySql() throws SQLException {
        List<MapperSqlTextBlocks.SqlTextBlock> blocks = MapperSqlTextBlocks.loadSql();
        List<String> failures = new ArrayList<>();
        String server;

        assertThat(blocks).as("未读取到任何 Mapper SQL，检查测试工作目录是否指向 dao 模块").isNotEmpty();
        try (Connection connection = DriverManager.getConnection(
                System.getProperty("atp.mysql.url"),
                System.getProperty("atp.mysql.username", "root"),
                System.getProperty("atp.mysql.password", ""));
             Statement statement = connection.createStatement()) {
            server = describeServer(connection);
            for (MapperSqlTextBlocks.SqlTextBlock block : blocks) {
                try {
                    statement.execute(block.toExecutableSql());
                } catch (SQLException e) {
                    failures.add(block.file() + " -> " + e.getErrorCode() + " " + e.getMessage());
                }
            }
        }

        assertThat(failures).as("真实 MySQL（%s）执行 Mapper SQL 失败", server).isEmpty();
    }

    /**
     * 读取服务端版本与表名大小写配置，便于在失败信息中定位环境
     *
     * @param connection 数据库连接
     * @return 服务端描述
     * @throws SQLException 查询失败
     */
    private String describeServer(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SELECT VERSION() AS version, @@lower_case_table_names AS lower_case_table_names")) {
            resultSet.next();
            return "version=" + resultSet.getString("version")
                    + ", lower_case_table_names=" + resultSet.getInt("lower_case_table_names");
        }
    }
}
