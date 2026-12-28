const REMEMBER_USER_KEY = 'ws_admin_remember_username'
const REMEMBER_PASS_KEY = 'ws_admin_remember_password'
const REMEMBER_FLAG_KEY = 'ws_admin_remember_flag'

export function loadRememberedCredentials(): {
  username: string
  remember: boolean
} {
  // 旧版本曾把密码以 Base64 写入 localStorage，启动时清掉。
  localStorage.removeItem(REMEMBER_PASS_KEY)

  const remember = localStorage.getItem(REMEMBER_FLAG_KEY) === '1'
  if (!remember) {
    return { username: '', remember: false }
  }

  return {
    username: localStorage.getItem(REMEMBER_USER_KEY) || '',
    remember: true,
  }
}

export function saveRememberedCredentials(username: string, remember: boolean) {
  localStorage.removeItem(REMEMBER_PASS_KEY)
  if (remember) {
    localStorage.setItem(REMEMBER_FLAG_KEY, '1')
    localStorage.setItem(REMEMBER_USER_KEY, username)
  } else {
    localStorage.removeItem(REMEMBER_FLAG_KEY)
    localStorage.removeItem(REMEMBER_USER_KEY)
  }
}
