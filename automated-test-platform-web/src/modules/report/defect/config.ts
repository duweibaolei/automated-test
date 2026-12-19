/**
 * 缺陷录入与编辑表单配置
 *
 * @Author ByDWL
 */

// 表单额外包含只用于禁用展示的当前状态文案，不进入提交载荷
export interface DefectFormModel extends CreateDefectForm {
    statusText: string
}

// 构造缺陷字段；原弹窗只有视觉星号，提交校验仍由父级流程负责
export function createDefectFormFields(
    isEdit: boolean,
    caseOptions: SelectOption<string>[],
    commitOptions: SelectOption<string>[],
): FieldSchema<DefectFormModel>[] {
    return [
        {
            name: 'title',
            label: '缺陷标题',
            requiredMark: true,
            placeholder: '简要描述缺陷现象',
        },
        {
            name: 'severity',
            label: '严重程度',
            type: 'select',
            requiredMark: true,
            options: DEFECT_SEVERITY_OPTIONS,
            span: 12,
            props: {allowClear: false},
        },
        {
            name: 'statusText',
            label: '当前状态',
            span: 12,
            props: {disabled: true},
        },
        {
            name: 'caseNo',
            label: '关联用例',
            type: 'select',
            options: caseOptions,
            span: 12,
            visible: !isEdit,
            props: {allowClear: false},
        },
        {
            name: 'commitId',
            label: '关联提交',
            type: 'select',
            options: commitOptions,
            span: 12,
            visible: !isEdit,
            props: {allowClear: false},
        },
        {
            name: 'description',
            label: '缺陷描述',
            type: 'textarea',
            placeholder: '复现步骤、期望结果、实际结果',
            props: {rows: 3},
        },
    ]
}
