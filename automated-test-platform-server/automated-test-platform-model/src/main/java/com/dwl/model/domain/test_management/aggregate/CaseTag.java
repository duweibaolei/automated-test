package com.dwl.model.domain.test_management.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.AggregateRoot;
import com.dwl.common.enums.testmanagement.tag.TagCategory;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.util.Objects;

/**
 * 用例标签聚合根
 * <p>
 * 测试管理域的聚合根，定义测试用例的分类标签。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("case_tag")
@Schema(description = """
        用例标签聚合根
        
        测试管理域的聚合根，定义测试用例的分类标签。
        """)
public class CaseTag extends AggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 标签名称
     */
    @Schema(description = "标签名称",
            example = "冒烟测试")
    private String tagName;

    /**
     * 标签颜色
     */
    @Schema(description = "标签颜色",
            example = "#FF5722")
    private String tagColor;

    /**
     * 标签分类
     */
    @Schema(description = "标签分类",
            example = "custom",
            implementation = TagCategory.class)
    private String category;

    /**
     * 工厂方法：创建用例标签（默认归入自定义分类）
     *
     * @param tagName  标签名称
     * @param tagColor 标签颜色
     * @return 新用例标签
     */
    public static CaseTag create(String tagName, String tagColor) {
        return create(tagName, tagColor, TagCategory.CUSTOM.getCode());
    }

    /**
     * 工厂方法：创建指定分类的用例标签
     *
     * @param tagName  标签名称
     * @param tagColor 标签颜色
     * @param category 标签分类，为空时归入自定义分类
     * @return 新用例标签
     * @throws IllegalArgumentException 当标签分类不合法时抛出
     */
    public static CaseTag create(String tagName, String tagColor, String category) {
        String normalizedCategory = Objects.isNull(category) || category.isBlank()
                ? TagCategory.CUSTOM.getCode() : category;
        if (!TagCategory.exists(normalizedCategory)) {
            throw new IllegalArgumentException("无效的标签分类：" + normalizedCategory);
        }
        return CaseTag.builder()
                .tagName(tagName).tagColor(tagColor).category(normalizedCategory)
                .build();
    }

    /**
     * 重命名标签
     *
     * @param tagName  标签名称
     * @param tagColor 标签颜色
     */
    public void rename(String tagName, String tagColor) {
        this.tagName = tagName;
        this.tagColor = tagColor;
    }

}
