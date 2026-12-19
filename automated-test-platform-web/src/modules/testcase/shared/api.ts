/**
 * 测试管理接口
 *
 * @Author ByDWL
 */
import {CASE_ACTION} from '@/constants/testcase'
import {actionRequest} from '@/api/request'
import {createCrudApi} from '@/api/crud'

// 用例查询参数
export interface TestCaseQuery extends PageQuery {
    keyword?: string
    moduleName?: string
    status?: string
    priority?: string
    source?: string
    automationStatus?: string
}

// 测试用例动作编码类型
type CaseAction = (typeof CASE_ACTION)[keyof typeof CASE_ACTION]

// 执行测试用例统一动作
function executeCaseAction<T>(action: CaseAction, payload: unknown): Promise<T> {
    return actionRequest<T>(`testCase.${action}`, payload)
}

// 分页查询用例
export function pageTestCases(payload: TestCaseQuery): Promise<PageResult<TestCase>> {
    return executeCaseAction<PageResult<TestCase>>(CASE_ACTION.PAGE, payload)
}

// 查询用例详情（含覆盖范围）
export function getTestCase(caseId: Id): Promise<TestCaseDetail> {
    return executeCaseAction<TestCaseDetail>(CASE_ACTION.DETAIL, {caseId})
}

// 创建用例
export function createTestCase(payload: CreateTestCasePayload): Promise<Id> {
    return executeCaseAction<Id>(CASE_ACTION.CREATE, payload)
}

// 更新用例
export function updateTestCase(caseId: Id, payload: UpdateTestCasePayload): Promise<void> {
    return executeCaseAction<void>(CASE_ACTION.UPDATE, {...payload, caseId})
}

// 删除用例（逻辑删除）
export function deleteTestCase(caseId: Id): Promise<void> {
    return executeCaseAction<void>(CASE_ACTION.DELETE, {caseId})
}

// AI 生成用例：preview=true 仅预览，false 落库预览草稿
export function generateTestCases(payload: GenerateTestCasesPayload): Promise<TestCaseGenerationResult> {
    return executeCaseAction<TestCaseGenerationResult>(CASE_ACTION.GENERATE, payload)
}

// 合并 AI 建议到已有用例（仅 manual/hybrid，步骤整体替换）
export function mergeGeneratedCase(caseId: Id, payload: MergeGeneratedCasePayload): Promise<void> {
    return executeCaseAction<void>(CASE_ACTION.MERGE_GENERATED, {...payload, caseId})
}

// 导入外部用例，preview 控制仅校验或正式落库
function importCaseFile(formData: FormData, preview: boolean): Promise<TestCaseImportResult> {
    formData.set('action', 'testCase.importTestCases')
    formData.set('preview', String(preview))
    return request<TestCaseImportResult>({
        url: '/atp/actions',
        method: 'POST',
        data: formData,
    })
}

// 预览外部用例导入结果：逐行校验与同名分类，不落库
export function previewImportCases(formData: FormData): Promise<TestCaseImportResult> {
    return importCaseFile(formData, true)
}

// 确认导入外部用例：只落库有效且无同名冲突的行
export function importCases(formData: FormData): Promise<TestCaseImportResult> {
    return importCaseFile(formData, false)
}

// 下载导入模板；通过 http 实例携带认证头，避免裸链接丢失 Token
export async function downloadTestCaseImportTemplate(format: CaseImportFormat): Promise<Blob> {
    const response = await http.post<Blob>(
        '/atp/actions',
        {
            action: 'testCase.downloadImportTemplate',
            payload: {format},
        },
        {
            responseType: 'blob',
        },
    )
    return response.data
}

// 维护用例关联关系
function maintainCaseRelation<T>(
    target: 'tag' | 'link' | 'dataSet',
    operation: 'batch_bind' | 'bind' | 'unbind' | 'clear',
    payload: Record<string, unknown>,
): Promise<T> {
    return executeCaseAction<T>(CASE_ACTION.RELATION, {target, operation, ...payload})
}

// 绑定用例标签（追加，重复绑定幂等）
export function bindCaseTags(caseId: Id, tagIds: Id[]): Promise<void> {
    return maintainCaseRelation<void>('tag', 'bind', {caseId, tagIds})
}

// 跨用例批量绑定标签（追加，重复绑定幂等）
export function batchBindCaseTags(caseIds: Id[], tagIds: Id[]): Promise<number> {
    return maintainCaseRelation<number>('tag', 'batch_bind', {caseIds, tagIds})
}

