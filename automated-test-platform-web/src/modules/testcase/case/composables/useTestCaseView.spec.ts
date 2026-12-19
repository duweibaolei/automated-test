/**
 * 用例列表请求竞态与关键词防抖测试
 *
 * @Author ByDWL
 */
import {afterEach, beforeEach, describe, expect, it, vi} from 'vitest'
import {mount} from '@vue/test-utils'
import {defineComponent, nextTick} from 'vue'
import type {TestCase, TestCaseDetail} from '../../shared/types'
import {useTestCaseView} from './useTestCaseView'

const {pageTestCasesMock, getTestCaseMock} = vi.hoisted(() => ({
    pageTestCasesMock: vi.fn(),
    getTestCaseMock: vi.fn(),
}))

vi.mock('../../shared/api', () => ({
    pageTestCases: pageTestCasesMock,
    getTestCase: getTestCaseMock,
    businessLinkApi: {list: vi.fn().mockResolvedValue([])},
    pageElementApi: {list: vi.fn().mockResolvedValue([])},
    caseTagApi: {list: vi.fn().mockResolvedValue([])},
    testDataSetApi: {list: vi.fn().mockResolvedValue([])},
}))

// 构造列表用用例
function buildCase(id: Id): TestCase {
    return {
        id,
        caseNo: `CASE-${id}`,
        caseName: `用例${id}`,
        moduleName: '登录',
        source: 'manual',
        status: 'active',
        healthScore: 90,
        priority: 'P1',
        version: 1,
    }
}

// 构造用例详情
function buildDetail(id: Id): TestCaseDetail {
    return {...buildCase(id), scopeRelations: []}
}

// 构造分页结果
function pageResult(rows: TestCase[]): PageResult<TestCase> {
    return {
        data: rows,
        total: rows.length,
        pageNum: 1,
        pageSize: 10,
        pages: rows.length > 0 ? 1 : 0,
    }
}

// 在组件上下文中挂载组合式函数，保证 onMounted 与 onUnmounted 生效
function mountView(): { view: ReturnType<typeof useTestCaseView>; wrapper: ReturnType<typeof mount> } {
    const state: { view?: ReturnType<typeof useTestCaseView> } = {}
    const wrapper = mount(
        defineComponent({
            setup() {
                state.view = useTestCaseView()
                return () => null
            },
        }),
    )
    if (!state.view) {
        throw new Error('组合式函数未初始化')
    }
    return {view: state.view, wrapper}
}

describe('useTestCaseView 列表加载', () => {
    beforeEach(() => {
        pageTestCasesMock.mockReset()
        getTestCaseMock.mockReset()
        pageTestCasesMock.mockResolvedValue(pageResult([]))
        getTestCaseMock.mockResolvedValue(buildDetail('0'))
    })

    afterEach(() => {
        vi.useRealTimers()
    })

    it('连续输入关键词时只按防抖后的最后一次发起列表请求', async () => {
        vi.useFakeTimers()
        const {view, wrapper} = mountView()
        await vi.advanceTimersByTimeAsync(0)
        pageTestCasesMock.mockClear()

        for (const text of ['a', 'ab', 'abc', 'abcd', 'abcde']) {
            view.keyword.value = text
            await nextTick()
        }

        // 防抖窗口内只累积输入，不发请求
        await vi.advanceTimersByTimeAsync(299)
        expect(pageTestCasesMock).not.toHaveBeenCalled()

        await vi.advanceTimersByTimeAsync(1)
        expect(pageTestCasesMock).toHaveBeenCalledTimes(1)
        expect(pageTestCasesMock.mock.calls[0][0].keyword).toBe('abcde')
        wrapper.unmount()
    })

    it('旧请求晚返回时不覆盖最新列表与总数', async () => {
        const {view, wrapper} = mountView()
        await nextTick()
        pageTestCasesMock.mockReset()
        getTestCaseMock.mockResolvedValue(buildDetail('最新'))

        let resolveOld: (value: PageResult<TestCase>) => void = () => undefined
        pageTestCasesMock
            .mockImplementationOnce(
                () =>
                    new Promise<PageResult<TestCase>>((resolve) => {
                        resolveOld = resolve
                    }),
            )
            .mockResolvedValueOnce(pageResult([buildCase('最新')]))

        const first = view.loadCases()
        const second = view.loadCases()
        await second
        resolveOld(pageResult([buildCase('旧结果')]))
        await first

        expect(view.cases.value.map((item) => item.id)).toEqual(['最新'])
        expect(view.caseTotal.value).toBe(1)
        expect(view.caseLoading.value).toBe(false)
        wrapper.unmount()
    })

    it('快速切换用例时只保留最新选中项的详情', async () => {
        const {view, wrapper} = mountView()
        await nextTick()
        getTestCaseMock.mockReset()

        let resolveOld: (value: TestCaseDetail) => void = () => undefined
        getTestCaseMock
            .mockImplementationOnce(
                () =>
                    new Promise<TestCaseDetail>((resolve) => {
                        resolveOld = resolve
                    }),
            )
            .mockResolvedValueOnce(buildDetail('2'))

        const first = view.selectCase('1')
        const second = view.selectCase('2')
        await second
        resolveOld(buildDetail('1'))
        await first

        expect(view.selectedCaseId.value).toBe('2')
        expect(view.selectedCase.value?.id).toBe('2')
        wrapper.unmount()
    })

    it('旧详情请求失败时不清空最新选中项的详情', async () => {
        const {view, wrapper} = mountView()
        await nextTick()
        getTestCaseMock.mockReset()

        let rejectOld: (reason: Error) => void = () => undefined
        getTestCaseMock
            .mockImplementationOnce(
                () =>
                    new Promise<TestCaseDetail>((_, reject) => {
                        rejectOld = reject
                    }),
            )
            .mockResolvedValueOnce(buildDetail('2'))

        const first = view.selectCase('1')
        const second = view.selectCase('2')
        await second
        rejectOld(new Error('旧详情失败'))
        await first

        expect(view.selectedCase.value?.id).toBe('2')
        wrapper.unmount()
    })
})
