package com.dwl.dao.system.infrastructure.repository;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.system.mapper.dict.DictDataMapper;
import com.dwl.dao.system.mapper.dict.DictTypeMapper;
import com.dwl.model.domain.system.aggregate.DictType;
import com.dwl.model.domain.system.entity.DictData;
import com.dwl.model.domain.system.repository.DictTypeRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 字典类型仓储实现
 * <p>
 * 基础设施层，实现领域层定义的 DictTypeRepository 接口，保存时同时同步聚合内的 DictData 实体。
 *
 * @Author ByDWL
 */
@Schema(description = """
        字典类型仓储实现
        
        基础设施层，实现领域层定义的 DictTypeRepository 接口，保存时同时同步聚合内的 DictData 实体。
        """)
@RequiredArgsConstructor
@Repository
public class DictTypeRepositoryImpl implements DictTypeRepository {

    private final DictTypeMapper dictTypeMapper;
    private final DictDataMapper dictDataMapper;

    /**
     * 根据 ID 查找聚合根
     *
     * @param id 聚合根 ID
     * @return 聚合根，未找到返回 null
     */
    @Override
    public DictType findById(Long id) {
        DictType type = dictTypeMapper.selectById(id);
        if (Objects.nonNull(type)) {
            loadDictData(type);
        }
        return type;
    }

    /**
     * 根据字典类型编码查找字典类型（含数据项）
     *
     * @param dictType 字典类型编码
     * @return 字典类型可选值
     */
    @Override
    public Optional<DictType> findByDictType(String dictType) {
        LambdaQueryWrapper<DictType> wrapper = new LambdaQueryWrapper<DictType>()
                .eq(DictType::getDictType, dictType);
        return Optional.ofNullable(dictTypeMapper.selectOne(wrapper)).map(type -> {
            loadDictData(type);
            return type;
        });
    }

    /**
     * 判读字典类型编码是否存在
     *
     * @param dictType 字典类型编码
     * @return 存在返回 true
     */
    @Override
    public boolean existsByDictType(String dictType) {
        LambdaQueryWrapper<DictType> wrapper = new LambdaQueryWrapper<DictType>()
                .eq(DictType::getDictType, dictType);
        return dictTypeMapper.exists(wrapper);
    }

    /**
     * 查询所有字典类型（按创建时间倒序）
     *
     * @return 字典类型聚合根列表
     */
    @Override
    public List<DictType> findAll() {
        LambdaQueryWrapper<DictType> wrapper = new LambdaQueryWrapper<DictType>()
                .orderByDesc(DictType::getCreatedAt);
        return dictTypeMapper.selectList(wrapper);
    }

    /**
     * 保存字典类型及其数据项（聚合根整体持久）
     *
     * @param dictType 字典类型聚合根
     * @return 保存的字典类型聚合根
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public DictType save(DictType dictType) {
        // 主表新增或更新（ID 为空则新增）
        if (Objects.isNull(dictType.getId())) {
            dictTypeMapper.insert(dictType);
        } else {
            dictTypeMapper.updateById(dictType);
        }

        // 同步聚合内的数据项：有 ID 更新，无 ID 新增，数据库多余项删
        syncDictData(dictType);
        return dictType;
    }

    /**
     * 根据 ID 删除字典类型及其数据（逻辑删）
     *
     * @param id 字典类型 ID
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public void deleteById(Long id) {
        DictType dictType = dictTypeMapper.selectById(id);
        if (Objects.nonNull(dictType)) {
            dictTypeMapper.deleteById(id);
            LambdaQueryWrapper<DictData> wrapper = new LambdaQueryWrapper<DictData>()
                    .eq(DictData::getDictType, dictType.getDictType());
            dictDataMapper.delete(wrapper);
        }
    }

    /**
     * 判断字典类型是否存在
     *
     * @param id 字典类型 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return Objects.nonNull(dictTypeMapper.selectById(id));
    }

    /* ================================================================
     * 私有方法
     * ================================================================ */


    /**
     * 加载聚合内的数据项
     *
     * @param dictType 字典类型聚合根
     */
    private void loadDictData(DictType dictType) {
        LambdaQueryWrapper<DictData> wrapper = new LambdaQueryWrapper<DictData>()
                .eq(DictData::getDictType, dictType.getDictType())
                .orderByAsc(DictData::getSortOrder);
        List<DictData> dataList = dictDataMapper.selectList(wrapper);
        dictType.setDictDataList(new ArrayList<>(dataList));
    }

    /**
     * 同步聚合内的数据项（按 ID 差集处理）
     *
     * @param dictType 字典类型聚合根
     */
    private void syncDictData(DictType dictType) {
        List<DictData> dataList = dictType.getDictDataList();
        dataList.forEach(data -> {
            data.setDictType(dictType.getDictType());
            dictDataMapper.insertOrUpdate(data);
        });

        // 删除数据库中存在但是聚合内已移除的数据项（逻辑删除）
        List<Long> keepIds = dataList.stream()
                .map(DictData::getId)
                .filter(Objects::nonNull)
                .toList();
        LambdaQueryWrapper<DictData> deleteWrapper = new LambdaQueryWrapper<DictData>()
                .eq(DictData::getDictType, dictType.getDictType())
                .notIn(!keepIds.isEmpty(), DictData::getId, keepIds);
        dictDataMapper.delete(deleteWrapper);
    }

}
