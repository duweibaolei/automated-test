/**
 * 新增/编辑弹窗编排
 * 职责：统一开关、编辑目标、提交中状态，以及成功后关闭和刷新顺序。
 * 业务校验、payload、API、提示与附加状态仍由调用方维护。
 *
 * @Author ByDWL
 */
export function useFormModal<Record>() {
    const open = ref(false)
    const editing = ref<Record | null>(null)
    const submitting = ref(false)

    function openCreate(): void {
        editing.value = null
        open.value = true
    }

    function openEdit(record: Record): void {
        editing.value = record
        open.value = true
    }

    function close(): void {
        open.value = false
    }

    // 执行原本由业务 try/catch/finally 包裹的提交；失败保持打开，成功后先关闭再刷新
    async function runSubmit(action: () => Promise<void>, afterSuccess?: () => void | Promise<void>): Promise<boolean> {
        submitting.value = true
        try {
            await action()
            open.value = false
            await afterSuccess?.()
            return true
        } catch {
            // 统一错误提示由请求拦截器处理，业务额外错误可在 action 内自行处理
            return false
        } finally {
            submitting.value = false
        }
    }

    return {open, editing, submitting, openCreate, openEdit, close, runSubmit}
}
