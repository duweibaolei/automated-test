package com.dwl.dao.test_management.mapper.testcase.scope;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.test_management.entity.CaseScopeRelation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 用例与影响范围匹配规则 Mapper 接口
 *
 * @Author ByDWL
 */
@Mapper
public interface CaseScopeRelationMapper extends BaseMapper<CaseScopeRelation> {

    /**
     * 按用例 ID 查询全部覆盖范围（含已逻辑删除的行）
     * <p>
     * 自定义 SQL 不会被逻辑删除拦截，用于差异同步时识别可复活的行。
     *
     * @param caseId 用例 ID
     * @return 覆盖范围行
     */
    @Select("""
        SELECT id, case_id, scope_type, scope_path_pattern, is_delete, created_at, updated_at
        FROM case_scope_relation
        WHERE case_id = #{caseId}
        """)
    List<CaseScopeRelation> selectAllByCaseIdIncludingDeleted(@Param("caseId") Long caseId);

    /**
     * 逻辑删除单条覆盖范围
     *
     * @param id 覆盖范围 ID
     */
    @Update("UPDATE case_scope_relation SET is_delete = 1, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    void logicallyDeleteById(@Param("id") Long id);

    /**
     * 复活已逻辑删除的覆盖范围
     *
     * @param id 覆盖范围 ID
     */
    @Update("UPDATE case_scope_relation SET is_delete = 0, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    void reviveById(@Param("id") Long id);
}