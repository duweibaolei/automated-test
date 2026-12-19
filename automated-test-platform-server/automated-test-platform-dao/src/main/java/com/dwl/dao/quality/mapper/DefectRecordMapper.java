package com.dwl.dao.quality.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.quality.aggregate.DefectRecord;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 缺陷记录 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "缺陷记录 Mapper 接口")
@Mapper
public interface DefectRecordMapper extends BaseMapper<DefectRecord> {

    /**
     * 查询指定前缀下最大的缺陷编号流水号
     *
     * @param prefix 缺陷编号前缀，如 BUG-
     * @return 最大流水号，无记录返回 null
     */
    @Select("""
        SELECT MAX(CAST (SUBSTRING(defect_no, LENGTH(#{prefix}) + 1) AS UNSIGNED))
        FROM defect_record
        WHERE defect_no LIKE CONCAT(#{prefix}, '%')
        """)
    Long selectMaxDefectNoNumber(@Param("prefix") String prefix);
}
