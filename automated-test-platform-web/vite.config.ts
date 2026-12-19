import {fileURLToPath, URL} from 'node:url'
import {defineConfig, loadEnv} from 'vite'
import vue from '@vitejs/plugin-vue'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import {autoImportOptions, componentImportOptions} from './auto-import.config'
import {vuePluginOptions} from './vue.config'

/**
 * Vite 配置
 * Vite configuration
 *
 * 开发环境通过 /api 代理转发到本地 Java 后端（默认 http://localhost:8080），
 * 生产环境由网关/反向代理把 /api 转发到后端，前端不感知具体主机。
 */
export default defineConfig(({mode}) => {
    const env = loadEnv(mode, process.cwd(), '')
    const proxyTarget = env.VITE_PROXY_TARGET || 'http://localhost:8080'

    return {
        plugins: [vue(vuePluginOptions), AutoImport(autoImportOptions), Components(componentImportOptions)],
        resolve: {
            alias: {
                '@': fileURLToPath(new URL('./src', import.meta.url)),
            },
        },
        server: {
            host: true,
            port: Number(env.VITE_DEV_PORT || 5173),
            proxy: {
                '/api': {
                    target: proxyTarget,
                    changeOrigin: true,
                },
            },
        },
        build: {
            outDir: 'dist',
            sourcemap: false,
            chunkSizeWarningLimit: 1500,
        },
    }
})
