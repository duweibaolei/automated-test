/**
 * 影响范围圈选状态与操作
 * 职责：承载圈选调整、人工新增弹窗的状态与提交载荷，以及行内删除人工范围、恢复自动结论；
 * 成功后通过刷新回调通知详情组件重新加载
 *
 * @Author ByDWL
 */
import type {MaybeRefOrGetter} from 'vue'
import {computed, reactive, ref, toValue} from 'vue'
import {message} from 'ant-design-vue'
import {SCOPE_TYPE_META} from '@/utils/status'
import type {Id, ScopeType, SelectOption} from '@/types/common'
import type {FieldSchema} from '@/components/schema/types'
import {
    addManualScope,
    removeManualScope,
    resetScopeSelection,
    updateScopeSelection,
} from '@/modules/analysis/shared/api'
import type {AffectedScope} from '@/modules/analysis/shared/types'
import type {ManualScopeFormState, ScopeSelectionFormState} from '../../config'
import {MANUAL_SCOPE_FORM_FIELDS} from '../../config'

// 圈选调整目标，记录范围 ID、本次选入方向与展示名称
export interface ScopeSelectionTarget {
    scopeId: string
    selected: boolean
    scopeName: string
}

export function useAnalysisScope(analysisIdSource: MaybeRefOrGetter<Id | undefined>, onRefresh: () => void) {
    // 圈选调整弹窗状态
    const selectionOpen = ref(false)
    const selectionSubmitting = ref(false)
    const selectionForm = reactive<ScopeSelectionFormState>({reason: ''})
    const selectionTarget = ref<ScopeSelectionTarget | null>(null)

    // 人工新增范围弹窗状态
    const manualOpen = ref(false)
    const manualSubmitting = ref(false)
    const manualForm = reactive<ManualScopeFormState>({
        scopeType: 'backend_api',
        scopeName: '',
        scopePath: '',
        reason: '',
    })

    const scopeTypeOptions: SelectOption<ScopeType>[] = (Object.keys(SCOPE_TYPE_META) as ScopeType[]).map((value) => ({
        value,
        label: SCOPE_TYPE_META[value].label,
    }))

    const manualScopeFields = computed<FieldSchema<ManualScopeFormState>[]>(() =>
        MANUAL_SCOPE_FORM_FIELDS.map((field) =>
            field.name === 'scopeType' ? {...field, options: scopeTypeOptions, props: {allowClear: false}} : field,
        ),
    )

    function openSelection(scope: AffectedScope, selected: boolean) {
        selectionTarget.value = {
            scopeId: String(scope.id),
            selected,
            scopeName: scope.scopeName,
        }
        selectionForm.reason = ''
        selectionOpen.value = true
    }

    async function submitSelection() {
        const analysisId = toValue(analysisIdSource)
        if (!analysisId || !selectionTarget.value) {
            return
        }
        selectionSubmitting.value = true
        try {
            await updateScopeSelection(String(analysisId), {
                items: [{scopeId: selectionTarget.value.scopeId, selected: selectionTarget.value.selected}],
                reason: selectionForm.reason || undefined,
            })
            selectionOpen.value = false
            message.success('圈选结果已更新')
            onRefresh()
        } finally {
            selectionSubmitting.value = false
        }
    }

    function openManual() {
        manualForm.scopeType = 'backend_api'
        manualForm.scopeName = ''
        manualForm.scopePath = ''
        manualForm.reason = ''
        manualOpen.value = true
    }

    async function submitManual() {
        const analysisId = toValue(analysisIdSource)
        if (!analysisId) {
            return
        }
        if (!manualForm.scopeName.trim() || !manualForm.scopePath.trim()) {
            message.warning('请填写范围名称与路径')
            return
        }
        manualSubmitting.value = true
        try {
            await addManualScope(String(analysisId), {
                scopeType: manualForm.scopeType,
                scopeName: manualForm.scopeName.trim(),
                scopePath: manualForm.scopePath.trim(),
                reason: manualForm.reason || undefined,
            })
            manualOpen.value = false
            message.success('人工范围已新增')
            onRefresh()
        } finally {
            manualSubmitting.value = false
        }
    }

    async function removeScope(scope: AffectedScope) {
        const analysisId = toValue(analysisIdSource)
        if (!analysisId) {
            return
        }
        await removeManualScope(String(analysisId), String(scope.id))
        message.success('人工范围已删除')
        onRefresh()
    }

    async function resetScope(scope: AffectedScope) {
        const analysisId = toValue(analysisIdSource)
        if (!analysisId) {
            return
        }
        await resetScopeSelection(String(analysisId), String(scope.id))
        message.success('已恢复自动结论')
        onRefresh()
    }

    return {
        selectionOpen,
        selectionSubmitting,
        selectionForm,
        selectionTarget,
        manualOpen,
        manualSubmitting,
        manualForm,
        manualScopeFields,
        openSelection,
        submitSelection,
        openManual,
        submitManual,
        removeScope,
        resetScope,
    }
}
