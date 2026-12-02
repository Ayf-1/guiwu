import service from '@/utils/request'

export function createClaim(data) {
    return service.post('/claim', data)
}

export function myClaims(params) {
    return service.get('/claim/my', { params })
}

export function receivedClaims(params) {
    return service.get('/claim/received', { params })
}

export function myClaimForItem(itemId) {
    return service.get(`/claim/my/item/${itemId}`)
}

export function approveClaim(id) {
    return service.post(`/claim/${id}/approve`)
}

export function rejectClaim(id) {
    return service.post(`/claim/${id}/reject`)
}

export function completeClaim(id) {
    return service.post(`/claim/${id}/complete`)
}
