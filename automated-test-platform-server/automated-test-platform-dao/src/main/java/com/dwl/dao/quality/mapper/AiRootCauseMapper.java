package com.dwl.dao.quality.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.quality.entity.AiRootCause;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * AI 根因分析 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "AI 根因分析 Mapper 接口")
@Mapper
public interface AiRootCauseMapper extends BaseMapper<AiRootCause> {

    /**
     * 按执行记录 ID 查询任意状态的分析 ID（含已逻辑删除）
     *
     * @param executionId 执行记录 ID
     * @return 分析 ID，无记录返回 null
     */
    @Select("""
        SELECT id
        FROM ai_root_cause
        WHERE execution_id = #{executionId}
        ORDER BY id DESC
        LIMIT 1
        """)
    Long selectAnyIdByExecutionId(@Param("executionId") Long executionId);

    /**
     * 复活已逻辑删除的分析结果并刷新内容
     *
     * @param id            分析 ID
     * @param reportId      报告 ID
     * @param possibleCause 可能原因
     * @param confidence    置信度（0-100）
     * @param fixSuggestion 修复建议
     * @param modelVersion  AI 模型版本
     * @return 受影响行数
     */
    @Update("""
        UPDATE ai_root_cause
        SET is_delete = 0,
            report_id = #{reportId},
            possible_cause = #{possibleCause},
            confidence = #{confidence},
            fix_suggestion = #{fixSuggestion},
            model_version = #{modelVersion},
            analyzed_at = NOW(),
            updated_at = NOW()
        WHERE id = #{id}
        """)
    int reviveAndUpdateById(@Param("id") Long id,
                            @Param("reportId") Long reportId,
                            @Param("possibleCause") String possibleCause,
                            @Param("confidence") Integer confidence,
                            @Param("fixSuggestion") String fixSuggestion,
                            @Param("modelVersion") String modelVersion);
}
