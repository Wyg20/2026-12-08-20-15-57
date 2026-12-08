package com.hsbc.demo;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

/**
 * 银行演示系统启动类。
 *
 * <p>启用方法级安全注解（{@code @PreAuthorize}）并扫描所有模块下的 MyBatis Mapper 接口。</p>
 */
@SpringBootApplication
@EnableMethodSecurity
@MapperScan({
        "com.hsbc.demo.module.user.mapper",
        "com.hsbc.demo.module.account.mapper",
        "com.hsbc.demo.module.transaction.mapper",
        "com.hsbc.demo.module.card.mapper",
        "com.hsbc.demo.module.loan.mapper",
        "com.hsbc.demo.module.wealth.mapper",
        "com.hsbc.demo.module.support.mapper"
})
public class BankDemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(BankDemoApplication.class, args);
    }
}
