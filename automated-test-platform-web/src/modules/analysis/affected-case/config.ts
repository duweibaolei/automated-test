/**
 * 受影响用例筛选配置
 *
 * @Author ByDWL
 */

// 受影响用例筛选模型，与面板的两个 v-model 对应
export interface AffectedCaseFilterState {
    affectedType: 'all' | AffectedType
    handlingStatus: 'all' | HandlingStatus
}

// 两个下拉沿用原选项、宽度和修改即查询方式
export const AFFECTED_CASE_FILTER_FIELDS: FieldSchema<AffectedCaseFilterState>[] = [
    {
        name: 'affectedType',
        type: 'select',
        options: AFFECTED_TYPE_FILTER_OPTIONS,
        props: {allowClear: false, style: {width: '160px'}},
    },
    {
        name: 'handlingStatus',
        type: 'select',
        options: HANDLING_STATUS_FILTER_OPTIONS,
        props: {allowClear: false, style: {width: '160px'}},
    },
]