// 解绑单个用例标签
export function unbindCaseTag(caseId: Id, tagId: Id): Promise<void> {
    return maintainCaseRelation<void>('tag', 'unbind', {caseId, tagId})
}

// 清空用例标签
export function clearCaseTags(caseId: Id): Promise<void> {
    return maintainCaseRelation<void>('tag', 'clear', {caseId})
}

// 绑定用例链路（追加，重复绑定幂等）
export function bindCaseLinks(caseId: Id, linkIds: Id[]): Promise<void> {
    return maintainCaseRelation<void>('link', 'bind', {caseId, linkIds})
}

// 解绑单个用例链路
export function unbindCaseLink(caseId: Id, linkId: Id): Promise<void> {
    return maintainCaseRelation<void>('link', 'unbind', {caseId, linkId})
}

// 清空用例链路
export function clearCaseLinks(caseId: Id): Promise<void> {
    return maintainCaseRelation<void>('link', 'clear', {caseId})
}

// 绑定用例测试数据集（追加，重复绑定幂等）
export function bindCaseDataSets(caseId: Id, dataSetIds: Id[]): Promise<void> {
    return maintainCaseRelation<void>('dataSet', 'bind', {caseId, dataSetIds})
}

// 解绑单个用例测试数据集
export function unbindCaseDataSet(caseId: Id, dataSetId: Id): Promise<void> {
    return maintainCaseRelation<void>('dataSet', 'unbind', {caseId, dataSetId})
}

// 清空用例测试数据集
export function clearCaseDataSets(caseId: Id): Promise<void> {
    return maintainCaseRelation<void>('dataSet', 'clear', {caseId})
}

// 查询用例步骤
export function listCaseSteps(caseId: Id): Promise<CaseStep[]> {
    return executeCaseAction<CaseStep[]>(CASE_ACTION.LIST_STEPS, {caseId})
}

// 查询用例版本列表
export function listCaseVersions(caseId: Id): Promise<CaseVersion[]> {
    return executeCaseAction<CaseVersion[]>(CASE_ACTION.LIST_VERSIONS, {caseId})
}

// 回滚用例到指定历史版本，expectedVersion 为读取时的当前版本
export function rollbackCaseVersion(caseId: Id, version: number, expectedVersion?: number): Promise<void> {
    return executeCaseAction<void>(CASE_ACTION.ROLLBACK_VERSION, {caseId, version, expectedVersion})
}

// 维护用例步骤
function maintainCaseStep<T>(operation: 'create' | 'update' | 'delete' | 'reorder', payload: unknown): Promise<T> {
    return executeCaseAction<T>(CASE_ACTION.STEP, {operation, ...(payload as Record<string, unknown>)})
}

// 新增用例步骤，返回新步骤 ID
export function createCaseStep(caseId: Id, payload: CaseStepPayload): Promise<Id> {
    return maintainCaseStep<Id>('create', {...payload, caseId})
}

// 更新用例步骤
export function updateCaseStep(caseId: Id, stepId: Id, payload: CaseStepPayload): Promise<void> {
    return maintainCaseStep<void>('update', {...payload, caseId, stepId})
}

// 删除用例步骤
export function deleteCaseStep(caseId: Id, stepId: Id): Promise<void> {
    return maintainCaseStep<void>('delete', {caseId, stepId})
}

// 调整用例步骤顺序，stepIds 的列表下标即目标顺序
export function reorderCaseSteps(caseId: Id, stepIds: Id[]): Promise<void> {
    return maintainCaseStep<void>('reorder', {caseId, stepIds})
}

// 业务链路资源客户端
export const businessLinkApi = createCrudApi<BusinessLink[], CreateBusinessLinkPayload, UpdateBusinessLinkPayload>(
    'businessLink',
)

// 按变更分析重建业务链路节点
export function rebuildBusinessLink(id: Id, analysisId: Id): Promise<number> {
    return actionRequest<number>('businessLink.rebuildBusinessLink', {id, analysisId})
}

// 页面元素资源客户端
export const pageElementApi = createCrudApi<PageElement[], CreatePageElementPayload, UpdatePageElementPayload>(
    'pageElement',
)

// 用例标签资源客户端
export const caseTagApi = createCrudApi<CaseTag[], CreateCaseTagPayload, UpdateCaseTagPayload>('caseTag')

// 测试数据集资源客户端
export const testDataSetApi = createCrudApi<TestDataSet[], CreateTestDataSetPayload, UpdateTestDataSetPayload>(
    'testDataSet',
)
