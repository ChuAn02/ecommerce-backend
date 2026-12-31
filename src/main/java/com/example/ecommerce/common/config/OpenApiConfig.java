package com.example.ecommerce.common.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import java.util.Map;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.util.ClassUtils;
import org.springframework.web.method.HandlerMethod;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "E-commerce API",
        version = "v1",
        description = "REST API for the multi-vendor e-commerce platform"))
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT")
public class OpenApiConfig {
    @Bean
    OperationCustomizer apiOperationDescriptions() {
        Map<String, String> descriptions = Map.ofEntries(
                Map.entry("AuthController#register", "Tạo tài khoản khách hàng mới và gửi email xác thực đến địa chỉ đã đăng ký."),
                Map.entry("AuthController#login", "Xác thực email và mật khẩu, sau đó trả về access token cùng refresh token."),
                Map.entry("AuthController#refresh", "Đổi refresh token hiện tại lấy cặp access token và refresh token mới."),
                Map.entry("AuthController#logout", "Thu hồi refresh token được gửi trong request để kết thúc phiên đăng nhập tương ứng."),
                Map.entry("AuthController#verifyEmail", "Xác thực địa chỉ email bằng token nhận được trong email đăng ký."),
                Map.entry("AuthController#forgotPassword", "Yêu cầu gửi email đặt lại mật khẩu nếu địa chỉ email thuộc một tài khoản hiện có."),
                Map.entry("AuthController#resetPassword", "Đặt mật khẩu mới bằng token đặt lại mật khẩu còn hiệu lực."),
                Map.entry("AuthSessionController#list", "Liệt kê các phiên đăng nhập của người dùng hiện tại. Yêu cầu access token hợp lệ."),
                Map.entry("AuthSessionController#revoke", "Thu hồi phiên đăng nhập có ID đã cho của người dùng hiện tại. Yêu cầu access token hợp lệ."),
                Map.entry("AuthSessionController#revokeAll", "Thu hồi tất cả refresh token của người dùng hiện tại. Yêu cầu access token hợp lệ."),
                Map.entry("AuthAdministrationController#listRoles", "Liệt kê các role hiện có. Yêu cầu access token của quản trị viên có ROLE_ADMIN."),
                Map.entry("AuthAdministrationController#createRole", "Tạo role mới. Yêu cầu access token của quản trị viên có ROLE_ADMIN."),
                Map.entry("AuthAdministrationController#getRole", "Lấy thông tin role theo ID. Yêu cầu access token của quản trị viên có ROLE_ADMIN."),
                Map.entry("AuthAdministrationController#updateRole", "Cập nhật một phần thông tin role theo ID. Yêu cầu access token của quản trị viên có ROLE_ADMIN."),
                Map.entry("AuthAdministrationController#deleteRole", "Xóa role theo ID. Yêu cầu access token của quản trị viên có ROLE_ADMIN."),
                Map.entry("AuthAdministrationController#listPermissions", "Liệt kê các permission hiện có. Yêu cầu access token của quản trị viên có ROLE_ADMIN."),
                Map.entry("AuthAdministrationController#createPermission", "Tạo permission mới. Yêu cầu access token của quản trị viên có ROLE_ADMIN."),
                Map.entry("AuthAdministrationController#getPermission", "Lấy thông tin permission theo ID. Yêu cầu access token của quản trị viên có ROLE_ADMIN."),
                Map.entry("AuthAdministrationController#updatePermission", "Cập nhật một phần thông tin permission theo ID. Yêu cầu access token của quản trị viên có ROLE_ADMIN."),
                Map.entry("AuthAdministrationController#deletePermission", "Xóa permission theo ID. Yêu cầu access token của quản trị viên có ROLE_ADMIN."),
                Map.entry("AuthAdministrationController#rolesForUser", "Liệt kê role được gán cho người dùng theo ID. Yêu cầu access token của quản trị viên có ROLE_ADMIN."),
                Map.entry("AuthAdministrationController#assignRole", "Gán role cho người dùng theo ID. Yêu cầu access token của quản trị viên có ROLE_ADMIN."),
                Map.entry("AuthAdministrationController#removeRole", "Gỡ role khỏi người dùng theo ID. Yêu cầu access token của quản trị viên có ROLE_ADMIN."),
                Map.entry("AuthAdministrationController#permissionsForRole", "Liệt kê permission được gán cho role theo ID. Yêu cầu access token của quản trị viên có ROLE_ADMIN."),
                Map.entry("AuthAdministrationController#assignPermission", "Gán permission cho role. Yêu cầu access token của quản trị viên có ROLE_ADMIN."),
                Map.entry("AuthAdministrationController#removePermission", "Gỡ permission khỏi role. Yêu cầu access token của quản trị viên có ROLE_ADMIN."));

        return (Operation operation, HandlerMethod handlerMethod) -> {
            String controllerName = ClassUtils.getUserClass(handlerMethod.getBeanType()).getSimpleName();
            String key = controllerName + "#" + handlerMethod.getMethod().getName();
            String description = descriptions.get(key);
            if (description != null) {
                operation.setDescription(description);
            }
            if (controllerName.equals("AuthSessionController")
                    || controllerName.equals("AuthAdministrationController")) {
                operation.addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
            }
            return operation;
        };
    }

    @Bean
    WebSecurityCustomizer openApiWebSecurityCustomizer() {
        return web -> web.ignoring().requestMatchers(
                "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**");
    }
}
