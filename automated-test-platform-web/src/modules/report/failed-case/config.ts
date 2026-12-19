/**
 * 失败原因标记表单配置
 *
 * @Author ByDWL
 */

// 标记弹窗表单状态；两个展示字段仅用于承接 Schema 插槽，不进入提交载荷
export interface MarkFailureFormState extends MarkFailureForm {
    caseDisplay: string
    aiDisplay: string
}

// 构造失败原因标记表单值
export function createMarkFailureForm(target?: FailedCaseDetail | null): MarkFailureFormState {
    return {
        reason: target?.manualReason ?? 'bug',
        remark: target?.manualRemark ?? '',
        caseDisplay: target ? `${target.caseNo} ${target.caseName}` : '',
        aiDisplay: '',
    }
}

// 用例使用禁用输入，AI 结论保留定制展示；必填星号不新增校验，提交仍由弹窗原有逻辑处理
export const MARK_FAILURE_FIELDS: FieldSchema<MarkFailureFormState>[] = [
    {name: 'caseDisplay', label: '用例', disabled: true},
    {name: 'aiDisplay', label: 'AI 分析结果（参考）', type: 'slot'},
    {
        name: 'reason',
        label: '手动标记真实原因',
        type: 'radio',
        requiredMark: true,
        options: FAILURE_REASON_OPTIONS,
    },
    {
        name: 'remark',
        label: '补充说明',
        type: 'textarea',
        placeholder: '可选，补充判定依据',
        props: {rows: 3},
    },
]
