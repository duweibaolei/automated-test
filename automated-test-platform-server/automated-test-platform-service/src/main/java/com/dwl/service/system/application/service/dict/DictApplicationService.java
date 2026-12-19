package com.dwl.service.system.application.service.dict;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.model.domain.system.aggregate.DictType;
import com.dwl.model.domain.system.entity.DictData;
import com.dwl.service.system.application.command.dict.*;
import com.dwl.service.system.application.handler.dict.*;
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
 * 字典应用服务
 * <p>
 * 系统管理域字典的应用服务入口，Controller 唯一依赖的对象
 * 负责编排 CommandHandler 和 QueryHandler 完成用例，不包含业务规则
 * 写操作走 CommandHandler, 读操作走 QueryHandler, CQRS 隔离
 *
 * @Author ByDWL
 */
@Schema(description = """
        字典应用服务
        
        系统管理域字典的应用服务入口，Controller 唯一依赖的对象
        负责编排 CommandHandler 和 QueryHandler 完成用例，不包含业务规则
        写操作走 CommandHandler, 读操作走 QueryHandler, CQRS 隔离
        """)
@Slf4j
@Service
@RequiredArgsConstructor
public class DictApplicationService implements ApplicationService {

    /* ============================================================
     *  命令处理器（写操作）
     * ============================================================ */
    private final CreateDictTypeCommandHandler createDictTypeCommandHandler;
    private final UpdateDictTypeCommandHandler updateDictTypeCommandHandler;
    private final DeleteDictTypeCommandHandler deleteDictTypeCommandHandler;
    private final AddDictDataCommandHandler addDictDataCommandHandler;
    private final DeleteDictDataCommandHandler deleteDictDataCommandHandler;

    /* ============================================================
     *  查询处理器（读操作）
     * ============================================================ */
    private final DictTypePageQueryHandler dictTypePageQueryHandler;
    private final DictTypeDetailQueryHandler dictTypeDetailQueryHandler;
    private final DictDataListQueryHandler dictDataListQueryHandler;

    /* ================================================================
     * 写操作
     * ================================================================ */

    /**
     * 创建字典类型
     *
     * @param command 创建字典类型命令
     * @return 新字典类型 ID
     */
    public Long createType(CreateDictTypeCommand command) {
        log.info("创建字典类型：dictType={}", command.get(DictType::getDictType));
        return createDictTypeCommandHandler.handle(command);
    }

    /**
     * 更新字典类型 (编码/名称/状态/备注)
     *
     * @param command 更新字典类型命令
     */
    public void updateType(UpdateDictTypeCommand command) {
        log.info("更新字典类型：dictTypeId={}", command.getDictTypeId());
        updateDictTypeCommandHandler.handle(command);
    }

    /**
     * 删除字典类型 (逻辑删除)
     *
     * @param command 删除字典类型命令
     */
    public void deleteType(DeleteDictTypeCommand command) {
        log.info("删除字典类型：dictTypeId={}", command.getDictTypeId());
        deleteDictTypeCommandHandler.handle(command);
    }

    /**
     * 新增字典数据
     *
     * @param command 保存字典数据命令
     */
    public void addData(SaveDictDataCommand command) {
        log.info("新增字典数据：dictTypeId={}，dictValue={}",
                command.getDictTypeId(), command.get(DictData::getDictValue));
        addDictDataCommandHandler.handle(command);
    }

    /**
     * 删除字典数据
     *
     * @param command 删除字典数据命令
     */
    public void deleteData(DeleteDictDataCommand command) {
        log.info("删除字典数据：dictTypeId={}，dictDataId={}",
                command.getDictTypeId(), command.getDictDataId());
        deleteDictDataCommandHandler.handle(command);
    }

    /* ================================================================
     * 读操作
     * ================================================================ */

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
