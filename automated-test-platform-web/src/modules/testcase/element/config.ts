/**
 * 页面元素表单、表格与定位校验配置。
 *
 * @Author ByDWL
 */
import {NUMERIC_FLAG_TRUE} from '@/constants/backend'
import {LOCATOR_TYPE, LOCATOR_VALUE_MAX_LENGTH} from '@/constants/testcase'
import type {EnableStatus} from '../../../types/common'
import {ENABLE_STATUS_OPTIONS} from '../shared/config'
import type {LocatorType, PageElement} from '../shared/types'

// 页面元素表单（新建/编辑共用）
export interface ElementFormState {
    elementCode: string
    elementName: string
    pageName: string
    locatorType: LocatorType
    locatorValue: string
    backupLocatorType?: LocatorType
    backupLocatorValue: string
    description: string
    status: EnableStatus
}

// 新增页面元素默认值
export function createElementForm(): ElementFormState {
    return {
        elementCode: '',
        elementName: '',
        pageName: '',
        locatorType: LOCATOR_TYPE.DATA_TESTID,
        locatorValue: '',
        backupLocatorType: undefined,
        backupLocatorValue: '',
        description: '',
        status: NUMERIC_FLAG_TRUE,
    }
}

// 元素库表格列
export const ELEMENT_LIBRARY_COLUMNS: TableColumnsType<PageElement> = [
    {title: '元素编码', dataIndex: 'elementCode', key: 'elementCode', width: 200},
    {title: '元素名称', dataIndex: 'elementName', key: 'elementName', width: 160},
    {title: '所属页面', dataIndex: 'pageName', key: 'pageName', width: 140},
    {title: '主定位', key: 'locator', width: 240},
    {title: '备份定位', key: 'backupLocator', width: 220},
    {title: '来源', dataIndex: 'source', key: 'source', width: 100},
    {title: '状态', dataIndex: 'status', key: 'status', width: 100},
    {title: '操作', key: 'action', width: 120, fixed: 'right'},
]

// 主定位类型选项
export const LOCATOR_TYPE_OPTIONS: SelectOption<LocatorType>[] = [
    {label: 'data-testid 属性', value: LOCATOR_TYPE.DATA_TESTID},
    {label: 'CSS', value: LOCATOR_TYPE.CSS},
    {label: 'XPath', value: LOCATOR_TYPE.XPATH},
    {label: 'ID', value: LOCATOR_TYPE.ID},
    {label: 'name 属性', value: LOCATOR_TYPE.NAME},
]

// 校验定位值格式，与后端 LocatorFormatPolicy 的主规则保持一致。
function validateLocatorValue(locatorType: LocatorType | undefined, value: unknown): Promise<void> {
    const raw = typeof value === 'string' ? value.trim() : ''
    if (!raw) {
        return Promise.reject(new Error('请填写定位值'))
    }
    if (raw.length > LOCATOR_VALUE_MAX_LENGTH) {
        return Promise.reject(new Error(`定位值不能超过 ${LOCATOR_VALUE_MAX_LENGTH} 个字符`))
    }
    if (/[\r\n\t]/.test(raw)) {
        return Promise.reject(new Error('定位值不能包含换行或制表符'))
    }
    if (locatorType === LOCATOR_TYPE.XPATH && !/^[/.(]/.test(raw)) {
        return Promise.reject(new Error('XPath 需以 /、( 或 . 开头'))
    }
    if (locatorType === LOCATOR_TYPE.CSS && raw.startsWith('//')) {
        return Promise.reject(new Error('CSS 选择器不能以 // 开头'))
    }
    if (locatorType && locatorType !== LOCATOR_TYPE.CSS && locatorType !== LOCATOR_TYPE.XPATH && /\s/.test(raw)) {
        return Promise.reject(new Error('该定位类型的值不能包含空白字符'))
    }
    return Promise.resolve()
}

// 主定位值沿用旧版 validator，空值与纯空格均在此拦截，再校验格式。
function validatePrimaryLocator(form: ElementFormState, _rule: RuleObject, value: unknown): Promise<void> {
    return validateLocatorValue(form.locatorType, value)
}

// 备份定位值校验，类型与值需成对填写。
function validateBackupLocator(form: ElementFormState, _rule: RuleObject, value: unknown): Promise<void> {
    const hasType = Boolean(form.backupLocatorType)
    const hasValue = Boolean(String(value ?? '').trim())
    if (hasType !== hasValue) {
        return Promise.reject(new Error('备份定位类型与值需成对填写'))
    }
    if (!hasValue) {
        return Promise.resolve()
    }
    return validateLocatorValue(form.backupLocatorType, value)
}

// 构造元素表单字段；校验函数始终读取当前表单的定位类型。
export function createElementFormFields(isEditing: boolean, form: ElementFormState): FieldSchema<ElementFormState>[] {
    return [
        {
            name: 'elementCode',
            label: '元素编码',
            required: true,
            requiredMessage: '请填写元素编码',
            placeholder: '如 OAuth-GitHub-Button',
            disabled: isEditing,
            span: 12,
        },
        {
            name: 'elementName',
            label: '元素名称',
            required: true,
            requiredMessage: '请填写元素名称',
            placeholder: '如 GitHub 授权按钮',
            span: 12,
        },
        {
            name: 'pageName',
            label: '所属页面',
            placeholder: '如 LoginPage',
        },
        {
            name: 'locatorType',
            label: '主定位类型',
            type: 'select',
            options: LOCATOR_TYPE_OPTIONS,
            span: 10,
            props: {allowClear: false},
        },
        {
            name: 'locatorValue',
            label: '主定位值',
            requiredMark: true,
            placeholder: '如 oauth-github',
            span: 14,
            rules: [{validator: validatePrimaryLocator.bind(null, form), trigger: 'blur'}],
        },
        {
            name: 'backupLocatorType',
            label: '备份定位类型',
            type: 'select',
            options: LOCATOR_TYPE_OPTIONS,
            placeholder: '选填',
            span: 10,
            props: {allowClear: true},
        },
        {
            name: 'backupLocatorValue',
            label: '备份定位值（选填）',
            placeholder: '如 .btn-oauth-github',
            span: 14,
            rules: [{validator: validateBackupLocator.bind(null, form), trigger: 'blur'}],
        },
        {
            name: 'description',
            label: '元素描述',
            type: 'textarea',
            placeholder: '元素用途说明',
            props: {rows: 2},
        },
        {
            name: 'status',
            label: '状态',
            type: 'select',
            visible: isEditing,
            options: ENABLE_STATUS_OPTIONS,
            props: {allowClear: false},
        },
    ]
}
