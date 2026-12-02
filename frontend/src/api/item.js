import service from '@/utils/request'

export function itemPage(params) {
    return service.get('/item/page', { params })
}

export function itemDetail(id) {
    return service.get(`/item/detail/${id}`)
}

export function createItem(data) {
    return service.post('/item', data)
}

export function updateItem(id, data) {
    return service.put(`/item/${id}`, data)
}

export function offlineItem(id) {
    return service.delete(`/item/${id}`)
}

export function myItems(params) {
    return service.get('/item/my', { params })
}

export function itemMatches(id) {
    return service.get(`/item/${id}/matches`)
}

export function uploadImage(file) {
    const formData = new FormData()
    formData.append('file', file)
    return service.post('/file/upload', formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
    })
}
