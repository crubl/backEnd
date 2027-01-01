package app.user;

import app.repository.PlayerRepository;
import app.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminInitializerTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PlayerRepository playerRepository;

    private PasswordEncoder encoder;
    private UserService userService;

    @BeforeEach
    void setUp() {
        encoder = new BCryptPasswordEncoder();
        userService = new UserService(userRepository, playerRepository, encoder);
    }

    @Test
    void run_withoutEnvironmentCredentials_doesNotCreateAdmin() {
        new AdminInitializer(userService, "", "").run(null);
        verifyNoInteractions(userRepository);
    }

    @Test
    void run_withCredentials_createsAdminWithEncodedPassword() {
        when(userRepository.existsByUsername("admin")).thenReturn(false);
        when(userRepository.save(any(AppUser.class))).thenAnswer(inv -> inv.getArgument(0));

        new AdminInitializer(userService, "admin", "StrongPass123").run(null);

        ArgumentCaptor<AppUser> captor = ArgumentCaptor.forClass(AppUser.class);
        verify(userRepository).save(captor.capture());
        AppUser saved = captor.getValue();
        assertThat(saved.getUsername()).isEqualTo("admin");
        assertThat(saved.getRole()).isEqualTo(AppUser.Role.ADMIN);
        assertThat(encoder.matches("StrongPass123", saved.getPassword())).isTrue();
    }

    @Test
    void run_whenAdminAlreadyExists_doesNotFailStartup() {
        when(userRepository.existsByUsername("admin")).thenReturn(true);

        assertThatCode(() -> new AdminInitializer(userService, "admin", "StrongPass123").run(null))
                .doesNotThrowAnyException();
        verify(userRepository, never()).save(any());
    }

    @Test
    void run_withInvalidCredentials_doesNotFailStartup() {
        assertThatCode(() -> new AdminInitializer(userService, "a:b", "StrongPass123").run(null))
                .doesNotThrowAnyException();
        verifyNoInteractions(userRepository);
    }
}
