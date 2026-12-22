/**
 * 列表加载到响应式引用
 * 职责：统一维护加载状态，加载失败时回退为空数组
 *
 * @Author ByDWL
 */
import type {Ref} from 'vue'

export async function loadRefList<T>(target: Ref<T[]>, loading: Ref<boolean>, load: () => Promise<T[]>): Promise<void> {
    loading.value = true
    try {
        target.value = await load()
    } catch {
        target.value = []
    } finally {
        loading.value = false
    }
}
