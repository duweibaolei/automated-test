/**
 * 变更完整性卡片组件测试
 * 覆盖变更规模、评分依据、差异补丁截断提示与变更文件列表折叠展开
 *
 * @Author ByDWL
 */
import {flushPromises, mount} from '@vue/test-utils'
import {describe, expect, it} from 'vitest'
import AnalysisChangeFilesCard from './AnalysisChangeFilesCard.vue'
import type {ChangeAnalysisDetail} from '@/modules/analysis/shared/types'

// 卡片容器与 Ant Design 组件以桩替换，只验证文本与交互
const stubs = {
    SectionCard: {template: '<div class="section-card-stub"><slot /></div>'},
    AAlert: {props: ['message'], template: '<div class="alert-stub">{{ message }}</div>'},
    // 按钮桩不重复抛出 click，父级监听通过属性透传落到原生按钮，避免一次点击切换两次
    AButton: {template: '<button class="button-stub"><slot /></button>'},
}

function buildDetail(overrides: Partial<ChangeAnalysisDetail> = {}): ChangeAnalysisDetail {
    return {
        analysis: {
            id: '1',
            analysisNo: 'CA-20260101-0001',
            repoId: '1',
            branch: 'master',
            triggerSource: 'manual',
            status: 'completed',
            createdAt: '2026-12-28 10:00:00',
        },
        scopes: [],
        commits: [],
        changedFilePaths: Array.from({length: 12}, (_, index) => `src/File${index}.java`),
        changedFiles: 12,
        additions: 120,
        deletions: 45,
        diffTruncated: true,
        riskScore: 62,
        riskFactors: [
            {code: 'RISK_LEVEL', name: '风险等级', score: 50, description: '生效风险等级：high'},
            {code: 'AFFECTED_SCOPE', name: '影响范围', score: 12, description: '3 个影响范围'},
        ],
        ...overrides,
    } as ChangeAnalysisDetail
}

describe('变更完整性卡片组件', () => {
    it('展示变更规模、评分依据与截断提示，并默认折叠变更文件', async () => {
        const wrapper = mount(AnalysisChangeFilesCard, {
            props: {detail: buildDetail()},
            global: {stubs},
        })
        await flushPromises()

        expect(wrapper.text()).toContain('+120 / -45 · 12 个文件')
        expect(wrapper.text()).toContain('风险评分：62')
        expect(wrapper.text()).toContain('风险等级')
        expect(wrapper.text()).toContain('+50')
        expect(wrapper.text()).toContain('生效风险等级：high')
        expect(wrapper.text()).toContain('差异补丁超出保存上限已被截断')
        expect(wrapper.findAll('.file-item')).toHaveLength(10)
        expect(wrapper.text()).toContain('展开全部 12 个文件')

        await wrapper.find('.button-stub').trigger('click')

        expect(wrapper.findAll('.file-item')).toHaveLength(12)
        expect(wrapper.text()).toContain('收起')
    })

    it('历史数据缺少评分依据与变更文件时给出占位提示', async () => {
        const wrapper = mount(AnalysisChangeFilesCard, {
            props: {
                detail: buildDetail({
                    changedFilePaths: [],
                    changedFiles: null,
                    additions: null,
                    deletions: null,
                    diffTruncated: false,
                    riskScore: null,
                    riskFactors: [],
                }),
            },
            global: {stubs},
        })
        await flushPromises()

        expect(wrapper.text()).toContain('变更规模：未知')
        expect(wrapper.text()).toContain('风险评分：未知')
        expect(wrapper.text()).toContain('暂无评分依据')
        expect(wrapper.text()).not.toContain('差异补丁超出保存上限已被截断')
        expect(wrapper.text()).toContain('暂无变更文件记录')
    })
})
