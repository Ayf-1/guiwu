import service from '@/utils/request'

export function adminItemPage(params) {
    return service.get('/admin/item/page', { params })
}

export function adminOfflineItem(id) {
    return service.post(`/admin/item/${id}/offline`)
}

export function adminRestoreItem(id) {
    return service.post(`/admin/item/${id}/restore`)
}

export function adminClaimPage(params) {
    return service.get('/admin/claim/page', { params })
}

export function getAnalyticsOverview() {
    return service.get('/admin/analytics/overview')
}
