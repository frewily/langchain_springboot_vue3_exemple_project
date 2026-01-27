import request from './request'

export function getMenuTree() {
  return request({
    url: '/menu/tree',
    method: 'get'
  })
}

export function getMenuList() {
  return request({
    url: '/menu/list',
    method: 'get'
  })
}
