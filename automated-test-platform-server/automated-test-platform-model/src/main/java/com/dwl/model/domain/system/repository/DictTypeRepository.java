package com.dwl.model.domain.system.repository;


import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.system.aggregate.DictType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Optional;

/**
 * 字典类型仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层 DictTypeRepositoryImpl，仓储只操作 DictType 聚合
 * 根，负责聚合根（包含 DictData 实体）的持久化和检索。
 * 需要注意的是：仓储接口返回的是聚合根，不是数据库的实体对象。
 *
 * @Author ByDWL
 */
@Schema(description = """
        字典类型仓储接口
        
        定义在领域层，实现在基础设施层 DictTypeRepositoryImpl，仓储只操作 DictType 聚合
        根，负责聚合根（包含 DictData 实体）的持久化和检索。
        需要注意的是：仓储接口返回的是聚合根，不是数据库的实体对象。
        """)
public interface DictTypeRepository extends Repository<DictType, Long> {

    /**
     * 根据 ID 查找聚合根
     *
     * @param id 聚合根 ID
     * @return 字典类型聚合根，未找到则返回 null
     */
    DictType findById(Long id);

    /**
     * 根据字典类型编码查找字典类型
     *
     * @param dictType 字典类型编码
     * @return 字典类型聚合根可选值，未找到则为空 Optional
     */
    Optional<DictType> findByDictType(String dictType);

    /**
     * 判断字典类型编码是否存在
     *
     * @param dictType 字典类型编码
     * @return 存在返回 true
     */
    boolean existsByDictType(String dictType);

    /**
     * 根据 ID 删除字典类型及其数据（逻辑删）
     *
     * @param id 字典类型 ID
     */
    void deleteById(Long id);
}
