package com.dwl.common.constant.common;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.format.DateTimeFormatter;

import static com.dwl.common.constant.CommonConstant.CONSTANT_CLASS_INSTANTIATION_MESSAGE;

/**
 * 业务编号常量
 * <p>
 * 统一维护各类业务编号的前缀、日期格式与流水号格式。
 *
 * @Author ByDWL
 */
@Schema(description = """
        业务编号常量
        
        统一维护各类业务编号的流水号格式。
        """)
public final class BizNoConstant {

    /**
     * 四位流水号格式，不足位左侧补零
     */
    public static final String SEQUENCE_FORMAT = "%04d";
    /**
     * 变更分析编号前缀
     */
    public static final String ANALYSIS_NO_PREFIX = "CA-";
    /**
     * 业务编号中日期与流水号的分隔符
     */
    public static final String NO_DATE_SEPARATOR = "-";
    /**
     * 业务编号日期格式（yyyyMMdd）
     */
    public static final DateTimeFormatter NO_DATE_FORMATTER = DateTimeFormatter.BASIC_ISO_DATE;

    private BizNoConstant() {
        throw new UnsupportedOperationException(CONSTANT_CLASS_INSTANTIATION_MESSAGE);
    }
}
