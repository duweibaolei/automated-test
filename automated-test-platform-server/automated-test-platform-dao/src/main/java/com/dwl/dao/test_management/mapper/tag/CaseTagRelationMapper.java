package com.dwl.dao.test_management.mapper.tag;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.dao.test_management.infrastructure.dto.CaseTagCountRow;
import com.dwl.model.domain.test_management.entity.CaseTagRelation;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 用例标签关联 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "用例标签关联 Mapper 接口")
@Mapper
public interface CaseTagRelationMapper extends BaseMapper<CaseTagRelation> {

    /**
     * 按用例 ID 查询全部标签关联（含已逻辑删除的行）
     * <p>
     * 自定义 SQL 不会被逻辑删除拦截，用于绑定与解绑时识别可复活的行。
     *
     * @param caseId 用例 ID
     * @return 标签关联行
     */
    @Select("""
        SELECT id, case_id, tag_id, is_delete, created_at, updated_at
        FROM case_tag_relation
        WHERE case_id = #{caseId}
        """)
    List<CaseTagRelation> selectAllByCaseIdIncludingDeleted(@Param("caseId") Long caseId);

    /**
     * 统计每个标签的绑定用例数
     * <p>
     * 一次聚合返回全部标签的计数，供标签列表避免逐标签查询。
     *
     * @return 标签计数行；无绑定的标签不返回
     */
    @Select("""
        SELECT tag_id, COUNT(*) AS case_count
        FROM case_tag_relation
        WHERE is_delete = 0
        GROUP BY tag_id
        """)
    List<CaseTagCountRow> selectCaseCounts();

    /**
     * 逻辑删除单条标签关联
     *
     * @param id 关联 ID
     * @return 影响行数
     */
    @Update("UPDATE case_tag_relation SET is_delete = 1, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    int logicallyDeleteById(@Param("id") Long id);

    /**
     * 复活已逻辑删除的标签关联
     *
     * @param id 关联 ID
     * @return 影响行数
     */
    @Update("UPDATE case_tag_relation SET is_delete = 0, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    int reviveById(@Param("id") Long id);
}
