package com.dwl.model.domain.test_management.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.AggregateRoot;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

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
     * 工厂方法：创建用例标签
     *
     * @param tagName  标签名称
     * @param tagColor 标签颜色
     * @return 新用例标签
     */
    public static CaseTag create(String tagName, String tagColor) {
        return CaseTag.builder().tagName(tagName).tagColor(tagColor).build();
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
