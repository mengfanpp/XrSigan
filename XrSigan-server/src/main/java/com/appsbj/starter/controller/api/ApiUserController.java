package com.appsbj.starter.controller.api;

import com.appsbj.starter.base.dto.ApiResponse;
import com.appsbj.starter.dto.UserInfoDto;
import com.appsbj.starter.user.entity.User;
import com.appsbj.starter.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * API用户控制器
 * 提供移动端用户管理接口
 * 
 * @author XrSigan
 * @version 1.0.0
 */
@RestController
@RequestMapping("/api/v1/users")
public class ApiUserController {
    
    private static final Logger logger = LoggerFactory.getLogger(ApiUserController.class);
    
    @Autowired
    private UserService userService;
    
    /**
     * 获取用户列表（分页）
     * 返回格式与 /me 接口一致，只是多一个 id 字段
     * 
     * @param page 页码（从0开始）
     * @param size 每页大小
     * @param keyword 关键词（用户名、真实姓名、邮箱）
     * @param status 状态
     * @return 用户分页列表（UserInfoDto格式）
     */
    @GetMapping
    @PreAuthorize("hasPermission('user', 'read')")
    public ResponseEntity<ApiResponse<Page<UserInfoDto>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        
        try {
            Pageable pageable = PageRequest.of(page, size);
            Page<User> users = userService.findUsers(keyword, null, status, pageable);
            
            // 填充组织机构名称
            userService.fillOrganizationNames(users.getContent());
            
            // 转换为UserInfoDto（包含id字段）
            Page<UserInfoDto> userInfoPage = users.map(UserInfoDto::from);
            
            return ResponseEntity.ok(ApiResponse.success("获取成功", userInfoPage));
        } catch (Exception e) {
            logger.error("获取用户列表失败: {}", e.getMessage(), e);
            return ResponseEntity.ok(ApiResponse.error("获取用户列表失败：" + e.getMessage()));
        }
    }
    
    /**
     * 获取用户详情
     * 返回格式与 /me 接口一致，只是多一个 id 字段
     * 
     * @param id 用户ID
     * @return 用户信息（UserInfoDto格式）
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasPermission('user', 'read')")
    public ResponseEntity<ApiResponse<UserInfoDto>> get(@PathVariable String id) {
        try {
            User user = userService.findById(UUID.fromString(id));
            if (user == null) {
                return ResponseEntity.ok(ApiResponse.error("用户不存在"));
            }
            
            // 填充组织机构名称
            userService.fillOrganizationNames(java.util.Collections.singletonList(user));
            
            // 转换为UserInfoDto（包含id字段）
            UserInfoDto userInfo = UserInfoDto.from(user);
            
            return ResponseEntity.ok(ApiResponse.success("获取成功", userInfo));
        } catch (IllegalArgumentException e) {
            logger.warn("无效的用户ID: {}", id);
            return ResponseEntity.ok(ApiResponse.error("无效的用户ID"));
        } catch (Exception e) {
            logger.error("获取用户详情失败: {}", e.getMessage(), e);
            return ResponseEntity.ok(ApiResponse.error("获取用户详情失败：" + e.getMessage()));
        }
    }
    
    /**
     * 获取当前登录用户信息
     * 返回格式与登录接口一致（UserInfoDto）
     * 
     * @return 当前用户信息
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserInfoDto>> getCurrentUser() {
        try {
            // 从SecurityContext获取当前用户
            String username = org.springframework.security.core.context.SecurityContextHolder
                    .getContext()
                    .getAuthentication()
                    .getName();
            
            User user = userService.findByUsername(username);
            if (user == null) {
                return ResponseEntity.ok(ApiResponse.error("用户不存在"));
            }
            
            // 填充组织机构名称
            userService.fillOrganizationNames(java.util.Collections.singletonList(user));
            
            // 创建精简的用户信息DTO（与登录接口返回格式一致，不包含id）
            UserInfoDto userInfo = UserInfoDto.from(user);
            userInfo.setId(null); // me接口不返回id（null值会被@JsonInclude忽略，不会出现在响应中）
            
            return ResponseEntity.ok(ApiResponse.success("获取成功", userInfo));
        } catch (Exception e) {
            logger.error("获取当前用户信息失败: {}", e.getMessage(), e);
            return ResponseEntity.ok(ApiResponse.error("获取当前用户信息失败：" + e.getMessage()));
        }
    }
}

