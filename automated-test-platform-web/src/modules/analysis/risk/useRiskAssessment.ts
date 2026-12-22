/**
 * 风险评估列表状态与面板筛选桥接
 * 职责：承载风险评估分页、筛选与失败态，数据全部来自后端；
 * useRiskAssessmentFilter 负责面板 v-model 到筛选表单模型/字段的组装
 *
 * @Author ByDWL
 */
import type {MaybeRefOrGetter, Ref} from 'vue'
import {computed, reactive, toValue} from 'vue'
import type {Id, SelectOption} from '@/types/common'
import type {RiskLevel} from '../shared/types'
import type {RiskFilterState} from './config'
import {createRiskFilterFields} from './config'

export function useRiskAssessment() {
    const {loading, total, pageNum, pageSize, resetPage, applyPager} = usePagedList(RISK_PAGE_SIZE)

    const assessments = ref<RiskAssessment[]>([])
    const error = ref(false)
    const repoId = ref<Id | undefined>()
    const branch = ref('')
    const riskLevelFilter = ref<'all' | RiskLevel>(FILTER_ALL_VALUE)

    let requestSeq = 0

    async function load(): Promise<void> {
        loading.value = true
        error.value = false
        const seq = ++requestSeq
        try {
            const result = await pageRiskAssessments({
                pageNum: pageNum.value,
                pageSize: pageSize.value,
                repoId: repoId.value,
                branch: branch.value.trim() || undefined,
                riskLevel: riskLevelParam(riskLevelFilter.value),
            })
            if (seq === requestSeq) {
                assessments.value = result.data
                total.value = result.total
            }
        } catch {
            if (seq === requestSeq) {
                assessments.value = []
                total.value = 0
                error.value = true
            }
        } finally {
            if (seq === requestSeq) {
                loading.value = false
            }
        }
    }

    function search(): void {
        resetPage()
        void load()
    }

    function reset(): void {
        repoId.value = undefined
        branch.value = ''
        riskLevelFilter.value = FILTER_ALL_VALUE
        search()
    }

    function changePage(page: number, size: number): void {
        applyPager({current: page, pageSize: size})
        void load()
    }

    function refresh(): void {
        void load()
    }

    onMounted(() => {
        void load()
    })

    return {
        loading,
        total,
        pageNum,
        pageSize,
        assessments,
        error,
        repoId,
        branch,
        riskLevelFilter,
        search,
        reset,
        changePage,
        refresh,
    }
}

/**
 * 风险评估面板筛选表单桥接
 * 职责：把面板三个 v-model 引用组装为 FilterBar/SchemaForm 使用的响应式模型并生成筛选字段；
 * 查询、重置与分页提交仍由页面接入 useRiskAssessment 的 search/reset/changePage
 *
 * @param models 仓库、分支、风险等级三个双向绑定引用
 * @param repoOptionsSource 仓库选项或其响应式来源
 */
export function useRiskAssessmentFilter(
    models: {
        repoId: Ref<Id | undefined>
        branch: Ref<string>
        riskLevel: Ref<'all' | RiskLevel>
    },
    repoOptionsSource: MaybeRefOrGetter<SelectOption<Id>[]>,
) {
    // reactive 内放置 ref 会自动解包，并与 defineModel 引用保持双向同步
    const filterModel: RiskFilterState = reactive({
        repoId: models.repoId,
        branch: models.branch,
        riskLevel: models.riskLevel,
    })
    const filterFields = computed(() => createRiskFilterFields(toValue(repoOptionsSource)))

    return {
        filterModel,
        filterFields,
    }
}
