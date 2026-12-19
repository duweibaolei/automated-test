package com.dwl.dao.sql;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Mapper 源码 SQL 文本块读取工具
 * <p>
 * 直接读取 dao 模块主源码中的文本块，用于不连接数据库即可检查静态 SQL 写法；
 * 需要真实数据库验证时复用同一批文本块。
 *
 * @Author ByDWL
 */
final class MapperSqlTextBlocks {

    /**
     * 空白敏感函数名，MySQL 8.4 要求函数名与左括号之间不得出现空白
     */
    static final Pattern SPACED_FUNCTION = Pattern.compile(
            "(?i)\\b(CAST|COUNT|MAX|MIN|SUM|SUBSTRING|SUBSTR|TRIM|POSITION|EXTRACT|GROUP_CONCAT"
                    + "|NOW|SYSDATE|MID|STD|STDDEV|STDDEV_POP|STDDEV_SAMP|VARIANCE|VAR_POP|VAR_SAMP"
                    + "|DATE_ADD|DATE_SUB|ADDDATE|SUBDATE|CURDATE|CURTIME"
                    + "|BIT_AND|BIT_OR|BIT_XOR|SESSION_USER|SYSTEM_USER)\\s+\\(");
    /**
     * 大写表名，形如 FROM SYS_ROLE_PERMISSION；关键字大小写不敏感，表名部分只匹配全大写
     */
    static final Pattern UPPERCASE_TABLE = Pattern.compile(
            "(?i:\\b(?:FROM|JOIN|UPDATE|INTO)\\b)\\s+([A-Z][A-Z0-9_]*)");
    /**
     * 是否包含可执行语句开头，用于过滤掉中文说明类文本块
     */
    private static final Pattern STATEMENT = Pattern.compile("(?i)\\b(SELECT|INSERT|UPDATE|DELETE)\\b");
    /**
     * dao 模块主源码根目录，测试工作目录即模块目录
     */
    private static final Path MAIN_JAVA = Path.of("src", "main", "java");

    private MapperSqlTextBlocks() {
    }

    /**
     * 读取全部文本块，包含说明性文本块
     *
     * @return 文本块集合
     */
    static List<SqlTextBlock> loadAll() {
        try (Stream<Path> files = Files.walk(MAIN_JAVA)) {
            List<SqlTextBlock> blocks = new ArrayList<>();
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).sorted().toList()) {
                String[] parts = Files.readString(file, StandardCharsets.UTF_8).split("\"\"\"", -1);
                for (int index = 1; index < parts.length; index += 2) {
                    blocks.add(new SqlTextBlock(MAIN_JAVA.relativize(file).toString(), parts[index]));
                }
            }
            return blocks;
        } catch (IOException e) {
            throw new UncheckedIOException("读取 Mapper 源码失败", e);
        }
    }

    /**
     * 读取只包含 SQL 语句的文本块
     *
     * @return SQL 文本块集合
     */
    static List<SqlTextBlock> loadSql() {
        return loadAll().stream().filter(block -> STATEMENT.matcher(block.text()).find()).toList();
    }

    /**
     * 单个 SQL 文本块
     *
     * @param file 相对模块根目录的源码路径
     * @param text 文本块内容
     */
    record SqlTextBlock(String file, String text) {

        /**
         * 把 MyBatis 动态标签与占位符替换成可直接执行的等价写法
         *
         * @return 可执行 SQL
         */
        String toExecutableSql() {
            String sql = text.replaceAll("(?i)</?script>", "")
                    .replaceAll("(?i)</?if[^>]*>", "")
                    .replace("&gt;", ">")
                    .replace("&lt;", "<")
                    .replace("&amp;", "&")
                    .replaceAll("(?i)(LIMIT\\s+)#\\{[^}]+}", "$11")
                    .replaceAll("#\\{[^}]+}", "NULL");
            return sql.strip();
        }
    }
}
