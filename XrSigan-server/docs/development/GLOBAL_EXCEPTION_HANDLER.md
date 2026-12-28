# 全局异常处理器说明

## 📋 概述

实现了统一的全局异常处理机制，使用`@ControllerAdvice`和`@ExceptionHandler`注解，统一处理所有Controller抛出的异常，避免异常处理逻辑重复，统一错误信息格式。

---

## ✅ 已实现的功能

### 1. 自定义异常类

#### EntityNotFoundException（实体不存在异常）

**文件**: `src/main/java/com/appsbj/starter/exception/EntityNotFoundException.java`

```java
public class EntityNotFoundException extends RuntimeException {
    public EntityNotFoundException(String message) {
        super(message);
    }
}
```

**使用场景**: 当查询的实体不存在时抛出

#### ValidationException（验证异常）

**文件**: `src/main/java/com/appsbj/starter/exception/ValidationException.java`

```java
public class ValidationException extends RuntimeException {
    public ValidationException(String message) {
        super(message);
    }
}
```

**使用场景**: 当数据验证失败时抛出

---

### 2. 全局异常处理器

**文件**: `src/main/java/com/appsbj/starter/exception/GlobalExceptionHandler.java`

#### 功能特性

- ✅ **统一异常处理**: 使用`@ControllerAdvice`统一处理所有Controller异常
- ✅ **支持AJAX请求**: 自动识别AJAX请求，返回JSON格式错误信息
- ✅ **支持普通请求**: 普通请求重定向并显示错误信息
- ✅ **移动端支持**: 自动识别移动端请求，重定向到移动端页面
- ✅ **错误日志记录**: 自动记录异常日志

#### 处理的异常类型

1. **EntityNotFoundException** - 实体不存在异常
   - HTTP状态码: 404
   - 错误类型: EntityNotFound

2. **ValidationException** - 验证异常
   - HTTP状态码: 400
   - 错误类型: ValidationError

3. **AccessDeniedException** - 访问被拒绝异常
   - HTTP状态码: 403
   - 错误类型: AccessDenied

4. **IllegalArgumentException** - 非法参数异常
   - HTTP状态码: 400
   - 错误类型: IllegalArgument

5. **Exception** - 所有未捕获的异常
   - HTTP状态码: 500
   - 错误类型: InternalError

---

## 📝 使用示例

### 在Controller中使用自定义异常

#### 示例1: 实体不存在

```java
@Controller
public class UserController {
    
    @GetMapping("/users/{id}")
    public String show(@PathVariable String id, Model model) {
        User user = userService.findById(UUID.fromString(id));
        if (user == null) {
            throw new EntityNotFoundException("用户不存在");
        }
        model.addAttribute("user", user);
        return "users/detail";
    }
}
```

**效果**:
- **普通请求**: 重定向到上一页或首页，显示"用户不存在"错误信息
- **AJAX请求**: 返回JSON格式错误响应

#### 示例2: 数据验证

```java
@Controller
public class TagController {
    
    @PostMapping("/tags")
    public String save(@ModelAttribute Tag tag, RedirectAttributes redirectAttributes) {
        // 验证标签名称
        if (tag.getName() == null || tag.getName().trim().isEmpty()) {
            throw new ValidationException("标签名称不能为空");
        }
        
        // 验证名称唯一性
        if (tagService.existsByNameAndTagType(tag.getName(), tag.getTagType())) {
            throw new ValidationException("该类型下标签名称已存在");
        }
        
        tagService.save(tag);
        redirectAttributes.addFlashAttribute("successMessage", "保存成功");
        return "redirect:/tags";
    }
}
```

**效果**:
- **普通请求**: 重定向到上一页，显示验证错误信息
- **AJAX请求**: 返回JSON格式错误响应

#### 示例3: 参数验证

```java
@Controller
public class TagController {
    
    @DeleteMapping("/tags/{id}")
    @ResponseBody
    public ResponseEntity<String> delete(@PathVariable String id) {
        try {
            UUID tagId = UUID.fromString(id);
            tagService.deleteById(tagId);
            return ResponseEntity.ok("删除成功");
        } catch (IllegalArgumentException e) {
            // 全局异常处理器会自动处理
            throw new IllegalArgumentException("标签ID格式错误");
        }
    }
}
```

---

## 🔄 AJAX请求响应格式

### 错误响应结构

```json
{
    "code": 404,
    "type": "EntityNotFound",
    "message": "用户不存在"
}
```

### 前端处理示例

```javascript
fetch('/users/123')
    .then(response => {
        if (!response.ok) {
            return response.json().then(err => {
                // 显示错误信息
                alert(err.message);
            });
        }
        return response.json();
    })
    .then(data => {
        // 处理成功响应
    })
    .catch(error => {
        console.error('Error:', error);
    });
```

---

## 📊 异常处理流程

