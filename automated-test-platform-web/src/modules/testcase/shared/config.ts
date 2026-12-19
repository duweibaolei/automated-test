/**
 * 测试管理页面共享配置：启用状态选项
 *
 * @Author ByDWL
 */
import type {EnableStatus} from '../../../types/common'

// 启用状态选项
export const ENABLE_STATUS_OPTIONS: SelectOption<EnableStatus>[] = [
    {label: '启用', value: 1},
    {label: '停用', value: 0},
]
