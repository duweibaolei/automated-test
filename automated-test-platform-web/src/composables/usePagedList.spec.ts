/**
 * 分页列表请求竞态测试
 *
 * @Author ByDWL
 */
import {describe, expect, it, vi} from 'vitest'
import {usePagedListQuery} from './usePagedList'

interface Row extends Record<string, unknown> {
    id: string
}

function pageResult(id: string): PageResult<Row> {
    return {
        data: [{id}],
        total: 1,
        pageNum: 1,
        pageSize: 10,
        pages: 1,
    }
}

describe('usePagedListQuery 请求竞态', () => {
    it('旧请求晚返回时不覆盖最新列表和总数', async () => {
        let resolveFirst: (value: PageResult<Row>) => void = () => undefined
        const request = vi
            .fn()
            .mockImplementationOnce(
                () =>
                    new Promise<PageResult<Row>>((resolve) => {
                        resolveFirst = resolve
                    }),
            )
            .mockResolvedValueOnce(pageResult('最新结果'))
        const query = usePagedListQuery<Row>({request})

        const first = query.load()
        const second = query.load()
        await second
        resolveFirst(pageResult('旧结果'))
        await first

        expect(query.rows.value[0]?.id).toBe('最新结果')
        expect(query.total.value).toBe(1)
        expect(query.loading.value).toBe(false)
    })

    it('旧请求失败时不触发错误回调或关闭最新请求的加载态', async () => {
        let rejectFirst: (reason: Error) => void = () => undefined
        let resolveSecond: (value: PageResult<Row>) => void = () => undefined
        const onError = vi.fn()
        const request = vi
            .fn()
            .mockImplementationOnce(
                () =>
                    new Promise<PageResult<Row>>((_, reject) => {
                        rejectFirst = reject
                    }),
            )
            .mockImplementationOnce(
                () =>
                    new Promise<PageResult<Row>>((resolve) => {
                        resolveSecond = resolve
                    }),
            )
        const query = usePagedListQuery<Row>({request, onError})

        const first = query.load()
        const second = query.load()
        rejectFirst(new Error('旧请求失败'))
        await first

        expect(onError).not.toHaveBeenCalled()
        expect(query.loading.value).toBe(true)

        resolveSecond(pageResult('最新结果'))
        await second
        expect(query.loading.value).toBe(false)
    })
})
