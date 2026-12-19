/**
 * 字典类型列表与维护
 * 职责：字典类型的分页查询、选中、弹窗与增删改；不涉及字典数据项
 *
 * @Author ByDWL
 */
import {FIRST_PAGE_NUM} from '@/constants/common'
import {COMPACT_PAGE_SIZE} from '@/constants/pagination'
import type {DictTypeItem} from './types'

export function useDictTypes() {
    const loadingTypes = ref(false)
    const types = ref<DictTypeItem[]>([])
    const typeTotal = ref(0)
    const typePageNum = ref(FIRST_PAGE_NUM)
    const typePageSize = COMPACT_PAGE_SIZE
    const filters = reactive<DictTypeFilterState>({typeKeyword: ''})
    // 保留既有 typeKeyword 引用，避免模板与调用方因筛选模型迁移而失效
    const typeKeyword = computed({
        get: () => filters.typeKeyword,
        set: (value: string) => {
            filters.typeKeyword = value
        },
    })

    const selectedTypeId = ref<Id | null>(null)
    const {
        open: typeModalOpen,
        editing: editingType,
        submitting,
        openCreate,
        openEdit,
        runSubmit,
    } = useFormModal<DictTypeItem>()

    const selectedTypeName = computed(
        () => types.value.find((item) => item.id === selectedTypeId.value)?.dictName ?? '未选择字典',
    )

    async function loadTypes(): Promise<void> {
        loadingTypes.value = true
        try {
            const result = await pageDictTypes({
                pageNum: typePageNum.value,
                pageSize: typePageSize,
                dictName: filters.typeKeyword.trim() || undefined,
            })
            types.value = result.data
            typeTotal.value = result.total
            if (selectedTypeId.value === null && types.value.length > 0) {
                selectedTypeId.value = types.value[0].id
            }
        } catch {
            types.value = []
            typeTotal.value = 0
        } finally {
            loadingTypes.value = false
        }
    }

    function selectType(item: DictTypeItem): void {
        selectedTypeId.value = item.id
    }

    function handleTypeSearch(): void {
        typePageNum.value = 1
        selectedTypeId.value = null
        void loadTypes()
    }

    function handleTypePageChange(page: number): void {
        typePageNum.value = page
        void loadTypes()
    }

    function openTypeModal(item: DictTypeItem | null): void {
        if (item === null) {
            openCreate()
        } else {
            openEdit(item)
        }
    }

    async function submitTypeForm(form: DictTypeFormState): Promise<void> {
        if (!form.dictType.trim() || !form.dictName.trim()) {
            message.warning('请填写字典类型编码与名称')
            return
        }
        await runSubmit(async () => {
            const payload = {
                dictType: form.dictType.trim(),
                dictName: form.dictName.trim(),
                status: form.status,
                remark: form.remark,
            }
            if (editingType.value === null) {
                selectedTypeId.value = await createDictType(payload)
                message.success('字典类型已创建')
            } else {
                await updateDictType(editingType.value.id, payload)
                message.success('字典类型已更新')
            }
        }, loadTypes)
    }

    async function removeType(item: DictTypeItem): Promise<void> {
        try {
            await deleteDictType(item.id)
            message.success('字典类型已删除')
            if (selectedTypeId.value === item.id) {
                selectedTypeId.value = null
            }
            await loadTypes()
        } catch {
            // 统一错误提示由请求拦截器处理
        }
    }

    return {
        loadingTypes,
        types,
        typeTotal,
        typePageNum,
        typePageSize,
        filters,
        typeKeyword,
        selectedTypeId,
        typeModalOpen,
        editingType,
        submitting,
        selectedTypeName,
        loadTypes,
        selectType,
        handleTypeSearch,
        handleTypePageChange,
        openTypeModal,
        submitTypeForm,
        removeType,
    }
}
