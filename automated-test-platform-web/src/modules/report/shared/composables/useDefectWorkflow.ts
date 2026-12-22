/**
 * 缺陷闭环工作流状态
 * 职责：维护缺陷列表加载与录入、编辑、流转弹窗，执行解决、关闭、重开与删除动作
 *
 * @Author ByDWL
 */
import {
    closeDefect as closeDefectApi,
    createDefect as createDefectApi,
    deleteDefect as deleteDefectApi,
    pageDefects as pageDefectsApi,
    reopenDefect as reopenDefectApi,
    resolveDefect as resolveDefectApi,
    updateDefect as updateDefectApi,
} from '../api'
import type {Ref} from 'vue'

/** 缺陷工作流模块依赖的共享状态 */
export interface DefectWorkflowDeps {
    // 当前报告
    currentReport: Ref<TestReport | null>
    // 当前报告失败用例，录入缺陷时按用例编号补充用例与执行 ID
    failedCases: Ref<FailedCaseDetail[]>
    // 当前报告缺陷列表
    defects: Ref<DefectRecord[]>
    // 报告写操作统一加载态
    reportActionLoading: Ref<boolean>
}

export function useDefectWorkflow(deps: DefectWorkflowDeps) {
    const {currentReport, failedCases, defects, reportActionLoading} = deps

    // 缺陷录入/编辑与流转弹窗状态
    const createDefectOpen = ref(false)
    const defectCaseNo = ref<string>()
    const defectEditTarget = ref<DefectRecord | null>(null)
    const flowModalOpen = ref(false)
    const flowTarget = ref<DefectRecord | null>(null)

    // 加载当前报告的缺陷列表
    async function loadDefects(reportId: Id): Promise<void> {
        try {
            const page = await pageDefectsApi({reportId, pageNum: FIRST_PAGE_NUM, pageSize: RECENT_HISTORY_PAGE_SIZE})
            defects.value = page.data
        } catch {
            defects.value = []
        }
    }

    // 刷新当前报告的缺陷列表
    async function refreshDefects(): Promise<void> {
        if (!currentReport.value) {
            defects.value = []
            return
        }
        await loadDefects(currentReport.value.id)
    }

    // 打开缺陷录入弹窗
    function openDefectModal(caseNo?: string): void {
        defectCaseNo.value = caseNo
        defectEditTarget.value = null
        createDefectOpen.value = true
    }

    // 打开缺陷编辑弹窗
    function openDefectEdit(item: DefectRecord): void {
        defectEditTarget.value = item
        defectCaseNo.value = item.caseNo
        createDefectOpen.value = true
    }

    // 录入缺陷
    async function submitDefect(form: CreateDefectForm): Promise<void> {
        reportActionLoading.value = true
        try {
            const matched = failedCases.value.find((item) => item.caseNo === form.caseNo)
            await createDefectApi({
                defectTitle: form.title,
                severity: form.severity,
                description: form.description,
                caseId: matched?.caseId,
                executionId: matched?.executionId,
                reportId: currentReport.value?.id,
            })
            message.success('缺陷已录入')
            createDefectOpen.value = false
            await refreshDefects()
        } catch {
            /* 统一错误提示由请求层输出 */
        } finally {
            reportActionLoading.value = false
        }
    }

    // 编辑缺陷
    async function submitDefectEdit(form: CreateDefectForm): Promise<void> {
        if (!defectEditTarget.value) {
            return
        }
        reportActionLoading.value = true
        try {
            await updateDefectApi(defectEditTarget.value.id, {
                defectTitle: form.title,
                severity: form.severity,
                description: form.description,
            })
            message.success('缺陷已更新')
            createDefectOpen.value = false
            await refreshDefects()
        } catch {
            /* 统一错误提示由请求层输出 */
        } finally {
            reportActionLoading.value = false
        }
    }

    // 打开缺陷流转弹窗
    function openFlowModal(item?: DefectRecord): void {
        if (!item) {
            return
        }
        flowTarget.value = item
        flowModalOpen.value = true
    }

    // 解决缺陷
    async function submitFlow(): Promise<void> {
        if (!flowTarget.value) {
            return
        }
        reportActionLoading.value = true
        try {
            await resolveDefectApi(flowTarget.value.id)
            message.success('缺陷已标记为已解决')
            flowModalOpen.value = false
            await refreshDefects()
        } catch {
            /* 统一错误提示由请求层输出 */
        } finally {
            reportActionLoading.value = false
        }
    }

    // 关闭缺陷
    async function closeDefect(item?: DefectRecord): Promise<void> {
        if (!item) {
            return
        }
        try {
            await closeDefectApi(item.id)
            message.success('缺陷已关闭')
            await refreshDefects()
        } catch {
            /* 统一错误提示由请求层输出 */
        }
    }

    // 重新打开缺陷
    async function reopenDefect(item?: DefectRecord): Promise<void> {
        if (!item) {
            return
        }
        try {
            await reopenDefectApi(item.id)
            message.success('缺陷已重新打开')
            await refreshDefects()
        } catch {
            /* 统一错误提示由请求层输出 */
        }
    }

    // 删除缺陷
    async function removeDefect(item?: DefectRecord): Promise<void> {
        if (!item) {
            return
        }
        try {
            await deleteDefectApi(item.id)
            message.success('缺陷已删除')
            await refreshDefects()
        } catch {
            /* 统一错误提示由请求层输出 */
        }
    }

    return {
        loadDefects,
        refreshDefects,
        createDefectOpen,
        defectCaseNo,
        defectEditTarget,
        flowModalOpen,
        flowTarget,
        openDefectModal,
        openDefectEdit,
        submitDefect,
        submitDefectEdit,
        openFlowModal,
        submitFlow,
        closeDefect,
        reopenDefect,
        removeDefect,
    }
}
