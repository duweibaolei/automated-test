import type {Options} from 'unplugin-auto-import/types'
import type {Options as ComponentImportOptions} from 'unplugin-vue-components'
import {AntDesignVueResolver} from 'unplugin-vue-components/resolvers'

/**
 * 自动导入的共享配置，供 Vite 与 Vitest 共同使用。
 * 副作用模块、应用入口对象与需要明确来源的测试组件仍在源码中显式声明。
 */
const barrelFiles = ['/src/api/types.ts', '/src/constants/index.ts', '/src/modules/report/shared/config/index.ts']

export const autoImportOptions: Options = {
    imports: [
        'vue',
        'vue-router',
        'pinia',
        'vitest',
        {
            dayjs: [['default', 'dayjs']],
            axios: [['default', 'axios']],
            'ant-design-vue': ['message', 'Modal', 'notification'],
            '@vue/test-utils': ['mount', 'shallowMount'],
            '@ant-design/icons-vue': [
                'AuditOutlined',
                'BranchesOutlined',
                'BulbOutlined',
                'CloudSyncOutlined',
                'CommentOutlined',
                'DashboardOutlined',
                'DatabaseOutlined',
                'ExperimentOutlined',
                'FileSearchOutlined',
                'FileTextOutlined',
                'GlobalOutlined',
                'SettingOutlined',
                'ThunderboltOutlined',
                'ToolOutlined',
            ],
            'echarts/charts': ['LineChart', 'PieChart', 'GraphChart'],
            'echarts/components': ['GridComponent', 'TooltipComponent', 'LegendComponent'],
            'echarts/renderers': ['CanvasRenderer'],
            'dayjs/plugin/relativeTime': [['default', 'relativeTime']],
            'ant-design-vue/es/locale/zh_CN': [['default', 'zhCN']],
            '@/modules/auth/api': [
                ['login', 'loginApi'],
                ['logout', 'logoutApi'],
            ],
            '@/modules/report/shared/api': [
                ['analyzeFailedCaseRootCause', 'analyzeRootCauseApi'],
                ['closeDefect', 'closeDefectApi'],
                ['createDefect', 'createDefectApi'],
                ['deleteDefect', 'deleteDefectApi'],
                ['markFailedCase', 'markFailedCaseApi'],
                ['pageDefects', 'pageDefectsApi'],
                ['reopenDefect', 'reopenDefectApi'],
                ['resolveDefect', 'resolveDefectApi'],
                ['updateDefect', 'updateDefectApi'],
            ],
        },
        {
            from: 'axios',
            imports: ['AxiosError', 'AxiosRequestConfig', 'AxiosResponse'],
            type: true,
        },
        {
            from: 'ant-design-vue',
            imports: ['TableColumnsType', 'TablePaginationConfig', 'MenuProps'],
            type: true,
        },
        {
            from: 'ant-design-vue/es/form',
            imports: ['FormInstance', 'Rule', 'RuleObject'],
            type: true,
        },
        {
            from: 'dayjs',
            imports: ['Dayjs'],
            type: true,
        },
        {
            from: 'echarts',
            imports: ['EChartsOption'],
            type: true,
        },
        {
            from: 'echarts/core',
            imports: ['ECharts'],
            type: true,
        },
        {
            from: 'vue-router',
            imports: ['createRouter', 'createWebHistory'],
        },
        {
            from: 'vue-router',
            imports: ['RouteRecordRaw'],
            type: true,
        },
    ],
    dirs: [
        'src/api/**',
        'src/components/**',
        'src/composables/**',
        'src/constants/*',
        'src/mock/**',
        'src/modules/**',
        'src/router/menu.ts',
        'src/stores/**',
        'src/types/**',
        'src/utils/**',
        'src/views/**',
    ],
    dirsScanOptions: {
        filePatterns: ['*.ts'],
        fileFilter: (file) => {
            const normalizedFile = file.replaceAll('\\', '/')
            return (
                normalizedFile.endsWith('.ts') &&
                !normalizedFile.endsWith('.spec.ts') &&
                !normalizedFile.endsWith('.d.ts') &&
                // 业务模块清单由调度入口显式引入，不加入全局自动导入
                !/\/modules\/[^/]+\/module\.ts$/.test(normalizedFile) &&
                !barrelFiles.some((barrelFile) => normalizedFile.endsWith(barrelFile))
            )
        },
        types: true,
    },
    dts: 'src/types/auto-imports.d.ts',
    vueTemplate: true,
}

export const componentImportOptions: ComponentImportOptions = {
    dts: 'src/types/components.d.ts',
    dirs: ['src/components', 'src/layouts', 'src/modules', 'src/views'],
    deep: true,
    resolvers: [AntDesignVueResolver({importStyle: false, resolveIcons: true})],
}
