/**
 * 风险等级调整状态与提交
 * 职责：承载调整弹窗可见性、提交态与载荷组装；成功后关闭弹窗、提示并触发编排入口刷新
 *
 * @Author ByDWL
 */
import type {Ref} from 'vue'
import {ref} from 'vue'
import {message} from 'ant-design-vue'
import {adjustRiskLevel} from '@/modules/analysis/shared/api'
import type {Id} from '@/types/common'
import type {RiskAdjustForm} from '../types'

export function useRiskAdjust(selectedId: Ref<Id | null>, onAdjusted: () => Promise<void> | void) {
    // 风险等级调整弹窗
    const riskModalOpen = ref(false)
    const riskAdjustSubmitting = ref(false)

    function openRiskAdjust(): void {
        if (selectedId.value !== null) {
            riskModalOpen.value = true
        }
    }

    async function submitRiskAdjust(form: RiskAdjustForm): Promise<boolean> {
        if (selectedId.value === null || form.riskLevelManual === undefined) {
            return false
        }
        riskAdjustSubmitting.value = true
        try {
            await adjustRiskLevel(selectedId.value, {
                riskLevelManual: form.riskLevelManual,
                riskAdjustReason: form.riskAdjustReason.trim() || undefined,
            })
            riskModalOpen.value = false
            message.success('风险等级已更新')
            await onAdjusted()
            return true
        } catch {
            // 统一错误提示由请求拦截器处理
            return false
        } finally {
            riskAdjustSubmitting.value = false
        }
    }

    return {
        riskModalOpen,
        riskAdjustSubmitting,
        openRiskAdjust,
        submitRiskAdjust,
    }
}
