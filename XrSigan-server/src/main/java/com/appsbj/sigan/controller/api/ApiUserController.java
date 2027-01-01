package com.appsbj.sigan.controller.api;

import com.appsbj.sigan.base.dto.ApiResponse;
import com.appsbj.sigan.dto.UserInfoDto;
import com.appsbj.sigan.user.entity.User;
import com.appsbj.sigan.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前登录用户接口。用户目录只通过管理端 {@code /api/v1/admin/users} 提供。
 */
@RestController
@RequestMapping("/api/v1/users")
public class ApiUserController {

    private static final Logger logger = LoggerFactory.getLogger(ApiUserController.class);

    @Autowired
    private UserService userService;

    /**
     * 获取当前登录用户信息
     *
     * @return 当前用户信息
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserInfoDto>> getCurrentUser() {
        try {
            String username = org.springframework.security.core.context.SecurityContextHolder
                    .getContext()
                    .getAuthentication()
                    .getName();

            User user = userService.findByUsername(username);
            if (user == null) {
                return ResponseEntity.ok(ApiResponse.error("用户不存在"));
            }

            userService.fillOrganizationNames(java.util.Collections.singletonList(user));

            UserInfoDto userInfo = UserInfoDto.from(user);
            userInfo.setId(null);
            return ResponseEntity.ok(ApiResponse.success("获取成功", userInfo));
        } catch (Exception e) {
            logger.error("获取当前用户信息失败: {}", e.getMessage(), e);
            return ResponseEntity.ok(ApiResponse.error("获取当前用户信息失败：" + e.getMessage()));
        }
    }
}
