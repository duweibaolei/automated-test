/**
 * 浏览器文件下载
 * 职责：将 Blob 触发为浏览器下载并释放临时 URL
 *
 * @Author ByDWL
 */
export function downloadBlob(blob: Blob, fileName: string): void {
    const url = URL.createObjectURL(blob)
    const anchor = document.createElement('a')
    anchor.href = url
    anchor.download = fileName
    document.body.appendChild(anchor)
    anchor.click()
    anchor.remove()
    URL.revokeObjectURL(url)
}
