import service from '@/utils/request'

export function login(data) {
    return service.post('/user/login', data)
}

export function register(data) {
    return service.post('/user/add', data)
}

export function logout() {
    return service.post('/user/logout')
}

export function getCurrentUser() {
    return service.get('/user/current')
}
