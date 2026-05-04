package com.codebuddy.demo.config;

import com.codebuddy.demo.model.PermissionItem;
import com.codebuddy.demo.model.SystemSetting;
import com.codebuddy.demo.model.UserAccount;
import com.codebuddy.demo.model.UserGroup;
import com.codebuddy.demo.repository.PermissionItemRepository;
import com.codebuddy.demo.repository.SystemSettingRepository;
import com.codebuddy.demo.repository.UserAccountRepository;
import com.codebuddy.demo.repository.UserGroupRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.LinkedHashSet;
import java.util.List;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner initDemoData(UserAccountRepository userAccountRepository,
                                          UserGroupRepository userGroupRepository,
                                          PermissionItemRepository permissionItemRepository,
                                          SystemSettingRepository systemSettingRepository,
                                          PasswordEncoder passwordEncoder) {
        return args -> {
            UserAccount admin = userAccountRepository.findByUsername("admin")
                    .orElseGet(() -> {
                        UserAccount user = new UserAccount();
                        user.setUsername("admin");
                        user.setPassword(passwordEncoder.encode("123456"));
                        return userAccountRepository.save(user);
                    });

            PermissionItem userManage = ensurePermission(permissionItemRepository, "USER_MANAGE", "用户管理", "用户管理", "查看和维护系统用户");
            PermissionItem groupManage = ensurePermission(permissionItemRepository, "GROUP_MANAGE", "用户组管理", "组织权限", "维护用户组与组成员");
            PermissionItem permissionManage = ensurePermission(permissionItemRepository, "PERMISSION_MANAGE", "权限管理", "组织权限", "维护权限点定义");
            PermissionItem reportView = ensurePermission(permissionItemRepository, "REPORT_VIEW", "报表查询", "报表分析", "查询系统审计日志与统计信息");
            PermissionItem settingManage = ensurePermission(permissionItemRepository, "SETTING_MANAGE", "系统设置", "系统设置", "维护系统配置项");
            PermissionItem babyCareManage = ensurePermission(permissionItemRepository, "BABY_CARE_MANAGE", "宝宝记录", "宝宝照护", "记录新生儿喝奶与便便时间并查看照护报表");

            UserGroup adminGroup = userGroupRepository.findByCode("ADMIN")
                    .orElseGet(() -> {
                        UserGroup group = new UserGroup();
                        group.setCode("ADMIN");
                        group.setName("超级管理员");
                        group.setDescription("拥有全部菜单与管理能力");
                        group.setUsers(new LinkedHashSet<>());
                        group.setPermissions(new LinkedHashSet<>());
                        return group;
                    });
            ensureGroupUser(adminGroup, admin);
            ensureGroupPermission(adminGroup, userManage);
            ensureGroupPermission(adminGroup, groupManage);
            ensureGroupPermission(adminGroup, permissionManage);
            ensureGroupPermission(adminGroup, reportView);
            ensureGroupPermission(adminGroup, settingManage);
            ensureGroupPermission(adminGroup, babyCareManage);
            userGroupRepository.save(adminGroup);

            ensureSetting(systemSettingRepository, "system_title", "系统标题", "界面配置", "智能执行系统");
            ensureSetting(systemSettingRepository, "welcome_notice", "欢迎公告", "欢迎页", "欢迎进入智能执行系统，所有用户、权限与配置变更都会进入审计日志。");
            ensureSetting(systemSettingRepository, "security_notice", "安全公告", "欢迎页", "建议定期轮换高权限账号密码，并及时回收不再使用的权限与用户组。");
            ensureSetting(systemSettingRepository, "report_notice", "报表公告", "欢迎页", "报表查询支持按模块、关键字和时间范围过滤操作记录。");
            ensureSetting(systemSettingRepository, "maintenance_mode", "维护模式", "系统设置", "false");
            ensureSetting(systemSettingRepository, "theme_name", "界面主题", "系统设置", "默认蓝白主题");
            ensureSetting(systemSettingRepository, "wechat_mp_enabled", "微信公众号授权登录开关", "微信登录", "");
            ensureSetting(systemSettingRepository, "wechat_mp_app_id", "公众号 AppID", "微信登录", "");
            ensureSetting(systemSettingRepository, "wechat_mp_app_secret", "公众号 AppSecret", "微信登录", "");
            ensureSetting(systemSettingRepository, "wechat_mp_redirect_uri", "微信 OAuth 回调地址", "微信登录", "");
            ensureSetting(systemSettingRepository, "wechat_mp_frontend_login_url", "前端登录页地址", "微信登录", "");
            ensureSetting(systemSettingRepository, "wechat_mp_scope", "网页授权作用域", "微信登录", "");
            ensureSetting(systemSettingRepository, "wechat_mp_auto_create_user", "首次微信登录自动创建账号", "微信登录", "");
            ensureSetting(systemSettingRepository, "wechat_mp_default_group_code", "自动创建账号默认用户组编码", "微信登录", "");
        };
    }

    private PermissionItem ensurePermission(PermissionItemRepository repository,
                                            String code,
                                            String name,
                                            String module,
                                            String description) {
        return repository.findAll().stream()
                .filter(item -> code.equals(item.getCode()))
                .findFirst()
                .orElseGet(() -> {
                    PermissionItem item = new PermissionItem();
                    item.setCode(code);
                    item.setName(name);
                    item.setModule(module);
                    item.setDescription(description);
                    return repository.save(item);
                });
    }

    private void ensureSetting(SystemSettingRepository repository,
                               String key,
                               String name,
                               String category,
                               String value) {
        repository.findBySettingKey(key)
                .orElseGet(() -> {
                    SystemSetting setting = new SystemSetting();
                    setting.setSettingKey(key);
                    setting.setName(name);
                    setting.setCategory(category);
                    setting.setValue(value);
                    return repository.save(setting);
                });
    }

    private void ensureGroupUser(UserGroup group, UserAccount user) {
        boolean exists = group.getUsers().stream()
                .anyMatch(item -> item.getId() != null && item.getId().equals(user.getId()));
        if (!exists) {
            group.getUsers().add(user);
        }
    }

    private void ensureGroupPermission(UserGroup group, PermissionItem permission) {
        boolean exists = group.getPermissions().stream()
                .anyMatch(item -> permission.getCode().equals(item.getCode()));
        if (!exists) {
            group.getPermissions().add(permission);
        }
    }
}
