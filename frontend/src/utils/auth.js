const AUTH_STORAGE_KEY = 'codebuddy-auth-session'

export const getAuthSession = () => {
  const raw = localStorage.getItem(AUTH_STORAGE_KEY)
  if (!raw) {
    return null
  }

  try {
    return JSON.parse(raw)
  } catch {
    localStorage.removeItem(AUTH_STORAGE_KEY)
    return null
  }
}

export const saveAuthSession = (session) => {
  localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(session))
}

export const updateSessionUser = (user) => {
  const currentSession = getAuthSession()
  if (!currentSession) {
    return
  }

  saveAuthSession({
    ...currentSession,
    user,
  })
}

export const clearAuthSession = () => {
  localStorage.removeItem(AUTH_STORAGE_KEY)
}

export const getToken = () => getAuthSession()?.token || ''

export const getSessionUser = () => getAuthSession()?.user || null

export const isAuthenticated = () => Boolean(getToken())

export const hasPermission = (permission, user = getSessionUser()) => {
  if (!permission) {
    return true
  }

  return Array.isArray(user?.permissionCodes) && user.permissionCodes.includes(permission)
}
