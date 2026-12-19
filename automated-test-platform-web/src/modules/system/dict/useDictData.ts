/**
 * 字典数据项加载与维护
 * 职责：按选中的字典类型加载详情与数据项，维护数据项新增/删除；不涉及类型列表
 *
 * @Author ByDWL
 */
import type {DictDataItem, DictDataSavePayload, DictTypeItem} from './types'

export function useDictData(selectedTypeId: Ref<Id | null>) {
    const selectedType = ref<DictTypeItem | null>(null)
    const loadingData = ref(false)
    const submitting = ref(false)
    const dataModalOpen = ref(false)

    async function loadDetail(id: Id): Promise<void> {
        loadingData.value = true
        try {
            selectedType.value = await getDictType(id)
        } catch {
            selectedType.value = null
        } finally {
            loadingData.value = false
        }
    }

    function reset(): void {
        selectedType.value = null
    }

    function openDataModal(): void {
        if (!selectedTypeId.value) {
            message.warning('请先选择字典类型')
            return
        }
        dataModalOpen.value = true
    }

    async function submitDataForm(form: DictDataFormState): Promise<void> {
        const typeId = selectedTypeId.value
        if (!typeId) {
            return
        }
        if (!form.dictLabel.trim() || !form.dictValue.trim()) {
            message.warning('请填写字典标签与字典值')
            return
        }
        const payload: DictDataSavePayload = {
            dictTypeId: typeId,
            dictLabel: form.dictLabel.trim(),
            dictValue: form.dictValue.trim(),
            sort: form.sort,
            status: form.status,
            remark: form.remark,
        }
        submitting.value = true
        try {
            await createDictData(typeId, payload)
            message.success('字典数据已新增')
            dataModalOpen.value = false
            await loadDetail(typeId)
        } catch {
            // 统一错误提示由请求拦截器处理
        } finally {
            submitting.value = false
        }
    }

    async function removeData(item: DictDataItem): Promise<void> {
        const typeId = selectedTypeId.value
        if (!typeId) {
            return
        }
        try {
            await deleteDictData(typeId, item.id)
            message.success('字典数据已删除')
            await loadDetail(typeId)
        } catch {
            // 统一错误提示由请求拦截器处理
        }
    }

    return {
        selectedType,
        loadingData,
        submitting,
        dataModalOpen,
        loadDetail,
        reset,
        openDataModal,
        submitDataForm,
        removeData,
    }
}
