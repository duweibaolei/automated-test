import {fileURLToPath, URL} from 'node:url'
import {defineConfig} from 'vitest/config'
import vue from '@vitejs/plugin-vue'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import {autoImportOptions, componentImportOptions} from './auto-import.config'
import {vuePluginOptions} from './vue.config'

export default defineConfig({
    plugins: [
        vue(vuePluginOptions),
        // 与 Vite 共用自动导入规则，保证单测运行时也能解析
        AutoImport({...autoImportOptions, dts: false}),
        Components({...componentImportOptions, dts: false}),
    ],
    resolve: {
        alias: {
            '@': fileURLToPath(new URL('./src', import.meta.url)),
        },
    },
    test: {
        environment: 'jsdom',
        globals: true,
        setupFiles: ['./src/test/setup.ts'],
        include: ['src/**/*.spec.ts'],
        isolate: false,
        fileParallelism: false,
    },
})
