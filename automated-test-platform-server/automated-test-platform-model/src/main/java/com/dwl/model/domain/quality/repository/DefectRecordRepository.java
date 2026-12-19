package com.dwl.model.domain.quality.repository;

import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.quality.aggregate.DefectRecord;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 缺陷记录仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层；提供缺陷聚合根的存取与缺陷编号生成
 *
 * @Author ByDWL
 */
@Schema(description = """
        缺陷记录仓储接口
        
        定义在领域层，实现在基础设施层；提供缺陷聚合根的存取与缺陷编号生成
        """)
public interface DefectRecordRepository extends Repository<DefectRecord, Long> {

    /**
     * 生成下一个缺陷编号
     *
     * @return 形如 BUG-0001 的缺陷编号
     */
    String nextDefectNo();
}
