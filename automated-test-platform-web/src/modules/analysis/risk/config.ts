/**
 * 风险评估筛选字段配置
 *
 * @Author ByDWL
 */

// 风险筛选模型，与 RiskAssessmentPanel 的三个双向绑定字段对应
export interface RiskFilterState {
    repoId: Id | undefined
    branch: string
    riskLevel: 'all' | RiskLevel
}

// 仓库选项由页面加载后传入，配置层不发起请求
export function createRiskFilterFields(repoOptions: SelectOption<Id>[]): FieldSchema<RiskFilterState>[] {
    return [
        {
            name: 'repoId',
            type: 'select',
            placeholder: '全部仓库',
            options: repoOptions,
            props: {allowClear: true, style: {width: '180px'}},
        },
        {
            name: 'branch',
            placeholder: '分支名',
            props: {allowClear: true, style: {width: '160px'}},
        },
        {
            name: 'riskLevel',
            type: 'select',
            options: RISK_LEVEL_FILTER_OPTIONS,
            props: {allowClear: false, style: {width: '130px'}},
        },
    ]
}
