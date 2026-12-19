package com.dwl.dao.test_management.mapper.link;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.test_management.entity.CaseLinkRelation;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 用例与链路关联 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "用例与链路关联 Mapper 接口")
@Mapper
public interface CaseLinkRelationMapper extends BaseMapper<CaseLinkRelation> {

    /**
     * 按用例 ID 查询全部链路关联（含已逻辑删除的行）
     * <p>
     * 自定义 SQL 不会被逻辑删除拦截，用于绑定与解绑时识别可复活的行。
     *
     * @param caseId 用例 ID
     * @return 链路关联行
     */
    @Select("""
        SELECT id, case_id, link_id, is_delete, created_at, updated_at
        FROM case_link_relation
        WHERE case_id = #{caseId}
        """)
    List<CaseLinkRelation> selectAllByCaseIdIncludingDeleted(@Param("caseId") Long caseId);

    /**
     * 逻辑删除单条链路关联
     *
     * @param id 关联 ID
     * @return 影响行数
     */
    @Update("UPDATE case_link_relation SET is_delete = 1, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    int logicallyDeleteById(@Param("id") Long id);

    /**
     * 复活已逻辑删除的链路关联
     *
     * @param id 关联 ID
     * @return 影响行数
     */
    @Update("UPDATE case_link_relation SET is_delete = 0, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    int reviveById(@Param("id") Long id);
}
