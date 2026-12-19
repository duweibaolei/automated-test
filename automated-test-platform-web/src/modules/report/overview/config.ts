/**
 * 报告备注表单配置
 *
 * @Author ByDWL
 */

// 报告执行次数切换模型
export interface ReportSwitcherState {
    reportId?: Id
}

// 执行次数选项保留报告编号与尝试次数文案
export function createReportSwitcherField(reports: TestReport[]): FieldSchema<ReportSwitcherState> {
    return {
        name: 'reportId',
        type: 'select',
        options: reports.map((item) => ({
            label: `第 ${item.attemptNo ?? 1} 次执行 · ${item.reportNo}`,
            value: item.id,
        })),
        props: {style: {width: '300px'}},
    }
}

// 报告备注表单状态
export interface ReportNoteFormState {
    conclusion: string
    remark: string
}

// 构造报告备注表单值
export function createReportNoteForm(report?: TestReport | null): ReportNoteFormState {
    return {
        conclusion: report?.manualConclusion ?? '',
        remark: report?.manualNote ?? '',
    }
}

// 两个字段均为整行文本域，保持原有垂直布局与字数提示
export const REPORT_NOTE_FIELDS: FieldSchema<ReportNoteFormState>[] = [
    {
        name: 'conclusion',
        label: '手动结论',
        type: 'textarea',
        placeholder: '填写本次测试的人工结论',
        props: {rows: 3, maxlength: 2000, showCount: true},
    },
    {
        name: 'remark',
        label: '备注',
        type: 'textarea',
        placeholder: '填写补充说明或后续跟进事项',
        props: {rows: 3, maxlength: 2000, showCount: true},
    },
]
