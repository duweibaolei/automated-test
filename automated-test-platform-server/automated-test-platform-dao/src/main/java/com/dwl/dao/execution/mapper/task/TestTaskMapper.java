package com.dwl.dao.execution.mapper.task;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.execution.aggregate.TestTask;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 测试任务 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "测试任务 Mapper 接口")
@Mapper
public interface TestTaskMapper extends BaseMapper<TestTask> {

    /**
     * 查询指定前缀下最大的任务编号流水号
     *
     * @param prefix 任务编号前缀，如 TK-
     * @return 最大流水号，无记录返回 null
     */
    @Select("""
        SELECT MAX(CAST (SUBSTRING(task_no, LENGTH(#{prefix}) + 1) AS UNSIGNED))
        FROM test_task
        WHERE task_no LIKE CONCAT(#{prefix}, '%')
        """)
    Long selectMaxTaskNoNumber(@Param("prefix") String prefix);

    /**
     * 按 ID 加行锁查询任务
     * <p>
     * 派发事务内二次校验任务状态：与取消任务的状态更新串行化，避免取消事务未读到
     * 执行记录时，已开始的派发仍在继续投递指令
     *
     * @param id 任务 ID
     * @return 任务聚合根，未找到返回 null
     */
    @Select("SELECT * FROM test_task WHERE id = #{id} AND is_delete = 0 FOR UPDATE")
    TestTask selectByIdForUpdate(@Param("id") Long id);

    /**
     * 按任务状态统计数量
     *
     * @return 状态计数行
     */
    @Select("""
        SELECT status AS status, COUNT(*) AS cnt
        FROM test_task
        WHERE is_delete = 0
        GROUP BY status
        """)
    List<Map<String, Object>> selectStatusCounts();
}
