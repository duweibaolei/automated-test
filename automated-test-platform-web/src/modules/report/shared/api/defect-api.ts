/**
 * 缺陷记录查询、录入、编辑与状态流转接口。
 *
 * @Author ByDWL
 */
import {actionRequest} from '@/api/request'
import {createCrudApi} from '@/api/crud'
import {DEFECT_STATUS} from '@/constants/status'
import type {Id, PageQuery, PageResult} from '@/types/common'
import type {BackendDefect} from '../backend-types'
import type {DefectRecord, DefectSeverity, DefectStatus} from '../report-types'

/** 缺陷查询参数 */
export interface DefectQuery extends PageQuery {
    reportId?: Id
    status?: DefectStatus
    severity?: DefectSeverity
}

/** 缺陷录入 / 编辑载荷 */
export interface DefectPayload {
    defectTitle: string
    severity: DefectSeverity
    description?: string
    executionId?: Id
    caseId?: Id
    reportId?: Id
}

/** 缺陷通用资源客户端 */
const defectCrudApi = createCrudApi<PageResult<BackendDefect>, DefectPayload, DefectPayload, DefectQuery>('defect')

/** 分页查询缺陷 */
export async function pageDefects(query: DefectQuery): Promise<PageResult<DefectRecord>> {
    const result = await defectCrudApi.list(query)
    return {
        ...result,
        data: result.data.map(toDefectRecord),
    }
}

/** 录入缺陷 */
export async function createDefect(payload: DefectPayload): Promise<Id> {
    return defectCrudApi.create(payload)
}

/** 编辑缺陷 */
export async function updateDefect(id: Id, payload: DefectPayload): Promise<void> {
    await defectCrudApi.update(id, payload)
}

/** 解决缺陷 */
export async function resolveDefect(id: Id): Promise<void> {
    await transitionDefect(id, 'resolve')
}

/** 关闭缺陷 */
export async function closeDefect(id: Id): Promise<void> {
    await transitionDefect(id, 'close')
}

/** 重新打开缺陷 */
export async function reopenDefect(id: Id): Promise<void> {
    await transitionDefect(id, 'reopen')
}

/** 删除缺陷 */
export async function deleteDefect(id: Id): Promise<void> {
    await defectCrudApi.delete(id)
}

/** 缺陷状态流转：resolve、close、reopen */
function transitionDefect(id: Id, operation: 'resolve' | 'close' | 'reopen'): Promise<void> {
    return actionRequest<void>('defect.transition', {id, operation})
}

/** 后端缺陷 → 页面缺陷 */
function toDefectRecord(defect: BackendDefect): DefectRecord {
    return {
        id: defect.id,
        defectNo: defect.defectNo,
        defectTitle: defect.defectTitle,
        severity: (defect.severity ?? 'major') as DefectSeverity,
        description: defect.description ?? undefined,
        executionId: defect.executionId ?? undefined,
        caseId: defect.caseId ?? undefined,
        caseNo: defect.caseNo ?? undefined,
        commitId: defect.commitId ?? undefined,
        reportId: defect.reportId ?? undefined,
        status: (defect.status ?? DEFECT_STATUS.OPEN) as DefectStatus,
        createdBy: defect.createdBy == null ? undefined : String(defect.createdBy),
        resolvedBy: defect.resolvedBy == null ? undefined : String(defect.resolvedBy),
        resolvedAt: defect.resolvedAt ?? undefined,
        createdAt: defect.createdAt ?? '',
    }
}
