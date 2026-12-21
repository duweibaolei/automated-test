package com.dwl.model.domain.test_management.policy;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.testmanagement.LocatorType;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;

import java.util.Objects;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.LOCATOR_MAX_VALUE_LENGTH;

/**
 * 页面元素定位符格式策略
 * <p>
 * 按定位类型校验定位值的基本格式，在聚合根写入前拦截明显无法被执行节点消费的值。
 * 只做语法级校验，不验证元素在页面上是否真实存在。
 *
 * @Author ByDWL
 */
public final class LocatorFormatPolicy {

    private LocatorFormatPolicy() {
    }

    /**
     * 校验定位符并返回规范化后的定位值
     *
     * @param locatorType  定位类型
     * @param locatorValue 定位值
     * @return 去除首尾空白后的定位值
     * @throws BusinessException 定位类型或定位值不合法时抛出
     */
    public static String validate(String locatorType, String locatorValue) {
        LocatorType type = LocatorType.fromCode(locatorType);
        if (Objects.isNull(type)) {
            throw invalid("定位类型不合法：" + locatorType);
        }

        String value = Objects.isNull(locatorValue) ? "" : locatorValue.trim();
        if (value.isEmpty()) {
            throw invalid("定位值不能为空");
        }
        if (value.length() > LOCATOR_MAX_VALUE_LENGTH) {
            throw invalid("定位值不能超过 512 个字符");
        }
        if (value.chars().anyMatch(ch -> ch < 0x20 || ch == 0x7F)) {
            throw invalid("定位值不能包含换行或控制字符");
        }

        switch (type) {
            case XPATH -> {
                if (!(value.startsWith("/") || value.startsWith("(") || value.startsWith("."))) {
                    throw invalid("XPath 需以 /、( 或 . 开头");
                }
            }
            case CSS -> {
                if (value.startsWith("//")) {
                    throw invalid("CSS 选择器不能以 // 开头");
                }
            }
            case ID, DATA_TEST_ID, NAME, CLASS_NAME, TAG_NAME -> {
                if (value.chars().anyMatch(Character::isWhitespace)) {
                    throw invalid("该定位类型的值不能包含空白字符");
                }
            }
            case LINK_TEXT, PARTIAL_LINK_TEXT -> {
                // 文本定位允许包含空格，通用规则已覆盖空值与长度
            }
        }
        return value;
    }

    /**
     * 校验备份定位符
     * <p>
     * 备份类型与备份值必须成对出现，成对时按主定位同一套规则校验。
     *
     * @param backupLocatorType  备份定位类型
     * @param backupLocatorValue 备份定位值
     * @throws BusinessException 备份定位不合法时抛出
     */
    public static void validateBackup(String backupLocatorType, String backupLocatorValue) {
        boolean hasType = StringUtils.isNotNull(backupLocatorType);
        boolean hasValue = StringUtils.isNotNull(backupLocatorValue);
        if (hasType != hasValue) {
            throw invalid("备份定位类型与值必须成对填写");
        }
        if (hasType) {
            validate(backupLocatorType, backupLocatorValue);
        }
    }

    /**
     * 文本规范化：空白归一为 null
     *
     * @param value 原始文本
     * @return 去除首尾空白后的文本，空白返回 null
     */
    public static String normalize(String value) {
        return StringUtils.isNotNull(value) ? value.trim() : null;
    }

    /**
     * 构造定位符非法异常
     *
     * @param message 异常说明
     * @return 业务异常
     */
    private static BusinessException invalid(String message) {
        return new BusinessException(ErrorCode.ELEMENT_LOCATOR_INVALID, message);
    }
}
