package com.dwl.model.domain.test_management.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.StatusAggregateRoot;
import com.dwl.common.enums.EnableStatus;
import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.testmanagement.LocatorType;
import com.dwl.model.domain.test_management.policy.LocatorFormatPolicy;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 页面元素对象库聚合根
 * <p>
 * 测试管理域的聚合根，管理被测系统的页面元素定位信息。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("page_element")
@Schema(description = """
        页面元素对象库聚合根
        
        测试管理域的聚合根，管理被测系统的页面元素定位信息。
        """)
public class PageElement extends StatusAggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 元素编码（别名）
     */
    @Schema(description = "元素编码（别名）",
            example = "btn_login")
    private String elementCode;

    /**
     * 元素名称
     */
    @Schema(description = "元素名称",
            example = "登录按钮")
    private String elementName;

    /**
     * 所属页面名称
     */
    @Schema(description = "所属页面名称",
            example = "登录页")
    private String pageName;

    /**
     * 主定位类型
     */
    @Schema(description = "主定位类型",
            example = "css",
            implementation = LocatorType.class)
    private String locatorType;

    /**
     * 主定位值
     */
    @Schema(description = "主定位值",
            example = "#login-btn")
    private String locatorValue;

    /**
     * 备份定位类型
     */
    @Schema(description = "备份定位类型")
    private String backupLocatorType;

    /**
     * 备份定位值
     */
    @Schema(description = "备份定位值")
    private String backupLocatorValue;

    /**
     * 元素描述
     */
    @Schema(description = "元素描述")
    private String description;

    /**
     * 来源
     */
    @Schema(description = "来源",
            example = "manual",
            implementation = SourceType.class)
    private String source;

    /**
     * 更新时间
     */

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建页面元素
     *
     * @param elementCode  元素编码
     * @param elementName  元素名称
     * @param pageName     所属页面名称
     * @param locatorType  主定位类型
     * @param locatorValue 主定位值
     * @param source       来源
     * @return 新页面元素
     * @throws IllegalArgumentException 当定位类型或来源不合法时抛出
     */
    public static PageElement create(String elementCode, String elementName, String pageName,
                                     String locatorType, String locatorValue, String source) {
        if (!LocatorType.exists(locatorType)) {
            throw new IllegalArgumentException("无效的定位类型：" + locatorType);
        }

        if (!SourceType.exists(source)) {
            throw new IllegalArgumentException("无效的来源类型：" + source);
        }

        // 定位值格式校验由策略统一完成，并返回去除首尾空白后的值
        String normalizedLocatorValue = LocatorFormatPolicy.validate(locatorType, locatorValue);

        return PageElement.builder()
                .elementCode(elementCode).elementName(elementName)
                .pageName(LocatorFormatPolicy.normalize(pageName))
                .locatorType(locatorType).locatorValue(normalizedLocatorValue).source(source)
                .status(EnableStatus.ENABLED.getValue()).build();
    }

    /**
     * 更新定位方式
     *
     * @param locatorType  定位类型
     * @param locatorValue 定位值
     * @throws IllegalArgumentException 当定位类型不合法时抛出
     */
    public void updateLocator(String locatorType, String locatorValue) {
        if (!LocatorType.exists(locatorType)) {
            throw new IllegalArgumentException("无效的定位类型：" + locatorType);
        }
        this.locatorType = locatorType;
        this.locatorValue = LocatorFormatPolicy.validate(locatorType, locatorValue);
    }

    /**
     * 更新元素基本信息
     *
     * @param elementName        元素名称
     * @param pageName           所属页面
     * @param backupLocatorType  备份定位类型
     * @param backupLocatorValue 备份定位值
     * @param description        描述
     */
    public void updateInfo(String elementName, String pageName, String backupLocatorType,
                           String backupLocatorValue, String description) {
        // 备份定位必须成对出现，且按主定位同一套格式规则校验
        LocatorFormatPolicy.validateBackup(backupLocatorType, backupLocatorValue);
        this.elementName = elementName;
        this.pageName = LocatorFormatPolicy.normalize(pageName);
        this.backupLocatorType = LocatorFormatPolicy.normalize(backupLocatorType);
        this.backupLocatorValue = LocatorFormatPolicy.normalize(backupLocatorValue);
        this.description = description;
    }

    /**
     * 启用元素
     */
    public void enable() {
        this.status = EnableStatus.ENABLED.getValue();
    }

    /**
     * 禁用元素
     */
    public void disable() {
        this.status = EnableStatus.DISABLED.getValue();
    }

}
