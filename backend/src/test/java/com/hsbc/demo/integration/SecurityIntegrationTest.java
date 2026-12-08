package com.hsbc.demo.integration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hsbc.demo.common.PageResult;
import com.hsbc.demo.module.account.service.AccountService;
import com.hsbc.demo.module.card.service.CardService;
import com.hsbc.demo.module.loan.service.LoanService;
import com.hsbc.demo.module.support.service.SupportService;
import com.hsbc.demo.module.transaction.service.TransactionService;
import com.hsbc.demo.module.user.mapper.SysUserMapper;
import com.hsbc.demo.module.user.service.UserService;
import com.hsbc.demo.module.user.vo.LoginVO;
import com.hsbc.demo.module.wealth.service.WealthService;
import com.hsbc.demo.security.JwtTokenProvider;
import com.hsbc.demo.security.UserPrincipal;
import java.util.Collections;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 运行时鉴权集成测试：加载真实 Spring Security 过滤链、JwtTokenProvider 与全部 Controller，
 * 仅 Mock 数据访问层（本地 MySQL 实例不属于本 Demo，无法提供 hsbc_demo 库）。
 *
 * <p>验证目标：JWT 注入、未认证 401、角色隔离 403、登录放行与请求绑定。</p>
 */
@SpringBootTest(properties = {
        "spring.datasource.hikari.connection-timeout=1000",
        "logging.level.com.hsbc.demo=INFO"
})
@AutoConfigureMockMvc
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean private AccountService accountService;
    @MockitoBean private CardService cardService;
    @MockitoBean private LoanService loanService;
    @MockitoBean private SupportService supportService;
    @MockitoBean private TransactionService transactionService;
    @MockitoBean private UserService userService;
    @MockitoBean private WealthService wealthService;
    @MockitoBean private SysUserMapper sysUserMapper;
    @MockitoBean private StringRedisTemplate stringRedisTemplate;

    private String bearer(long userId, String username, String roleCode) {
        UserPrincipal principal = new UserPrincipal(userId, username, roleCode, "hash");
        return "Bearer " + jwtTokenProvider.createToken(principal);
    }

    private static final String CUSTOMER = "customer-token";
    private static final String MANAGER = "manager-token";
    private static final String ADMIN = "admin-token";

    private String auth(String which) {
        switch (which) {
            case MANAGER:
                return bearer(2L, "demo_manager", "MANAGER");
            case ADMIN:
                return bearer(3L, "demo_admin", "ADMIN");
            default:
                return bearer(1L, "demo_customer", "CUSTOMER");
        }
    }

    @Test
    @DisplayName("未携带 Token 访问受保护接口返回 401 且错误码为 1002")
    void noTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1002));
    }

    @Test
    @DisplayName("伪造 Token 被拒绝，返回 401")
    void forgedTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/accounts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer forged.token.value"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("角色隔离：客户访问 /api/admin/users 返回 403 且错误码为 1003")
    void customerCannotAccessAdminUsers() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, auth(CUSTOMER)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(1003));
    }

    @Test
    @DisplayName("角色隔离：经理也不能访问 /api/admin/users，管理员可以")
    void onlyAdminCanAccessAdminUsers() throws Exception {
        when(userService.listUsers(anyInt(), anyInt())).thenReturn(PageResult.empty(1, 10));

        mockMvc.perform(get("/api/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, auth(MANAGER)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, auth(ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.page").value(1));
    }

    @Test
    @DisplayName("角色隔离：客户访问 /api/loans/pending 返回 403，经理与管理员返回 200")
    void pendingLoansRoleIsolation() throws Exception {
        when(loanService.pending()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/loans/pending")
                        .header(HttpHeaders.AUTHORIZATION, auth(CUSTOMER)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/loans/pending")
                        .header(HttpHeaders.AUTHORIZATION, auth(MANAGER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        mockMvc.perform(get("/api/loans/pending")
                        .header(HttpHeaders.AUTHORIZATION, auth(ADMIN)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("角色隔离：客户不能查看回拨工单列表，经理可以")
    void callbackTicketRoleIsolation() throws Exception {
        when(supportService.callbacks()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/support/callbacks")
                        .header(HttpHeaders.AUTHORIZATION, auth(CUSTOMER)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/support/callbacks")
                        .header(HttpHeaders.AUTHORIZATION, auth(MANAGER)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("JWT 主体正确注入：客户查询本人账户时 userId=1")
    void jwtPrincipalInjectedIntoController() throws Exception {
        when(accountService.listMyAccounts(1L)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/accounts")
                        .header(HttpHeaders.AUTHORIZATION, auth(CUSTOMER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        verify(accountService).listMyAccounts(1L);
    }

    @Test
    @DisplayName("登录接口 permitAll，返回 JWT 与角色")
    void loginIsPermitAllAndReturnsJwt() throws Exception {
        LoginVO vo = new LoginVO();
        vo.setToken("issued-jwt-token");
        vo.setRole("CUSTOMER");
        when(userService.login(any())).thenReturn(vo);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"demo_customer\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.token").value("issued-jwt-token"))
                .andExpect(jsonPath("$.data.role").value("CUSTOMER"));
    }

    @Test
    @DisplayName("客户提交回拨工单接口路由与请求体绑定正确")
    void customerCanSubmitCallback() throws Exception {
        mockMvc.perform(post("/api/support/callback")
                        .header(HttpHeaders.AUTHORIZATION, auth(CUSTOMER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"13800138000\",\"subject\":\"咨询贷款利率\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        verify(supportService).callback(org.mockito.ArgumentMatchers.eq(1L), any());
    }
}
