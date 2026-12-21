package com.dwl.dao.sql;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Mapper 静态 SQL 函数书写测试
 * <p>
 * MySQL 8.4 对 CAST、COUNT、MAX 等内置函数有空白敏感规则：函数名与左括号之间出现空白时，
 * 函数名会被当作标识符，整条 SQL 报 1064。编号生成 SQL 一旦报错，创建用例、任务、报告、
 * 缺陷与业务链路的接口会直接 500，因此用不依赖数据库的检查守住写法。
 *
 * @Author ByDWL
 */
class MapperSqlFunctionSpacingTest {

    /**
     * 函数名与左括号之间不得出现空白
     */
    @Test
    void shouldKeepNoWhitespaceBetweenFunctionNameAndParenthesis() {
        List<MapperSqlTextBlocks.SqlTextBlock> blocks = MapperSqlTextBlocks.loadSql();

        assertThat(blocks).as("未读取到任何 Mapper SQL，检查测试工作目录是否指向 dao 模块").isNotEmpty();
        assertThat(describeViolations(blocks))
                .as("以下写法会被 MySQL 8.4 判定为语法错误（1064）")
                .isEmpty();
    }

    /**
     * 收集违规的 SQL 位置与命中片段
     *
     * @param blocks 待检查的 SQL 文本块
     * @return 违规描述，空表示全部合规
     */
    private List<String> describeViolations(List<MapperSqlTextBlocks.SqlTextBlock> blocks) {
        return blocks.stream()
                .map(block -> {
                    Matcher matcher = MapperSqlTextBlocks.SPACED_FUNCTION.matcher(block.text());
                    return matcher.find() ? block.file() + "：" + matcher.group() : null;
                })
                .filter(Objects::nonNull)
                .toList();
    }
}