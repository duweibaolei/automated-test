package com.dwl.dao.quality.infrastructure.repository;

import com.dwl.dao.common.repository.MyBatisAggregateRepository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.quality.mapper.DefectRecordMapper;
import com.dwl.model.domain.quality.aggregate.DefectRecord;
import com.dwl.model.domain.quality.repository.DefectRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

import static com.dwl.common.constant.common.BizNoConstant.SEQUENCE_FORMAT;
import static com.dwl.common.constant.quality.QualityConstant.DEFECT_NO_PREFIX;

/**
 * 缺陷记录仓储实现
 * <p>
 * 基础设施层，实现领域层的 DefectRecordRepository 接口；负责缺陷聚合根的读写与缺陷编号生成。
 *
 * @Author ByDWL
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class DefectRecordRepositoryImpl extends MyBatisAggregateRepository<DefectRecord, Long, DefectRecordMapper> implements DefectRecordRepository {

    /** 协作依赖：{@link DefectRecordMapper} */
    private final DefectRecordMapper defectRecordMapper;

    /**
     * 根据 ID 查找缺陷
     *
     * @param id 缺陷 ID
     * @return 缺陷聚合根，未找到返回 null
     */

    /**
     * 保存缺陷（新增或更新）
     *
     * @param defect 缺陷聚合根
     * @return 保存后的缺陷
     */

    /**
     * 根据 ID 删除缺陷（逻辑删除）
     *
     * @param id 缺陷 ID
     */

    /**
     * 判断缺陷是否存在
     *
     * @param id 缺陷 ID
     * @return 存在返回 true
     */

    /**
     * 生成下一个缺陷编号
     *
     * @return 形如 BUG-0001 的缺陷编号
     */
    @Override
    public String nextDefectNo() {
        Long maxNumber = defectRecordMapper.selectMaxDefectNoNumber(DEFECT_NO_PREFIX);
        long nextNumber = (Objects.isNull(maxNumber) ? 0L : maxNumber) + 1L;
        return DEFECT_NO_PREFIX + String.format(SEQUENCE_FORMAT, nextNumber);
    }

    /**
     * 获取 MyBatis-Plus 映射器
     *
     * @return DefectRecordMapper 映射器
     */
    @Override
    protected DefectRecordMapper mapper() {
        return defectRecordMapper;
    }
}
