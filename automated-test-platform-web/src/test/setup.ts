/**
 * Vitest 浏览器环境补充
 * 职责：提供 jsdom 缺失的响应式 API，保证 Ant Design Form 等组件可挂载
 *
 * @Author ByDWL
 */
Object.defineProperty(window, 'matchMedia', {
    writable: true,
    value: vi.fn().mockImplementation((query: string) => ({
        matches: false,
        media: query,
        onchange: null,
        addListener: vi.fn(),
        removeListener: vi.fn(),
        addEventListener: vi.fn(),
        removeEventListener: vi.fn(),
        dispatchEvent: vi.fn(),
    })),
})
