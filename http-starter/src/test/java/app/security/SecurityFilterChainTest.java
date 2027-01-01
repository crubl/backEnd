package app.security;

import app.repository.UserRepository;
import app.user.AppUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.StaticApplicationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.ObjectPostProcessor;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;

/**
 * Проверка правил доступа на уровне HTTP-фильтров без запуска Spring-контекста.
 */
@ExtendWith(MockitoExtension.class)
class SecurityFilterChainTest {

    @Mock
    private UserRepository userRepository;

    private FilterChainProxy proxy;

    private AppUser account(long id, String username, AppUser.Role role) {
        AppUser u = new AppUser(username, "{bcrypt}" + new BCryptPasswordEncoder().encode("pass123"), role);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    @BeforeEach
    void setUp() throws Exception {
        SecurityContextHolder.clearContext();
        lenientStub();
        ObjectPostProcessor<Object> opp = new ObjectPostProcessor<>() {
            @Override
            public <O> O postProcess(O object) { return object; }
        };
        HashMap<Class<?>, Object> sharedObjects = new HashMap<>();
        sharedObjects.put(ApplicationContext.class, new StaticApplicationContext());
        HttpSecurity http = new HttpSecurity(opp, new AuthenticationManagerBuilder(opp), sharedObjects);
        SecurityConfig config = new SecurityConfig();
        SecurityFilterChain chain = config.securityFilterChain(http, new ObjectMapper(),
                new AppUserDetailsService(userRepository));
        proxy = new FilterChainProxy(chain);
    }

    private void lenientStub() {
        lenient().when(userRepository.findByUsername("user1")).thenReturn(Optional.of(account(1L, "user1", AppUser.Role.USER)));
        lenient().when(userRepository.findByUsername("user2")).thenReturn(Optional.of(account(2L, "user2", AppUser.Role.USER)));
        lenient().when(userRepository.findByUsername("admin")).thenReturn(Optional.of(account(99L, "admin", AppUser.Role.ADMIN)));
    }

    private MockHttpServletResponse request(String method, String uri, String credentials) throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest(method, uri);
        req.setServletPath(uri);
        MockHttpServletResponse resp = new MockHttpServletResponse();
        if (credentials != null) {
            String encoded = Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
            req.addHeader("Authorization", "Basic " + encoded);
        }
        proxy.doFilter(req, resp, (r, s) -> ((jakarta.servlet.http.HttpServletResponse) s).setStatus(200));
        return resp;
    }

    @Test
    void anonymousRequest_isUnauthorized() throws Exception {
        MockHttpServletResponse unauthorized = request("GET", "/players", null);
        assertThat(unauthorized.getStatus()).isEqualTo(401);
        assertThat(unauthorized.getHeader("WWW-Authenticate")).contains("Basic");
        assertThat(request("POST", "/auth/register", null).getStatus()).isEqualTo(200);
    }

    @Test
    void user_canReadOwnResources_butCannotPerformAdminOperations() throws Exception {
        assertThat(request("GET", "/auth/login", "user1:pass123").getStatus()).isEqualTo(200);
        assertThat(request("GET", "/players", "user1:pass123").getStatus()).isEqualTo(200);
        assertThat(request("GET", "/tournaments", "user1:pass123").getStatus()).isEqualTo(200);
        assertThat(request("POST", "/players", "user1:pass123").getStatus()).isEqualTo(200);
        assertThat(request("POST", "/tournaments", "user1:pass123").getStatus()).isEqualTo(403);
        assertThat(request("POST", "/tournaments/1/status", "user1:pass123").getStatus()).isEqualTo(403);
        assertThat(request("DELETE", "/tournaments/1", "user1:pass123").getStatus()).isEqualTo(403);
        assertThat(request("GET", "/admin/users", "user1:pass123").getStatus()).isEqualTo(403);
        assertThat(request("POST", "/admin/users", "user1:pass123").getStatus()).isEqualTo(403);
    }

    @Test
    void admin_canPerformServiceOperations() throws Exception {
        assertThat(request("POST", "/tournaments", "admin:pass123").getStatus()).isEqualTo(200);
        assertThat(request("POST", "/tournaments/1/status", "admin:pass123").getStatus()).isEqualTo(200);
        assertThat(request("PUT", "/tournaments/1", "admin:pass123").getStatus()).isEqualTo(200);
        assertThat(request("DELETE", "/tournaments/1", "admin:pass123").getStatus()).isEqualTo(200);
        assertThat(request("GET", "/admin/users", "admin:pass123").getStatus()).isEqualTo(200);
        assertThat(request("POST", "/admin/users", "admin:pass123").getStatus()).isEqualTo(200);
        assertThat(request("DELETE", "/admin/users/2", "admin:pass123").getStatus()).isEqualTo(200);
    }

    @Test
    void wrongPassword_isUnauthorized() throws Exception {
        assertThat(request("GET", "/players", "user1:wrong").getStatus()).isEqualTo(401);
    }
}
