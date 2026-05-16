import http from './http'

export const login = async (payload) => {
  const { data } = await http.post('/auth/login', payload)
  return data
}

export const getWeChatLoginStatus = async () => {
  const { data } = await http.get('/auth/wechat/status')
  return data
}

export const getWeChatAuthorizeUrl = async (redirect) => {
  const { data } = await http.get('/auth/wechat/authorize-url', {
    params: { redirect },
  })
  return data
}

export const exchangeWeChatTicket = async (ticket) => {
  const { data } = await http.post('/auth/wechat/exchange', { ticket })
  return data
}

export const getCurrentUser = async () => {
  const { data } = await http.get('/auth/me')
  return data
}

export const getDashboardSummary = async () => {
  const { data } = await http.get('/dashboard/summary')
  return data
}

export const getUsers = async () => {
  const { data } = await http.get('/users')
  return data
}

export const createUser = async (payload) => {
  const { data } = await http.post('/users', payload)
  return data
}

export const updateUser = async (id, payload) => {
  const { data } = await http.put(`/users/${id}`, payload)
  return data
}

export const deleteUser = async (id) => {
  await http.delete(`/users/${id}`)
}

export const getGroups = async () => {
  const { data } = await http.get('/groups')
  return data
}

export const createGroup = async (payload) => {
  const { data } = await http.post('/groups', payload)
  return data
}

export const updateGroup = async (id, payload) => {
  const { data } = await http.put(`/groups/${id}`, payload)
  return data
}

export const deleteGroup = async (id) => {
  await http.delete(`/groups/${id}`)
}

export const getPermissions = async () => {
  const { data } = await http.get('/permissions')
  return data
}

export const createPermission = async (payload) => {
  const { data } = await http.post('/permissions', payload)
  return data
}

export const updatePermission = async (id, payload) => {
  const { data } = await http.put(`/permissions/${id}`, payload)
  return data
}

export const deletePermission = async (id) => {
  await http.delete(`/permissions/${id}`)
}

export const getReportData = async (params = {}) => {
  const { data } = await http.get('/reports', { params })
  return data
}

export const getBabyCareRecords = async (params = {}) => {
  const { data } = await http.get('/baby-care/records', { params })
  return data
}

export const getBabyCareProfile = async () => {
  const { data } = await http.get('/baby-care/profile')
  return data
}

export const updateBabyCareProfile = async (payload) => {
  const { data } = await http.put('/baby-care/profile', payload)
  return data
}

export const createBabyCareRecord = async (payload) => {
  const { data } = await http.post('/baby-care/records', payload)
  return data
}

export const deleteBabyCareRecord = async (id) => {
  await http.delete(`/baby-care/records/${id}`)
}

export const getBabyCareReport = async (params = {}) => {
  const { data } = await http.get('/baby-care/report', { params })
  return data
}

export const getSettings = async () => {
  const { data } = await http.get('/settings')
  return data
}

export const updateSetting = async (id, payload) => {
  const { data } = await http.put(`/settings/${id}`, payload)
  return data
}
