import request from './index'

// 平台管理端接口（ADMIN）

// 40. 商家列表（含审核状态）
export function getMerchants(params) {
  return request.get('/admin/merchants', { params })
}

// 41. 审核商家
export function auditMerchant(id, data) {
  return request.post('/admin/merchants/' + id + '/audit', data)
}

// 42. 用户管理列表
export function getUsers(params) {
  return request.get('/admin/users', { params })
}

// 43. 启用/禁用用户
export function updateUserStatus(id, data) {
  return request.put('/admin/users/' + id + '/status', data)
}

// 44. 投诉列表
export function getComplaints(params) {
  return request.get('/admin/complaints', { params })
}

// 45. 处理投诉
export function handleComplaint(id, data) {
  return request.post('/admin/complaints/' + id + '/handle', data)
}

// 46. 数据总览统计
export function getOverview(params) {
  return request.get('/admin/overview', { params })
}

// 47. 平台售后介入列表（DF-4 平台治理） ~~~
export function getAdminAfterSales(params) {
  return request.get('/admin/after-sales', { params })
}

// 48. 商家售后处理时限配置 ~~~
export function getAfterSaleTimeoutConfig() {
  return request.get('/admin/after-sales/timeout-config')
}

// 49. 平台主动介入售后单 ~~~
export function interveneAfterSale(id, data) {
  return request.post('/admin/after-sales/' + id + '/intervene', data || {})
}

// 50. 平台裁决售后单 ~~~
export function arbitrateAfterSale(id, data) {
  return request.post('/admin/after-sales/' + id + '/arbitrate', data)
}

// 51. 平台销售报表（跨订单与商品聚合） ~~~
export function getPlatformReport(params) {
  return request.get('/admin/reports/sales', { params })
}

// 52. 商家资质审核轨迹 ~~~
export function getMerchantAuditRecords(id) {
  return request.get('/admin/merchants/' + id + '/audit-records')
}
