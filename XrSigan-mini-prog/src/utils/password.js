// 与后端 PasswordValidatorImpl 的字符集保持一致
const SPECIAL = /[!@#$%^&*()_+\-=[\]{};':"\\|,.<>/?]/

/** 生成逐项校验清单。旧版后端只返回最小长度，此时只校验长度 */
export function passwordChecks(policy, password = '') {
  const rule = (policy && policy.rule) || {}
  const min = rule.minLength || (policy && policy.passwordMinLength) || 6
  const max = rule.maxLength || 0
  const checks = [
    {
      key: 'length',
      label: max ? `${min}–${max} 位字符` : `至少 ${min} 位字符`,
      ok: password.length >= min && (!max || password.length <= max),
    },
  ]
  if (rule.requireDigit) checks.push({ key: 'digit', label: '包含数字', ok: /\d/.test(password) })
  if (rule.requireLowercase) checks.push({ key: 'lower', label: '包含小写字母', ok: /[a-z]/.test(password) })
  if (rule.requireUppercase) checks.push({ key: 'upper', label: '包含大写字母', ok: /[A-Z]/.test(password) })
  if (rule.requireSpecialChar) checks.push({ key: 'special', label: '包含特殊字符', ok: SPECIAL.test(password) })
  return checks
}

/** 返回错误提示，通过时返回空字符串 */
export function validateNewPassword(policy, password, confirmPassword) {
  if (!password) return '请输入新密码'
  if (passwordChecks(policy, password).some((c) => !c.ok)) {
    return (policy && policy.passwordHint) || '新密码不符合要求'
  }
  if (!confirmPassword) return '请再次输入新密码'
  if (password !== confirmPassword) return '两次输入的新密码不一致'
  return ''
}
