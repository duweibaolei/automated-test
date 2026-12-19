/**
 * 数据字典类型，与后端 DictTypeVO / DictDataVO 对齐
 *
 * @Author ByDWL
 */
import type {EnableStatus, Id, PageQuery} from '@/types/common'

// 字典数据项，对应 DictDataVO
export interface DictDataItem {
    id: Id
    dictLabel: string
    dictValue: string
    sort: number
    status: EnableStatus
    remark?: string
}

// 字典类型，对应 DictTypeVO
export interface DictTypeItem {
    id: Id
    dictType: string
    dictName: string
    status: EnableStatus
    remark?: string
    createdAt?: string
    updatedAt?: string
    dataList?: DictDataItem[]
}

// 字典类型分页查询参数
export interface DictTypeQuery extends PageQuery {
    dictType?: string
    dictName?: string
    status?: EnableStatus
}

// 创建字典类型，对应 CreateDictTypeCommand
export interface DictTypeCreatePayload {
    dictType: string
    dictName: string
    status?: EnableStatus
    remark?: string
}

// 更新字典类型，对应 UpdateDictTypeCommand
export interface DictTypeUpdatePayload {
    dictType: string
    dictName: string
    status: EnableStatus
    remark?: string
}

// 保存字典数据，对应 SaveDictDataCommand
export interface DictDataSavePayload {
    dictTypeId: Id
    dictLabel: string
    dictValue: string
    sort?: number
    status?: EnableStatus
    remark?: string
}
