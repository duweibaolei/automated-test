package com.dwl.service.quality.application.support;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

import static com.dwl.common.constant.CommonConstant.UTILITY_CLASS_INSTANTIATION_MESSAGE;
import static com.dwl.common.constant.quality.QualityConstant.PERCENT_BASE;
import static com.dwl.common.constant.quality.QualityConstant.RATE_SCALE;

/**
 * 通过率计算器
 * <p>
 * 统一口径：通过率 = 通过数 / (通过数 + 失败数) × 100，跳过不计入分母；
 * 分母为 0 时返回 0.00，保留两位小数四舍五入
 *
 * @Author ByDWL
 */
@Schema(description = """
        通过率计算器
        
        统一口径：通过率 = 通过数 / (通过数 + 失败数) × 100，跳过不计入分母；分母为 0 时返回 0.00，保留两位小数四舍五入
        """)
public final class PassRateCalculator {

    /**
     * 私有构造函数，防止实例化
     */
    private PassRateCalculator() {
        throw new UnsupportedOperationException(UTILITY_CLASS_INSTANTIATION_MESSAGE);
    }

    /**
     * 计算通过率
     *
     * @param passed 通过数
     * @param failed 失败数
     * @return 保留两位小数的通过率
     */
    public static BigDecimal calculate(Integer passed, Integer failed) {
        int passValue = Objects.isNull(passed) ? 0 : passed;
        int failValue = Objects.isNull(failed) ? 0 : failed;
        return percentage(passValue, passValue + failValue);
    }

    /**
     * 按指定分母计算百分比
     *
     * @param passed 通过或满足条件的数量
     * @param total  业务口径指定的总数，小于等于 0 时返回 0.00
     * @return 保留两位小数的百分比
     */
    public static BigDecimal percentage(int passed, int total) {
        if (total <= 0) {
            return BigDecimal.ZERO.setScale(RATE_SCALE, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(passed)
                .multiply(PERCENT_BASE)
                .divide(BigDecimal.valueOf(total), RATE_SCALE, RoundingMode.HALF_UP);
    }
}
