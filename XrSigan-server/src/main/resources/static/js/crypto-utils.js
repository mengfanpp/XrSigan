/**
 * 前端加密工具类
 * 使用SHA-256算法对密码进行加密
 * 
 * 注意：此加密仅用于传输安全，后端仍会使用BCrypt进行最终存储加密
 */

/**
 * SHA-256加密函数
 * 使用Web Crypto API进行加密（现代浏览器支持）
 * 
 * @param {string} message 要加密的字符串
 * @returns {Promise<string>} 加密后的十六进制字符串
 */
async function sha256(message) {
    // 将字符串转换为ArrayBuffer
    const msgBuffer = new TextEncoder().encode(message);
    
    // 使用Web Crypto API进行SHA-256加密
    const hashBuffer = await crypto.subtle.digest('SHA-256', msgBuffer);
    
    // 将ArrayBuffer转换为十六进制字符串
    const hashArray = Array.from(new Uint8Array(hashBuffer));
    const hashHex = hashArray.map(b => b.toString(16).padStart(2, '0')).join('');
    
    return hashHex;
}

/**
 * 同步版本的SHA-256加密（使用crypto-js库作为备选方案）
 * 如果浏览器不支持Web Crypto API，可以使用此方法
 * 
 * @param {string} message 要加密的字符串
 * @returns {string} 加密后的十六进制字符串
 */
function sha256Sync(message) {
    // 检查是否加载了crypto-js库
    if (typeof CryptoJS !== 'undefined') {
        return CryptoJS.SHA256(message).toString();
    }
    
    // 如果没有crypto-js，尝试使用Web Crypto API（需要异步）
    console.warn('crypto-js未加载，将使用异步加密');
    return null;
}

/**
 * 加密密码（自动选择最佳方案）
 * 
 * @param {string} password 原始密码
 * @returns {Promise<string>} 加密后的密码（SHA-256十六进制字符串）
 */
async function encryptPassword(password) {
    if (!password) {
        return '';
    }
    
    try {
        // 优先使用Web Crypto API（现代浏览器）
        if (window.crypto && window.crypto.subtle) {
            return await sha256(password);
        }
        
        // 备选方案：使用crypto-js（如果已加载）
        if (typeof CryptoJS !== 'undefined') {
            return CryptoJS.SHA256(password).toString();
        }
        
        // 如果都不支持，返回原密码（不推荐，但保证功能可用）
        console.error('浏览器不支持加密功能，密码将以明文传输');
        return password;
    } catch (error) {
        console.error('密码加密失败:', error);
        return password;
    }
}

/**
 * 检查字符串是否为SHA-256格式（64位十六进制字符串）
 * 
 * @param {string} str 要检查的字符串
 * @returns {boolean} 是否为SHA-256格式
 */
function isSha256Hash(str) {
    return /^[a-f0-9]{64}$/i.test(str);
}

/**
 * 为表单添加密码加密功能
 * 在表单提交前自动加密所有密码字段
 * 
 * @param {string|HTMLElement} formSelector 表单选择器或表单元素
 * @param {string[]} passwordFieldIds 密码字段ID数组，如果不提供则自动查找所有type="password"的字段
 * @returns {Promise<boolean>} 是否成功添加加密功能
 */
async function enableFormPasswordEncryption(formSelector, passwordFieldIds) {
    const form = typeof formSelector === 'string' 
        ? document.querySelector(formSelector) 
        : formSelector;
    
    if (!form) {
        console.error('表单不存在:', formSelector);
        return false;
    }
    
    // 如果没有指定密码字段ID，自动查找所有密码字段
    if (!passwordFieldIds || passwordFieldIds.length === 0) {
        const passwordFields = form.querySelectorAll('input[type="password"]');
        passwordFieldIds = Array.from(passwordFields).map(field => field.id).filter(id => id);
    }
    
    if (passwordFieldIds.length === 0) {
        console.warn('表单中没有找到密码字段');
        return false;
    }
    
    // 添加表单提交事件监听器
    form.addEventListener('submit', async function(e) {
        let hasEncrypted = false;
        
        // 加密所有密码字段
        for (const fieldId of passwordFieldIds) {
            const passwordField = document.getElementById(fieldId);
            if (passwordField && passwordField.value) {
                try {
                    const originalPassword = passwordField.value;
                    
                    // 如果密码已经是SHA-256格式，跳过加密
                    if (isSha256Hash(originalPassword)) {
                        continue;
                    }
                    
                    // 加密密码
                    const encryptedPassword = await encryptPassword(originalPassword);
                    
                    // 创建隐藏字段存储加密后的密码
                    const hiddenInput = document.createElement('input');
                    hiddenInput.type = 'hidden';
                    hiddenInput.name = passwordField.name || fieldId;
                    hiddenInput.value = encryptedPassword;
                    
                    // 清空原始密码字段（或重命名）
                    passwordField.value = '';
                    if (passwordField.name) {
                        passwordField.name = passwordField.name + '_original';
                    }
                    
                    // 添加加密后的密码字段
                    form.appendChild(hiddenInput);
                    hasEncrypted = true;
                } catch (error) {
                    console.error('加密密码字段失败:', fieldId, error);
                    // 如果加密失败，继续使用原始密码（不推荐，但保证功能可用）
                }
            }
        }
        
        if (hasEncrypted) {
            console.debug('密码已加密');
        }
    });
    
    return true;
}

// 导出函数（如果在模块环境中）
if (typeof module !== 'undefined' && module.exports) {
    module.exports = {
        sha256,
        sha256Sync,
        encryptPassword,
        isSha256Hash,
        enableFormPasswordEncryption
    };
}

