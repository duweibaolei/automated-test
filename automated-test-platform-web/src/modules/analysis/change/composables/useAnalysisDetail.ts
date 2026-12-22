/**
 * 变更分析详情状态
 * 职责：承载选中分析 ID、详情数据、加载/失败态与详情请求序号，
 * 快速切换分析时丢弃旧响应，避免覆盖当前选择
 *
 * @Author ByDWL
 */
import {ref} from 'vue'
import {getChangeAnalysis} from '@/modules/analysis/shared/api'
import type {Id} from '@/types/common'
import type {ChangeAnalysisDetail} from '@/modules/analysis/shared/types'

export function useAnalysisDetail() {
    // 当前选中的分析 ID
    const selectedId = ref<Id | null>(null)
    // 详情数据
    const detail = ref<ChangeAnalysisDetail | null>(null)
    const detailLoading = ref(false)
    const detailError = ref(false)

    // 详情请求序号，避免快速切换时旧响应覆盖新选择
    let detailRequestSeq = 0

    async function selectAnalysis(id: Id): Promise<void> {
        selectedId.value = id
        detail.value = null
        detailError.value = false
        detailLoading.value = true
        const seq = ++detailRequestSeq
        try {
            const result = await getChangeAnalysis(id)
            if (seq === detailRequestSeq) {
                detail.value = result
            }
        } catch {
            if (seq === detailRequestSeq) {
                detailError.value = true
            }
        } finally {
            if (seq === detailRequestSeq) {
                detailLoading.value = false
            }
        }
    }

    function retryDetail(): void {
        if (selectedId.value !== null) {
            void selectAnalysis(selectedId.value)
        }
    }

    return {
        selectedId,
        detail,
        detailLoading,
        detailError,
        selectAnalysis,
        retryDetail,
    }
}
