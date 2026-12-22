/**
 * 回归任务生成状态与提交
 * 职责：承载生成回归任务弹窗可见性、提交态与任务名载荷，成功后关闭弹窗并提示
 *
 * @Author ByDWL
 */
import type {Ref} from 'vue'
import {ref} from 'vue'
import {message} from 'ant-design-vue'
import {createRegressionTask} from '@/modules/analysis/shared/api'
import type {Id} from '@/types/common'

export function useRegressionTask(selectedId: Ref<Id | null>) {
    // 生成回归任务弹窗
    const regressionModalOpen = ref(false)
    const regressionSubmitting = ref(false)

    // 打开生成回归任务弹窗
    function openRegressionTask(): void {
        if (selectedId.value !== null) {
            regressionModalOpen.value = true
        }
    }

    /**
     * 按当前分析圈选用例生成待执行回归任务
     *
     * @param taskName 任务名称，留空时后端使用默认名称
     * @return 是否创建成功
     */
    async function submitRegressionTask(taskName: string): Promise<boolean> {
        if (selectedId.value === null) {
            return false
        }
        regressionSubmitting.value = true
        try {
            await createRegressionTask(selectedId.value, {
                taskName: taskName.trim() || undefined,
            })
            regressionModalOpen.value = false
            message.success('回归任务已创建，可在任务中心查看')
            return true
        } catch {
            // 统一错误提示由请求拦截器处理
            return false
        } finally {
            regressionSubmitting.value = false
        }
    }

    return {
        regressionModalOpen,
        regressionSubmitting,
        openRegressionTask,
        submitRegressionTask,
    }
}
