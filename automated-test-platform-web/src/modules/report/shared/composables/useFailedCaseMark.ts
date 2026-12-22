/**
 * 失败用例标记状态
 * 职责：维护失败原因标记弹窗，提交人工标记、触发 AI 根因分析后刷新失败用例
 *
 * @Author ByDWL
 */
import {analyzeFailedCaseRootCause as analyzeRootCauseApi, markFailedCase as markFailedCaseApi} from '../api'
import type {Ref} from 'vue'

/** 失败用例标记模块依赖的共享状态 */
export interface FailedCaseMarkDeps {
    // 当前报告
    currentReport: Ref<TestReport | null>
    // 报告失败用例列表，标记或分析完成后原地刷新
    failedCases: Ref<FailedCaseDetail[]>
    // 报告写操作统一加载态
    reportActionLoading: Ref<boolean>
}

export function useFailedCaseMark(deps: FailedCaseMarkDeps) {
    const {currentReport, failedCases, reportActionLoading} = deps

    // 失败原因标记弹窗
    const markModalOpen = ref(false)
    const markTarget = ref<FailedCaseDetail | null>(null)

    function openMarkModal(item: FailedCaseDetail): void {
        markTarget.value = item
        markModalOpen.value = true
    }

    // 标记失败原因
    async function submitMark(form: MarkFailureForm): Promise<void> {
        if (!currentReport.value || !markTarget.value) {
            return
        }
        reportActionLoading.value = true
        try {
            await markFailedCaseApi(currentReport.value.id, markTarget.value.executionId, {
                failureReason: form.reason,
                description: form.remark,
            })
            message.success('失败原因已标记')
            markModalOpen.value = false
            failedCases.value = await listFailedCases(currentReport.value.id)
        } catch {
            /* 统一错误提示由请求层输出 */
        } finally {
            reportActionLoading.value = false
        }
    }

    // 触发 AI 根因分析
    async function analyzeRootCause(item: FailedCaseDetail): Promise<void> {
        if (!currentReport.value) {
            return
        }
        reportActionLoading.value = true
        try {
            await analyzeRootCauseApi(currentReport.value.id, item.executionId)
            message.success('AI 根因分析完成')
            failedCases.value = await listFailedCases(currentReport.value.id)
        } catch {
            /* 统一错误提示由请求层输出 */
        } finally {
            reportActionLoading.value = false
        }
    }

    return {
        markModalOpen,
        markTarget,
        openMarkModal,
        submitMark,
        analyzeRootCause,
    }
}
