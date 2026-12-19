package com.dwl.dao.execution.mapper.execution;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 任务执行记录 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "任务执行记录 Mapper 接口")
@Mapper
public interface TaskExecutionMapper extends BaseMapper<TaskExecution> {

    /**
     * 查询存在超时 pending 执行记录的任务 ID
     *
     * @param threshold 创建时间阈值
     * @param limit     最多返回任务数
     * @return 任务 ID 列表
     */
    @Select("""
        SELECT DISTINCT e.task_id
        FROM task_execution e
        JOIN test_task t ON t.id = e.task_id
        WHERE e.status = 'pending'
            AND e.is_delete = 0
            AND t.is_delete = 0
            AND t.status = 'running'
            AND e.attempt_no = t.attempt_no
            AND e.created_at < #{threshold}
        ORDER BY e.task_id
        LIMIT #{limit}
        """)
    List<Long> selectRedispatchTaskIds(@Param("threshold") LocalDateTime threshold,
                                       @Param("limit") int limit);

    /**
     * 统计各节点正在执行的任务数
     *
     * @param nodeIds 节点 ID 列表
     * @return 每行含 nodeId 与 cnt
     */
    @Select("""
        <script>
            SELECT node_id AS nodeId, COUNT(*) AS cnt
            FROM task_execution
            WHERE status = 'running'
                AND is_delete = 0
                AND node_id IN
                <foreach collection="nodeIds" item="nodeId" open="(" separator="," close=")">
                    #{nodeId}
                </foreach>
            GROUP BY node_id
        </script>
        """)
    List<Map<String, Object>> selectRunningCountByNodeIds(@Param("nodeIds") Collection<Long> nodeIds);

    /**
     * 查询执行超时的 running 执行记录
     * <p>
     * 仅返回运行中任务当前执行轮次下、开始时间与更新时间均早于阈值的 running 记录，
     * 供超时回收扫描使用；结果、指令消息丢失后执行记录会一直停在 running，
     * 必须由本查询兜底找出
     *
     * @param threshold 超时阈值
     * @param limit     最多返回记录数
     * @return 超时执行记录列表
     */
    @Select("""
        SELECT e.*
        FROM task_execution e
        JOIN test_task t ON t.id = e.task_id
        WHERE e.status = 'running'
            AND e.is_delete = 0
            AND t.is_delete = 0
            AND t.status = 'running'
            AND e.attempt_no = t.attempt_no
            AND COALESCE(e.start_time, e.created_at) < #{threshold}
            AND e.updated_at < #{threshold}
        ORDER BY e.id
        LIMIT #{limit}
        """)
    List<TaskExecution> selectTimeoutRunningExecutions(@Param("threshold") LocalDateTime threshold,
                                                       @Param("limit") int limit);

    /**
     * 条件回收超时的执行记录
     * <p>
     * 仅当记录仍为 running 且开始时间（为空时取创建时间）早于阈值时置为 error，
     * 影响 0 行说明记录已被结果受理或已被其他扫描方回收，调用方应跳过任务聚合
     *
     * @param id           执行记录 ID
     * @param threshold    超时阈值
     * @param now          回收时间
     * @param errorMessage 回收原因
     * @return 回收成功返回 1
     */
    @Update("""
        UPDATE task_execution
        SET status = 'error',
            error_message = #{errorMessage},
            end_time = #{now},
            duration_ms = CASE WHEN start_time IS NULL THEN NULL ELSE TIMESTAMPDIFF(
                SECOND,
                start_time,
                #{now}
            ) * 1000 END,
            updated_at = #{now}
        WHERE id = #{id}
            AND status = 'running'
            AND is_delete = 0
            AND COALESCE(start_time, created_at) < #{threshold}
        """)
    int recoverTimeoutExecution(@Param("id") Long id,
                                @Param("threshold") LocalDateTime threshold,
                                @Param("now") LocalDateTime now,
                                @Param("errorMessage") String errorMessage);
}
