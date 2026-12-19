import {defineConfig} from '@playwright/test'

/**
 * Playwright 页面回归配置
 *
 * 使用系统 Chrome 通道，避免 CI 额外下载浏览器；本地与 CI 统一通过 Vite 开发服务器访问页面。
 *
 * @Author ByDWL
 */
export default defineConfig({
    testDir: './e2e',
    timeout: 30_000,
    expect: {
        timeout: 5_000,
    },
    retries: process.env.CI ? 1 : 0,
    reporter: process.env.CI ? 'github' : 'list',
    use: {
        baseURL: 'http://127.0.0.1:4173',
        channel: 'chrome',
        headless: true,
        trace: 'retain-on-failure',
    },
    webServer: {
        command: 'npm run dev -- --port 4173 --strictPort',
        url: 'http://127.0.0.1:4173/login',
        reuseExistingServer: !process.env.CI,
        timeout: 120_000,
    },
})
