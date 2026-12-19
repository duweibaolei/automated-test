package com.dwl.dao.test_management.infrastructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 用例标签绑定计数行
 * <p>
 * 基础设施层的聚合查询结果对象，承载按 tagId 分组后的绑定用例数；仅用于读侧查询，不参与写入。
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        用例标签绑定计数行
        
        基础设施层的聚合查询结果对象，承载按 tagId 分组后的绑定用例数；仅用于读侧查询，不参与写入。
        """)
public class CaseTagCountRow implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 标签 ID
     */
    private Long tagId;

    /**
     * 绑定的未删除用例数
     */
    private Long caseCount;
}
