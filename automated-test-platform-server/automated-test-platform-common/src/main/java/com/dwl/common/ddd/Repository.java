package com.dwl.common.ddd;


import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;
import java.util.List;

/**
 * DDD 仓储接口
 * <p>
 * 仓储负责聚合根的持久化和检索，封装数据访问细节，仓储接口定义在领域层，实现
 * 在基础设施层，仓储只操作聚合根，不操作聚合内的实体。
 * 实现类不需要的能力可以不覆盖，但误调用未覆盖的方法会抛出 UnsupportedOperationException，
 * 避免静默返回空数据掩盖实现缺失。
 *
 * @Author ByDWL
 */
@Schema(description = """
        DDD 仓储接口
        
        仓储负责聚合根的持久化和检索，封装数据访问细节，仓储接口定义在领域层，实现
        在基础设施层，仓储只操作聚合根，不操作聚合内的实体。
        实现类不需要的能力可以不覆盖，但误调用未覆盖的方法会抛出 UnsupportedOperationException，
        避免静默返回空数据掩盖实现缺失。
        """)
public interface Repository<AR extends AggregateRoot<ID>, ID extends Serializable> {


    /**
     * 根据 ID 查找聚合根
     *
     * @param id 聚合根 ID
     * @return 聚合根，未找到则返回 null
     * @throws UnsupportedOperationException 仓储实现未提供该能力时抛出
     */
    default AR findById(ID id) {
        throw new UnsupportedOperationException("仓储未实现 findById");
    }

    /**
     * 保存聚合根（新增或更新）
     *
     * @param aggregateRoot 保存聚合根
     * @return 已保存的聚合根
     * @throws UnsupportedOperationException 仓储实现未提供该能力时抛出
     */
    default AR save(AR aggregateRoot) {
        throw new UnsupportedOperationException("仓储未实现 save");
    }

    /**
     * 根据 ID 删除聚合根（逻辑删除）
     *
     * @param id 聚合根 ID
     * @throws UnsupportedOperationException 仓储实现未提供该能力时抛出
     */
    default void deleteById(ID id) {
        throw new UnsupportedOperationException("仓储未实现 deleteById");
    }

    /**
     * 判断聚合根是否存在
     *
     * @param id 聚合根 ID
     * @return 如果存在则为真
     * @throws UnsupportedOperationException 仓储实现未提供该能力时抛出
     */
    default boolean existsById(ID id) {
        throw new UnsupportedOperationException("仓储未实现 existsById");
    }

    /**
     * 查询所有聚合根
     *
     * @return 聚合根列表
     * @throws UnsupportedOperationException 仓储实现未提供该能力时抛出
     */
    default List<AR> findAll() {
        throw new UnsupportedOperationException("仓储未实现 findAll");
    }
}
