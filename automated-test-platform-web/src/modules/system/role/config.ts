/**
 * 角色表单默认值
 *
 * @Author ByDWL
 */

import {ENABLE_STATUS} from '@/constants/status'

// 角色表单状态
export interface RoleFormState {
    roleCode: string
    roleName: string
    description: string
    status: EnableStatus
}

// 构造角色表单字段；编码仅新增可编辑，状态仅编辑时显示
export function createRoleFormFields(isEditing: boolean): FieldSchema<RoleFormState>[] {
    return [
        {
            name: 'roleCode',
            label: '角色编码',
            required: !isEditing,
            requiredMessage: '请输入角色编码',
            placeholder: '例如：qa_lead',
            disabled: isEditing,
        },
        {
            name: 'roleName',
            label: '角色名称',
            required: true,
            requiredMessage: '请输入角色名称',
            placeholder: '例如：测试负责人',
        },
        {
            name: 'description',
            label: '角色描述',
            type: 'textarea',
            props: {rows: 2},
        },
        {
            name: 'status',
            label: '状态',
            type: 'switch',
            visible: isEditing,
            props: {
                checkedChildren: '启用',
                unCheckedChildren: '禁用',
                checkedValue: 1,
                unCheckedValue: 0,
            },
        },
    ]
}

// 构造角色表单默认值
export function createRoleForm(role?: RoleItem | null): RoleFormState {
    return {
        roleCode: role?.roleCode ?? '',
        roleName: role?.roleName ?? '',
        description: role?.description ?? '',
        status: role?.status ?? ENABLE_STATUS.ENABLED,
    }
}
