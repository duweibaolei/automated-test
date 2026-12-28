package com.dwl.dao.common.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.common.ddd.AggregateRoot;
import com.dwl.common.ddd.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.util.List;
import java.util.Objects;

/**
 * MyBatis-Plus 聚合根仓储基类
 * <p>
 * 统一提供基于主键的查询、保存、删除、存在性判断与全量查询实现，
 * 子类只需提供 MyBatis-Plus 映射器并覆盖需要同步聚合子实体的定制方法。
 *
 * @param <AR> 聚合根类型
 * @param <ID> 聚合根主键类型
 * @param <M>  MyBatis-Plus 映射器类型
 * @Author ByDWL
 */
public abstract class MyBatisAggregateRepository<AR extends AggregateRoot<ID>,
        ID extends Serializable, M extends BaseMapper<AR>> implements Repository<AR, ID> {

    /**
     * 获取聚合根对应的 MyBatis-Plus 映射器
     *
     * @return 映射器
     */
    protected abstract M mapper();

    /**
     * 根据 ID 查找聚合根
     *
     * @param id 聚合根 ID
     * @return 聚合根，未找到返回 null
     */
    @Override
    public AR findById(ID id) {
        return mapper().selectById(id);
    }

    /**
     * 保存聚合根（新增或更新）
     *
     * @param aggregateRoot 聚合根
     * @return 保存后的聚合根
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AR save(AR aggregateRoot) {
        mapper().insertOrUpdate(aggregateRoot);
        return aggregateRoot;
    }

    /**
     * 根据 ID 删除聚合根
     *
     * @param id 聚合根 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(ID id) {
        mapper().deleteById(id);
    }

    /**
     * 判断聚合根是否存在
     *
     * @param id 聚合根 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(ID id) {
        return Objects.nonNull(mapper().selectById(id));
    }

    /**
     * 查询全部聚合根
     *
     * @return 聚合根列表
     */
    @Override
    public List<AR> findAll() {
        return mapper().selectList(null);
    }
}