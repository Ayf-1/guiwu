import service from '@/utils/request'

export function notificationPage(params) {
    return service.get('/notification/page', { params })
}

export function getUnreadCount() {
    return service.get('/notification/unread-count')
}

export function markRead(id) {
    return service.post(`/notification/read/${id}`)
}

export function markAllRead() {
    return service.post('/notification/read-all')
}
