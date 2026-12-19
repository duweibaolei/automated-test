package com.dwl.dao.test_management.mapper.dataset;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.test_management.entity.CaseDataSetRelation;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 用例与测试数据集关联 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "用例与测试数据集关联 Mapper 接口")
@Mapper
public interface CaseDataSetRelationMapper extends BaseMapper<CaseDataSetRelation> {

    /**
     * 按用例 ID 查询全部数据集关联（含已逻辑删除的行）
     *
     * @param caseId 用例 ID
     * @return 数据集关联行
     */
    @Select("""
        SELECT id, case_id, data_set_id, is_delete, created_at, updated_at
        FROM case_data_set_relation
        WHERE case_id = #{caseId}
        """)
    List<CaseDataSetRelation> selectAllByCaseIdIncludingDeleted(@Param("caseId") Long caseId);

    /**
     * 逻辑删除单条数据集关联
     *
     * @param id 关联 ID
     * @return 影响行数
     */
    @Update("UPDATE case_data_set_relation SET is_delete = 1, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    int logicallyDeleteById(@Param("id") Long id);

    /**
     * 复活已逻辑删除的数据集关联
     *
     * @param id 关联 ID
     * @return 影响行数
     */
    @Update("UPDATE case_data_set_relation SET is_delete = 0, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    int reviveById(@Param("id") Long id);
}
