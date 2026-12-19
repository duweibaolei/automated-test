package com.dwl.dao.quality.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.quality.entity.ManualFailureMark;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 手动失败标记 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "手动失败标记 Mapper 接口")
@Mapper
public interface ManualFailureMarkMapper extends BaseMapper<ManualFailureMark> {

    /**
     * 按执行记录 ID 查询任意状态的标记 ID（含已逻辑删除）
     *
     * @param executionId 执行记录 ID
     * @return 标记 ID，无记录返回 null
     */
    @Select("""
        SELECT id
        FROM manual_failure_mark
        WHERE execution_id = #{executionId}
        LIMIT 1
        """)
    Long selectAnyIdByExecutionId(@Param("executionId") Long executionId);

    /**
     * 复活已逻辑删除的标记并刷新内容
     *
     * @param id            标记 ID
     * @param failureReason 失败原因
     * @param description   补充说明
     * @param markedBy      标记人 ID
     * @return 受影响行数
     */
    @Update("""
        UPDATE manual_failure_mark
        SET is_delete = 0,
            failure_reason = #{failureReason},
            description = #{description},
            marked_by = #{markedBy},
            marked_at = NOW(),
            updated_at = NOW()
        WHERE id = #{id}
        """)
    int reviveAndUpdateById(@Param("id") Long id,
                            @Param("failureReason") String failureReason,
                            @Param("description") String description,
                            @Param("markedBy") Long markedBy);
}
