package com.dwl.dao.test_management.mapper.link;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dwl.model.domain.test_management.aggregate.BusinessLink;
import io.swagger.v3.oas.annotations.media.Schema;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 业务链路 Mapper 接口
 *
 * @Author ByDWL
 */
@Schema(description = "业务链路 Mapper 接口")
@Mapper
public interface BusinessLinkMapper extends BaseMapper<BusinessLink> {

    /**
     * 查询指定前缀下最大的链路编号流水号
     * <p>
     * 原生 SQL 不过滤 is_delete：逻辑删除的编号仍占用唯一键，必须参与最大值计算。
     *
     * @param prefix 链路编号前缀，如 BL-
     * @return 最大流水号，无记录返回 null
     */
    @Select("""
        SELECT MAX(CAST (SUBSTRING(link_no, 4) AS UNSIGNED))
        FROM business_link
        WHERE link_no LIKE CONCAT(#{prefix}, '%')
        """)
    Long selectMaxLinkNoNumber(@Param("prefix") String prefix);
}
