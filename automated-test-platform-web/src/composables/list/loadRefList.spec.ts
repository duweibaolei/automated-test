/**
 * 列表加载工具测试
 *
 * @Author ByDWL
 */
import {loadRefList} from './loadRefList'

describe('loadRefList', () => {
    it('加载成功时写入列表并复位加载状态', async () => {
        const target = ref<string[]>([])
        const loading = ref(false)

        await loadRefList(target, loading, async () => ['数据分析'])

        expect(target.value).toEqual(['数据分析'])
        expect(loading.value).toBe(false)
    })

    it('加载失败时回退为空数组并复位加载状态', async () => {
        const target = ref<string[]>(['旧数据'])
        const loading = ref(false)

        await loadRefList(target, loading, async () => {
            throw new Error('加载失败')
        })

        expect(target.value).toEqual([])
        expect(loading.value).toBe(false)
    })
})
