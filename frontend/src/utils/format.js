/**
 * 后端返回 LocalDateTime 时默认是 ISO 格式，统一转成 yyyy-MM-dd HH:mm。
 */
export function formatDateTime(value) {
    if (!value) {
        return '-'
    }
    return String(value).replace('T', ' ').slice(0, 16)
}
