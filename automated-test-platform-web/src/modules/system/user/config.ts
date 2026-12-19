/**
 * 用户管理表格、筛选与表单默认值
 *
 * @Author ByDWL
 */

import {ENABLE_STATUS} from '@/constants/status'

// 用户表单状态
export interface UserFormState {
    username: string
    password: string
    realName: string
    email: string
    roleIds: Id[]
    status: EnableStatus
}

// 构造用户表单默认值
export function createUserForm(user?: UserItem | null): UserFormState {
    return {
        username: user?.username ?? '',
        password: '',
        realName: user?.realName ?? '',
        email: user?.email ?? '',
        roleIds: user ? [...user.roleIds] : [],
        status: user?.status ?? ENABLE_STATUS.ENABLED,
    }
}

// 用户状态筛选项
export const USER_STATUS_FILTER_OPTIONS: SelectOption<'all' | EnableStatus>[] = [
    {label: '全部状态', value: FILTER_ALL_VALUE},
    {label: '启用', value: ENABLE_STATUS.ENABLED},
    {label: '禁用', value: ENABLE_STATUS.DISABLED},
]

// 用户筛选模型，字段名与 composable 中的查询状态对应
export interface UserFilterState {
    keyword: string
    statusFilter: 'all' | EnableStatus
}

// 用户筛选字段；关键词通过搜索事件查询，状态选择后由页面触发查询
export const USER_FILTER_FIELDS: FieldSchema<UserFilterState>[] = [
    {
        name: 'keyword',
        type: 'search',
        placeholder: '按用户名搜索',
        props: {allowClear: true, style: {width: '220px'}},
    },
    {
        name: 'statusFilter',
        type: 'select',
        options: USER_STATUS_FILTER_OPTIONS,
        props: {allowClear: false, style: {width: '130px'}},
    },
]

// 构造用户表单字段，显式传入编辑状态与角色选项，避免渲染器请求业务数据
export function createUserFormFields(
    isEditing: boolean,
    roleOptions: SelectOption<Id>[],
): FieldSchema<UserFormState>[] {
    return [
        {
            name: 'username',
            label: '用户名',
            required: true,
            requiredMessage: '请输入用户名',
            placeholder: '登录账号',
            disabled: isEditing,
            span: 12,
        },
        {
            name: 'password',
            label: '初始密码',
            type: 'password',
            required: !isEditing,
            requiredMessage: '请输入初始密码',
            placeholder: '至少 6 位',
            visible: !isEditing,
            span: 12,
            rules: isEditing ? [] : [{min: 6, message: '密码至少 6 位', trigger: 'blur'}],
        },
        {
            name: 'realName',
            label: '姓名',
            required: true,
            requiredMessage: '请输入姓名',
            span: 12,
        },
        {
            name: 'email',
            label: '邮箱',
            required: true,
            requiredMessage: '请输入邮箱',
            placeholder: 'name@example.com',
            span: 12,
            rules: [{type: 'email', message: '邮箱格式不正确', trigger: 'blur'}],
        },
        {
            name: 'roleIds',
            label: '角色',
            type: 'select',
            visible: !isEditing,
            options: roleOptions,
            placeholder: '选择初始角色（数据来自真实角色接口）',
            props: {mode: 'multiple'},
        },
        {
            name: 'status',
            label: '状态',
            type: 'switch',
            visible: isEditing,
            props: {
                checkedChildren: '启用',
                unCheckedChildren: '禁用',
                checkedValue: ENABLE_STATUS.ENABLED,
                unCheckedValue: ENABLE_STATUS.DISABLED,
            },
        },
    ]
}

// 重置密码表单状态
export interface ResetPasswordFormState {
    password: string
}

// 重置密码字段；长度提示仍由弹窗原有逻辑统一处理
export const RESET_PASSWORD_FIELDS: FieldSchema<ResetPasswordFormState>[] = [
    {
        name: 'password',
        label: '新密码',
        type: 'password',
        placeholder: '至少 6 位',
        requiredMark: true,
    },
]

// 用户表格列
export const USER_TABLE_COLUMNS: TableColumnsType<UserItem> = [
    {title: '用户名', dataIndex: 'username', key: 'username', width: 150},
    {title: '姓名', dataIndex: 'realName', key: 'realName', width: 130},
    {title: '角色', dataIndex: 'roleNames', key: 'roleNames', width: 200},
    {title: '邮箱', dataIndex: 'email', key: 'email'},
    {title: '最近登录', dataIndex: 'lastLoginTime', key: 'lastLoginTime', width: 180},
    {title: '状态', dataIndex: 'status', key: 'status', width: 90},
    {title: '操作', key: 'action', width: 250, fixed: 'right'},
]
