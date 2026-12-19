/**
 * 影响关系图组件测试
 *
 * @Author ByDWL
 */
import {flushPromises, mount} from '@vue/test-utils'
import {beforeEach, describe, expect, it, vi} from 'vitest'
import ImpactGraph from './ImpactGraph.vue'

const {getImpactGraphMock} = vi.hoisted(() => ({
    getImpactGraphMock: vi.fn(),
}))

vi.mock('@/modules/analysis/shared/api', () => ({
    getImpactGraph: getImpactGraphMock,
}))

// 图表容器以桩组件替换，避免 jsdom 缺少 canvas 能力
const chartStub = {template: '<div class="chart-stub" />'}

describe('影响关系图组件', () => {
    beforeEach(() => {
        getImpactGraphMock.mockReset()
    })

    it('按分析 ID 拉取图数据并展示统计与图表', async () => {
        getImpactGraphMock.mockResolvedValue({
            nodes: [
                {id: 'file:src/a.java', type: 'file', name: 'a.java', path: 'src/a.java', changed: true},
                {id: 'scope:1', type: 'backend_api', name: '登录接口', path: '/api/login', changed: false},
            ],
            edges: [{from: 'file:src/a.java', to: 'scope:1', kind: 'direct_dependent', evidence: '引用'}],
            meta: {
                analysisId: '1',
                analysisNo: 'CA-20260101-0001',
                nodeCount: 2,
                edgeCount: 1,
                changedFileCount: 1,
                scopeCount: 1,
                starFallback: true,
            },
        })

        const wrapper = mount(ImpactGraph, {
            props: {analysisId: '1'},
            global: {stubs: {BaseChart: chartStub}},
        })
        await flushPromises()

        expect(getImpactGraphMock).toHaveBeenCalledWith('1')
        expect(wrapper.text()).toContain('1 个影响范围')
        expect(wrapper.text()).toContain('1 个变更文件')
        expect(wrapper.text()).toContain('1 条关系')
        expect(wrapper.text()).toContain('已退化为变更文件星形图')
        expect(wrapper.find('.chart-stub').exists()).toBe(true)
    })

    it('未选择分析时不请求图数据', async () => {
        const wrapper = mount(ImpactGraph, {
            props: {analysisId: null},
            global: {stubs: {BaseChart: chartStub}},
        })
        await flushPromises()

        expect(getImpactGraphMock).not.toHaveBeenCalled()
        expect(wrapper.text()).toContain('请选择左侧分析记录查看影响关系图')
    })
})
