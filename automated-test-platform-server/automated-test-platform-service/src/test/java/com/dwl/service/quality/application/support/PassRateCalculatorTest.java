package com.dwl.service.quality.application.support;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 通过率计算器测试
 *
 * @Author ByDWL
 */
class PassRateCalculatorTest {

    /**
     * 默认分母应为通过数与失败数之和
     */
    @Test
    void shouldUsePassedAndFailedAsDefaultDenominator() {
        assertThat(PassRateCalculator.calculate(2, 1)).isEqualByComparingTo("66.67");
        assertThat(PassRateCalculator.calculate(null, null)).isEqualByComparingTo("0.00");
    }

    /**
     * 显式分母应按调用方业务口径计算
     */
    @Test
    void shouldUseExplicitTotalDenominator() {
        assertThat(PassRateCalculator.percentage(1, 3)).isEqualByComparingTo("33.33");
        assertThat(PassRateCalculator.percentage(2, 4)).isEqualByComparingTo("50.00");
    }

    /**
     * 非正分母应返回两位小数的零
     */
    @Test
    void shouldReturnZeroForNonPositiveTotal() {
        BigDecimal result = PassRateCalculator.percentage(1, 0);

        assertThat(result).isEqualByComparingTo("0.00");
        assertThat(result.scale()).isEqualTo(2);
        assertThat(PassRateCalculator.percentage(1, -1)).isEqualByComparingTo("0.00");
    }
}
