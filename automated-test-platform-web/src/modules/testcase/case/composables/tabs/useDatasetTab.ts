/**
 * 测试数据集页签状态
 * 职责：数据集列表加载与新建/编辑/删除弹窗
 *
 * @Author ByDWL
 */
import {testDataSetApi} from '../../../shared/api'
import type {DataSetFormState} from '../../../dataset/config'

export function useDatasetTab() {
    // 测试数据集数据与加载状态
    const testDataSets = ref<TestDataSet[]>([])
    const datasetLoading = ref(false)

    // 数据集弹窗与编辑中的记录，空表示新增
    const datasetModalOpen = ref(false)
    const editingDataset = ref<TestDataSet | null>(null)

    // 查询测试数据集
    async function loadDataSets(): Promise<void> {
        datasetLoading.value = true
        try {
            testDataSets.value = await testDataSetApi.list()
        } catch {
            testDataSets.value = []
        } finally {
            datasetLoading.value = false
        }
    }

    // 打开新建数据集弹窗
    function openCreateDataset(): void {
        editingDataset.value = null
        datasetModalOpen.value = true
    }

    // 打开编辑数据集弹窗
    function editDataset(record: TestDataSet): void {
        editingDataset.value = record
        datasetModalOpen.value = true
    }

    // 提交数据集表单（新建或编辑）
    async function submitDataset(form: DataSetFormState): Promise<void> {
        if (!form.setName.trim()) {
            message.warning('请输入数据集名称')
            return
        }
        let parsed: unknown
        try {
            parsed = JSON.parse(form.dataJson)
        } catch {
            message.warning('数据内容必须是合法 JSON')
            return
        }
        if (typeof parsed !== 'object' || parsed === null || Array.isArray(parsed)) {
            message.warning('数据内容必须是 JSON 对象')
            return
        }
        const payload = {
            setName: form.setName.trim(),
            description: form.description,
            dataJson: form.dataJson.trim(),
            source: form.source,
        }
        try {
            if (editingDataset.value) {
                await testDataSetApi.update(editingDataset.value.id, payload)
                message.success(`已更新数据集「${payload.setName}」`)
            } else {
                await testDataSetApi.create(payload)
                message.success('数据集创建成功')
            }
            datasetModalOpen.value = false
            await loadDataSets()
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    // 删除数据集
    async function removeDataSet(record: TestDataSet): Promise<void> {
        try {
            await testDataSetApi.delete(record.id)
            message.success(`已删除数据集「${record.setName}」`)
            await loadDataSets()
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    return {
        testDataSets,
        datasetLoading,
        datasetModalOpen,
        editingDataset,
        loadDataSets,
        openCreateDataset,
        editDataset,
        submitDataset,
        removeDataSet,
    }
}
