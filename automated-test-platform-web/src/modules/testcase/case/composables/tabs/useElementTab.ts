/**
 * 页面元素库页签状态
 * 职责：页面元素列表加载与新建/编辑/删除弹窗
 *
 * @Author ByDWL
 */
import {pageElementApi} from '../../../shared/api'
import type {ElementFormState} from '../../../element/config'

export function useElementTab() {
    // 页面元素数据与加载状态
    const pageElements = ref<PageElement[]>([])
    const elementLoading = ref(false)

    // 页面元素弹窗与编辑中的记录，空表示新增
    const elementModalOpen = ref(false)
    const editingElement = ref<PageElement | null>(null)

    // 查询页面元素库
    async function loadElements(): Promise<void> {
        elementLoading.value = true
        try {
            pageElements.value = await pageElementApi.list()
        } catch {
            pageElements.value = []
        } finally {
            elementLoading.value = false
        }
    }

    // 打开新建元素弹窗
    function openCreateElement(): void {
        editingElement.value = null
        elementModalOpen.value = true
    }

    // 打开编辑元素弹窗
    function editElement(record: PageElement): void {
        editingElement.value = record
        elementModalOpen.value = true
    }

    // 提交页面元素表单（新建或编辑）
    async function submitElement(form: ElementFormState): Promise<void> {
        if (!form.elementCode.trim() || !form.locatorValue.trim()) {
            message.warning('请填写元素编码与主定位值')
            return
        }
        const base = {
            elementName: form.elementName.trim(),
            pageName: form.pageName.trim(),
            locatorType: form.locatorType,
            locatorValue: form.locatorValue.trim(),
            backupLocatorType: form.backupLocatorType,
            backupLocatorValue: form.backupLocatorValue.trim() || undefined,
            description: form.description.trim() || undefined,
        }
        try {
            if (editingElement.value) {
                await pageElementApi.update(editingElement.value.id, {...base, status: form.status})
                message.success(`已更新元素 ${editingElement.value.elementCode}`)
            } else {
                await pageElementApi.create({...base, elementCode: form.elementCode.trim()})
                message.success('页面元素创建成功')
            }
            elementModalOpen.value = false
            await loadElements()
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    // 删除页面元素
    async function removeElement(record: PageElement): Promise<void> {
        try {
            await pageElementApi.delete(record.id)
            message.success(`已删除元素 ${record.elementCode}`)
            await loadElements()
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    return {
        pageElements,
        elementLoading,
        elementModalOpen,
        editingElement,
        loadElements,
        openCreateElement,
        editElement,
        submitElement,
        removeElement,
    }
}
