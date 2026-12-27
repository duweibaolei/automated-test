package com.dwl.model.domain.test_management.repository;

import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.test_management.aggregate.CaseTag;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 用例标签仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层。
 *
 * @Author ByDWL
 */
@Schema(description = """
        用例标签仓储接口
        
        定义在领域层，实现在基础设施层。
        """)
public interface CaseTagRepository extends Repository<CaseTag, Long> {

    /**
     * 查询全部用例标签（按创建时间倒序）
     *
     * @return 用例标签列表
     */
    List<CaseTag> findAll();

    /**
     * 判断标签名称是否存在
     *
     * @param tagName 标签名称
     * @return 存在返回 true
     */
    boolean existsByTagName(String tagName);

    /**
     * 按标签名称查询用例标签
     *
     * @param tagName 标签名称
     * @return 用例标签，未找到返回 null
     */
    CaseTag findByTagName(String tagName);
}
