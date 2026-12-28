const REMEMBER_USER_KEY = 'ws_admin_remember_username'
const REMEMBER_PASS_KEY = 'ws_admin_remember_password'
const REMEMBER_FLAG_KEY = 'ws_admin_remember_flag'

/** 与旧后台 cookie 一致：Base64；兼容非 Latin1 字符 */
function encodeSecret(value: string) {
  return btoa(unescape(encodeURIComponent(value)))
}

function decodeSecret(value: string) {
  return decodeURIComponent(escape(atob(value)))
}

export function loadRememberedCredentials(): {
  username: string
  password: string
  remember: boolean
} {
  const remember = localStorage.getItem(REMEMBER_FLAG_KEY) === '1'
  if (!remember) {
    return { username: '', password: '', remember: false }
  }

  const username = localStorage.getItem(REMEMBER_USER_KEY) || ''
  let password = ''
  const encoded = localStorage.getItem(REMEMBER_PASS_KEY)
  if (encoded) {
    try {
      password = decodeSecret(encoded)
    } catch {
      localStorage.removeItem(REMEMBER_PASS_KEY)
    }
  }

  return { username, password, remember }
}

export function saveRememberedCredentials(
  username: string,
  password: string,
  remember: boolean,
) {
  if (remember) {
    localStorage.setItem(REMEMBER_FLAG_KEY, '1')
    localStorage.setItem(REMEMBER_USER_KEY, username)
    localStorage.setItem(REMEMBER_PASS_KEY, encodeSecret(password))
  } else {
    localStorage.removeItem(REMEMBER_FLAG_KEY)
    localStorage.removeItem(REMEMBER_USER_KEY)
    localStorage.removeItem(REMEMBER_PASS_KEY)
  }
}
