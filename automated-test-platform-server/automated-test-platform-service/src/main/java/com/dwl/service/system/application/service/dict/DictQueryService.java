package com.dwl.service.system.application.service.dict;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.system.application.handler.dict.query.DictDataListQueryHandler;
import com.dwl.service.system.application.handler.dict.query.DictTypeDetailQueryHandler;
import com.dwl.service.system.application.handler.dict.query.DictTypePageQueryHandler;
import com.dwl.service.system.application.query.dict.DictDataListQuery;
import com.dwl.service.system.application.query.dict.DictTypeDetailQuery;
import com.dwl.service.system.application.query.dict.DictTypePageQuery;
import com.dwl.service.system.application.vo.dict.DictDataVO;
import com.dwl.service.system.application.vo.dict.DictTypeVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 字典查询应用服务
 * <p>
 * 负责字典类型与字典数据查询的 QueryHandler 编排，不包含业务规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        字典查询应用服务
        
        负责字典类型与字典数据查询的 QueryHandler 编排，不包含业务规则
        """)
public class DictQueryService implements ApplicationService {

    /** 协作依赖：{@link DictTypePageQueryHandler} */
    private final DictTypePageQueryHandler dictTypePageQueryHandler;
    /** 协作依赖：{@link DictTypeDetailQueryHandler} */
    private final DictTypeDetailQueryHandler dictTypeDetailQueryHandler;
    /** 协作依赖：{@link DictDataListQueryHandler} */
    private final DictDataListQueryHandler dictDataListQueryHandler;

    /**
     * 查询字典类型详情 (含数据项列表)
     *
     * @param query 字典类型详情查询
     * @return 字典类型详情 VO
     */
    public DictTypeVO getDetail(DictTypeDetailQuery query) {
        log.info("查询字典类型详情：dictTypeId={}", query.getDictTypeId());
        return dictTypeDetailQueryHandler.handle(query);
    }

    /**
     * 分页查询字典类型
     *
     * @param query 字典类型分页查询
     * @return 分页字典类型列表
     */
    public PageResult<DictTypeVO> page(DictTypePageQuery query) {
        log.info("分页查询字典类型：dictType={}，dictName={}，status={}",
                query.getDictType(), query.getDictName(), query.getStatus());
        return dictTypePageQueryHandler.handle(query);
    }

    /**
     * 查询字典数据列表
     *
     * @param query 字典数据列表查询
     * @return 字典数据列表
     */
    public List<DictDataVO> listData(DictDataListQuery query) {
        log.info("查询字典数据列表：dictType={}", query.getDictType());
        return dictDataListQueryHandler.handle(query);
    }
}