```
Controller抛出异常
    ↓
GlobalExceptionHandler捕获异常
    ↓
判断请求类型（AJAX/普通）
    ↓
AJAX请求 → 返回JSON错误响应
普通请求 → 重定向并显示错误信息
    ↓
记录异常日志
```

---

## 🎯 优势对比

### 优化前

```java
@Controller
public class UserController {
    
    @GetMapping("/users/{id}")
    public String show(@PathVariable String id, Model model, RedirectAttributes redirectAttributes) {
        try {
            User user = userService.findById(UUID.fromString(id));
            if (user == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "用户不存在");
                return "redirect:/users";
            }
            model.addAttribute("user", user);
            return "users/detail";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "用户ID格式错误");
            return "redirect:/users";
        } catch (Exception e) {
            logger.error("查询用户失败", e);
            redirectAttributes.addFlashAttribute("errorMessage", "系统错误，请稍后重试");
            return "redirect:/users";
        }
    }
}
```

**问题**:
- ❌ 每个Controller都要写异常处理代码
- ❌ 异常处理逻辑重复
- ❌ 错误信息不统一
- ❌ AJAX请求需要单独处理

### 优化后

```java
@Controller
public class UserController {
    
    @GetMapping("/users/{id}")
    public String show(@PathVariable String id, Model model) {
        User user = userService.findById(UUID.fromString(id));
        if (user == null) {
            throw new EntityNotFoundException("用户不存在");
        }
        model.addAttribute("user", user);
        return "users/detail";
    }
}
```

**优势**:
- ✅ Controller代码简洁，只需抛出异常
- ✅ 异常处理逻辑统一，无需重复代码
- ✅ 错误信息统一格式
- ✅ 自动支持AJAX和普通请求

---

## 📚 最佳实践

### 1. 使用自定义异常

```java
// ✅ 推荐：使用自定义异常
if (user == null) {
    throw new EntityNotFoundException("用户不存在");
}

// ❌ 不推荐：直接返回错误页面
if (user == null) {
    redirectAttributes.addFlashAttribute("errorMessage", "用户不存在");
    return "redirect:/users";
}
```

### 2. 提供有意义的错误信息

```java
// ✅ 推荐：提供详细的错误信息
throw new ValidationException("标签名称不能为空，且长度不能超过100个字符");

// ❌ 不推荐：错误信息不明确
throw new ValidationException("验证失败");
```

### 3. 在Service层抛出异常

```java
// Service层
public User findById(UUID id) {
    User user = repository.findById(id).orElse(null);
    if (user == null) {
        throw new EntityNotFoundException("用户不存在，ID: " + id);
    }
    return user;
}

// Controller层
@GetMapping("/users/{id}")
public String show(@PathVariable String id, Model model) {
    User user = userService.findById(UUID.fromString(id));
    // 无需检查null，如果不存在会抛出异常
    model.addAttribute("user", user);
    return "users/detail";
}
```

---

## 🔍 错误响应格式

### AJAX请求错误响应

```json
{
    "code": 404,
    "type": "EntityNotFound",
    "message": "用户不存在"
}
```

### 普通请求错误处理

- 错误信息存储在`redirectAttributes`的`errorMessage`中
- 重定向到上一页（Referer）或首页
- 前端页面可以通过`${errorMessage}`显示错误信息

---

## 📝 迁移指南

### 步骤1: 替换try-catch块

**优化前**:
```java
try {
    // 业务逻辑
} catch (Exception e) {
    logError("操作", "失败", e);
    addErrorMessage(redirectAttributes, "操作失败：" + e.getMessage());
    return "redirect:/";
}
```

**优化后**:
```java
// 直接抛出异常，全局异常处理器会自动处理
// 业务逻辑
```

### 步骤2: 使用自定义异常

**优化前**:
```java
if (user == null) {
    addErrorMessage(redirectAttributes, "用户不存在");
    return "redirect:/users";
}
```

**优化后**:
```java
if (user == null) {
    throw new EntityNotFoundException("用户不存在");
}
```

### 步骤3: 移除冗余的错误处理代码

- 移除Controller中的try-catch块
- 移除重复的错误信息设置代码
- 保留业务逻辑代码

---

## ✅ 验证清单

- [x] 创建EntityNotFoundException异常类
- [x] 创建ValidationException异常类
- [x] 创建GlobalExceptionHandler全局异常处理器
- [x] 支持AJAX请求和普通请求
- [x] 支持移动端请求
- [x] 统一错误信息格式
- [x] 自动记录异常日志
- [x] 编译通过

---

## 🎉 总结

通过实现全局异常处理器，成功解决了以下问题：

- ✅ **消除重复代码**: 每个Controller不再需要写异常处理代码
- ✅ **统一错误格式**: 所有错误信息格式统一
- ✅ **支持多种请求**: 自动识别AJAX和普通请求
- ✅ **代码更简洁**: Controller代码更清晰，专注于业务逻辑
- ✅ **易于维护**: 异常处理逻辑集中管理

**全局异常处理机制已实现！** 🎉

