package com.dwl.service.system.application.service.dict;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.system.application.command.dict.CreateDictTypeCommand;
import com.dwl.service.system.application.command.dict.DeleteDictDataCommand;
import com.dwl.service.system.application.command.dict.DeleteDictTypeCommand;
import com.dwl.service.system.application.command.dict.SaveDictDataCommand;
import com.dwl.service.system.application.command.dict.UpdateDictTypeCommand;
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
 * 系统管理域字典的应用服务入口，Controller 唯一依赖的对象；写操作委托
 * {@link DictCommandService}，读操作委托 {@link DictQueryService}
 *
 * @Author ByDWL
 */
@Schema(description = """
        字典应用服务
        
        系统管理域字典的应用服务入口，Controller 唯一依赖的对象；写操作委托 DictCommandService，读操作委托 DictQueryService
        """)
@Slf4j
@Service
@RequiredArgsConstructor
public class DictApplicationService implements ApplicationService {

    /** 协作依赖：{@link DictCommandService} */
    private final DictCommandService dictCommandService;
    /** 协作依赖：{@link DictQueryService} */
    private final DictQueryService dictQueryService;

    /**
     * 创建字典类型
     *
     * @param command 创建字典类型命令
     * @return 新字典类型 ID
     */
    public Long createType(CreateDictTypeCommand command) {
        return dictCommandService.createType(command);
    }

    /**
     * 更新字典类型 (编码/名称/状态/备注)
     *
     * @param command 更新字典类型命令
     */
    public void updateType(UpdateDictTypeCommand command) {
        dictCommandService.updateType(command);
    }

    /**
     * 删除字典类型 (逻辑删除)
     *
     * @param command 删除字典类型命令
     */
    public void deleteType(DeleteDictTypeCommand command) {
        dictCommandService.deleteType(command);
    }

    /**
     * 新增字典数据
     *
     * @param command 保存字典数据命令
     */
    public void addData(SaveDictDataCommand command) {
        dictCommandService.addData(command);
    }

    /**
     * 删除字典数据
     *
     * @param command 删除字典数据命令
     */
    public void deleteData(DeleteDictDataCommand command) {
        dictCommandService.deleteData(command);
    }

    /**
     * 查询字典类型详情 (含数据项列表)
     *
     * @param query 字典类型详情查询
     * @return 字典类型详情 VO
     */
    public DictTypeVO getDetail(DictTypeDetailQuery query) {
        return dictQueryService.getDetail(query);
    }

    /**
     * 分页查询字典类型
     *
     * @param query 字典类型分页查询
     * @return 分页字典类型列表
     */
    public PageResult<DictTypeVO> page(DictTypePageQuery query) {
        return dictQueryService.page(query);
    }

    /**
     * 查询字典数据列表
     *
     * @param query 字典数据列表查询
     * @return 字典数据列表
     */
    public List<DictDataVO> listData(DictDataListQuery query) {
        return dictQueryService.listData(query);
    }
}