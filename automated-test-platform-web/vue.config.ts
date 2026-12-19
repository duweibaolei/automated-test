import {fileURLToPath, URL} from 'node:url'
import type {Options} from '@vitejs/plugin-vue'

/**
 * Vue 插件共享配置。
 * SFC 编译器推导 defineProps / defineEmits 的运行时类型时，
 * 需要读取自动导入生成的全局类型声明。
 */
export const vuePluginOptions: Options = {
    script: {
        globalTypeFiles: [fileURLToPath(new URL('./src/types/auto-imports.d.ts', import.meta.url))],
    },
}
