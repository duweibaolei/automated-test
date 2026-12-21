package com.dwl.dao.execution.mapper.task;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.execution.entity.TaskCaseRelation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 任务用例关联 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
public interface TaskCaseRelationMapper extends BaseMapper<TaskCaseRelation> {

    /**
     * 按任务 ID 查询全部关联（含已逻辑删除的行）
     *
     * @param taskId 任务 ID
     * @return 关联行
     */
    @Select("""
        SELECT id, task_id, case_id, is_delete, created_at, updated_at
        FROM task_case_relation
        WHERE task_id = #{taskId}
        """)
    List<TaskCaseRelation> selectAllByTaskIdIncludingDeleted(@Param("taskId") Long taskId);

    /**
     * 逻辑删除单条任务用例关联
     *
     * @param id 关联 ID
     */
    @Update("UPDATE task_case_relation SET is_delete = 1, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    void logicallyDeleteById(@Param("id") Long id);

    /**
     * 复活已逻辑删除的任务用例关联
     *
     * @param id 关联 ID
     */
    @Update("UPDATE task_case_relation SET is_delete = 0, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    void reviveById(@Param("id") Long id);
}