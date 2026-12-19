/**
 * 用例列表与用例表单状态
 * 职责：列表查询、筛选分页、请求竞态保护、关键词防抖与用例新建/编辑/删除
 *
 * @Author ByDWL
 */
import type {Ref} from 'vue'
import type {CaseFormState} from '../../types'

// 关键词输入防抖毫秒数，避免逐字符触发列表请求
const KEYWORD_DEBOUNCE_MS = 300

/**
 * 列表模块依赖的跨模块回调
 */
export interface CaseListDeps {
    // 当前选中用例 ID
    selectedCaseId: Ref<Id | null>
    // 选中指定用例并加载详情
    selectCase: (id: Id) => Promise<void>
    // 清空当前选中用例
    clearSelection: () => void
}

export function useCaseList(deps: CaseListDeps) {
    // 列表查询条件与结果
    const keyword = ref('')
    const automationStatus = ref('')
    const casePage = ref(FIRST_PAGE_NUM)
    const caseList = ref<TestCase[]>([])
    const caseTotal = ref(0)
    const caseLoading = ref(false)

    // 列表请求序号，仅最新一次请求可写入列表与总数
    let caseListRequestId = 0

    // 用例弹窗
    const caseModalOpen = ref(false)
    const editingCase = ref<TestCaseDetail | null>(null)
    const caseModalMode = computed<'create' | 'edit'>(() => (editingCase.value ? 'edit' : 'create'))

    const cases = computed(() => caseList.value)
    const casePageSize = DEFAULT_PAGE_SIZE

    // 查询用例列表，必要时同步当前选中项
    async function loadCases(): Promise<void> {
        const requestId = ++caseListRequestId
        const query: TestCaseQuery = {
            pageNum: casePage.value,
            pageSize: DEFAULT_PAGE_SIZE,
            keyword: keyword.value.trim() || undefined,
            automationStatus: automationStatus.value || undefined,
        }
        caseLoading.value = true
        try {
            const result = await pageTestCases(query)
            // 旧请求晚返回时直接丢弃，避免覆盖最新关键词或筛选结果
            if (requestId !== caseListRequestId) {
                return
            }
            caseList.value = result.data
            caseTotal.value = result.total
            const stillVisible = result.data.some((item) => item.id === deps.selectedCaseId.value)
            if (!stillVisible) {
                const first = result.data[0]
                if (first) {
                    await deps.selectCase(first.id)
                } else {
                    deps.clearSelection()
                }
            }
        } catch {
            if (requestId !== caseListRequestId) {
                return
            }
            caseList.value = []
            caseTotal.value = 0
        } finally {
            if (requestId === caseListRequestId) {
                caseLoading.value = false
            }
        }
    }

    watch(casePage, () => {
        void loadCases()
    })

    // 条件变化时回到第一页；已在第一页则直接查询，避免页码监听重复发请求
    function resetPageForFilter(): void {
        if (casePage.value === FIRST_PAGE_NUM) {
            void loadCases()
            return
        }
        casePage.value = FIRST_PAGE_NUM
    }

    // 关键词防抖定时器
    let keywordTimer: ReturnType<typeof setTimeout> | null = null

    // 关键词停止输入一段时间后才查询，连续输入只产生一次列表请求
    watch(keyword, () => {
        if (keywordTimer) {
            clearTimeout(keywordTimer)
        }
        keywordTimer = setTimeout(() => {
            keywordTimer = null
            resetPageForFilter()
        }, KEYWORD_DEBOUNCE_MS)
    })

    watch(automationStatus, resetPageForFilter)

    onUnmounted(() => {
        if (keywordTimer) {
            clearTimeout(keywordTimer)
        }
    })

    // 打开新建弹窗
    function openCreateCase(): void {
        editingCase.value = null
        caseModalOpen.value = true
    }

    // 打开编辑弹窗
    async function editCase(record: TestCase): Promise<void> {
        try {
            editingCase.value = await getTestCase(record.id)
            caseModalOpen.value = true
        } catch {
            editingCase.value = null
        }
    }

    // 提交用例表单（新建或编辑）
    async function submitCase(form: CaseFormState): Promise<void> {
        if (!form.caseName.trim()) {
            message.warning('请输入用例名称')
            return
        }
        const scopes = form.scopes
            .filter((scope) => scope.scopePathPattern.trim())
            .map((scope) => ({
                scopeType: scope.scopeType,
                scopePathPattern: scope.scopePathPattern.trim(),
            }))

        try {
            if (editingCase.value) {
                const editingId = editingCase.value.id
                await updateTestCase(editingId, {
                    caseName: form.caseName.trim(),
                    moduleName: form.moduleName,
                    source: form.source,
                    priority: form.priority,
                    status: form.status,
                    description: form.description,
                    preCondition: form.preCondition,
                    scopes,
                })
                message.success(`已更新用例 ${editingCase.value.caseNo}`)
                caseModalOpen.value = false
                await loadCases()
                await deps.selectCase(editingId)
            } else {
                const newId = await createTestCase({
                    caseName: form.caseName.trim(),
                    moduleName: form.moduleName,
                    source: form.source,
                    priority: form.priority,
                    description: form.description,
                    preCondition: form.preCondition,
                    scopes,
                })
                message.success('用例创建成功')
                caseModalOpen.value = false
                casePage.value = FIRST_PAGE_NUM
                await loadCases()
                await deps.selectCase(newId)
            }
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    // 删除用例
    async function removeCase(record: TestCase): Promise<void> {
        try {
            await deleteTestCase(record.id)
            message.success(`已删除用例 ${record.caseNo}`)
            if (deps.selectedCaseId.value === record.id) {
                deps.clearSelection()
            }
            // 当前页删空且不在第一页时页码回退，watch(casePage) 会触发重新加载
            if (caseList.value.length === 1 && casePage.value > FIRST_PAGE_NUM) {
                casePage.value -= 1
            } else {
                await loadCases()
            }
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    return {
        keyword,
        automationStatus,
        casePage,
        casePageSize,
        cases,
        caseTotal,
        caseLoading,
        loadCases,
        caseModalOpen,
        caseModalMode,
        editingCase,
        openCreateCase,
        editCase,
        submitCase,
        removeCase,
    }
}
