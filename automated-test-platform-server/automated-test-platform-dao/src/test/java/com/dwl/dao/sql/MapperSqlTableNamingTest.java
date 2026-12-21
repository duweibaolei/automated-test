package com.dwl.dao.sql;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Mapper 静态 SQL 表名大小写测试
 * <p>
 * Linux 上 MySQL 默认 {@code lower_case_table_names=0}，表名区分大小写；
 * 建表脚本全部使用小写表名，SQL 里写成大写会在该配置下报 1146 表不存在。
 * Windows 安装默认不区分大小写，问题只会在 Linux 环境暴露，因此单列检查守住写法。
 *
 * @Author ByDWL
 */
class MapperSqlTableNamingTest {

    /**
     * 表名必须与建表脚本一致，全部小写
     */
    @Test
    void shouldKeepTableNamesInLowerCase() {
        List<MapperSqlTextBlocks.SqlTextBlock> blocks = MapperSqlTextBlocks.loadSql();

        assertThat(blocks).as("未读取到任何 Mapper SQL，检查测试工作目录是否指向 dao 模块").isNotEmpty();
        assertThat(describeViolations(blocks))
                .as("以下表名使用大写，lower_case_table_names=0 时会报表不存在（1146）")
                .isEmpty();
    }

    /**
     * 收集违规的 SQL 位置与命中的表名
     *
     * @param blocks 待检查的 SQL 文本块
     * @return 违规描述，空表示全部合规
     */
    private List<String> describeViolations(List<MapperSqlTextBlocks.SqlTextBlock> blocks) {
        return blocks.stream()
                .map(block -> {
                    Matcher matcher = MapperSqlTextBlocks.UPPERCASE_TABLE.matcher(block.text());
                    return matcher.find() ? block.file() + "：" + matcher.group(1) : null;
                })
                .filter(Objects::nonNull)
                .toList();
    }
}