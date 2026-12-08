package com.hsbc.demo.config;

import com.hsbc.demo.module.user.entity.SysUser;
import com.hsbc.demo.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** 演示账号兜底：启动后确保 id=1/2/3 三个账号存在且密码为 BCrypt("123456")。 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final SysUserMapper sysUserMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        try {
            String hash = passwordEncoder.encode("123456");
            seed(1L, "demo_customer", "张小明", "310101199001011234", "13800138000", "CUSTOMER", hash);
            seed(2L, "demo_manager", "李经理", "310101198805062345", "13900139000", "MANAGER", hash);
            seed(3L, "demo_admin", "王管理员", "310101198203034567", "13700137000", "ADMIN", hash);
            log.info("演示账号初始化完成：demo_customer / demo_manager / demo_admin（密码 123456）");
        } catch (Exception ex) {
            // 演示环境下数据库未就绪不应阻断应用启动，但需明确日志告警。
            log.error("演示账号初始化失败，请检查数据库种子数据是否可执行", ex);
        }
    }

    private void seed(Long id, String username, String realName, String idCard,
                      String phone, String roleCode, String hash) {
        SysUser existing = sysUserMapper.selectById(id);
        if (existing == null) {
            SysUser user = new SysUser();
            user.setId(id);
            user.setUsername(username);
            user.setPasswordHash(hash);
            user.setRealName(realName);
            user.setIdCard(idCard);
            user.setPhone(phone);
            user.setRoleCode(roleCode);
            user.setKycStatus("VERIFIED");
            user.setStatus("ACTIVE");
            sysUserMapper.insert(user);
            return;
        }
        sysUserMapper.resetDemoAccount(id, username, hash, realName, idCard, phone, roleCode);
    }
}
