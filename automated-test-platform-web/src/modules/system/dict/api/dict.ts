/**
 * 字典管理接口
 *
 * @Author ByDWL
 */
import {systemResource} from '../../shared/action'

const dictResource = systemResource('dict')

// 分页查询字典类型
export function pageDictTypes(params: DictTypeQuery): Promise<PageResult<DictTypeItem>> {
    return dictResource.page(params)
}

// 查询字典类型详情（含数据项）
export function getDictType(id: Id): Promise<DictTypeItem> {
    return dictResource.detail(id)
}

// 创建字典类型
export function createDictType(payload: DictTypeCreatePayload): Promise<Id> {
    return dictResource.create(payload)
}

// 更新字典类型
export function updateDictType(id: Id, payload: DictTypeUpdatePayload): Promise<void> {
    return dictResource.update(id, payload)
}

// 删除字典类型
export function deleteDictType(id: Id): Promise<void> {
    return dictResource.remove(id)
}

// 新增字典数据
export function createDictData(typeId: Id, payload: DictDataSavePayload): Promise<void> {
    return dictResource.command('add_data', {id: typeId, data: payload})
}

// 删除字典数据
export function deleteDictData(typeId: Id, dataId: Id): Promise<void> {
    return dictResource.command('delete_data', {id: typeId, dataId})
}

// 按类型编码查询字典数据
export function listDictData(dictType: string): Promise<DictDataItem[]> {
    return dictResource.query('list', {dictType})
}
