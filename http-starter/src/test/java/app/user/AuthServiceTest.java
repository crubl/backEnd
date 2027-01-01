package app.user;

import app.exception.ConflictException;
import app.exception.ValidationException;
import app.repository.PlayerRepository;
import app.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PlayerRepository playerRepository;

    private PasswordEncoder encoder;
    private AuthService service;

    @BeforeEach
    void setUp() {
        encoder = new BCryptPasswordEncoder();
        service = new AuthService(new UserService(userRepository, playerRepository, encoder));
    }

    @Test
    void register_encodesPassword_andAssignsUserRole() {
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(userRepository.save(any(AppUser.class))).thenAnswer(inv -> inv.getArgument(0));

        AppUser u = service.register("alice", "secret123");

        assertThat(u.getUsername()).isEqualTo("alice");
        assertThat(u.getRole()).isEqualTo(AppUser.Role.USER);
        assertThat(encoder.matches("secret123", u.getPassword())).isTrue();
        assertThat(u.getPassword()).isNotEqualTo("secret123");
    }

    @Test
    void register_whenUsernameTaken_throwsConflict() {
        when(userRepository.existsByUsername("alice")).thenReturn(true);
        assertThatThrownBy(() -> service.register("alice", "secret123"))
                .isInstanceOf(ConflictException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_withColonInUsername_throwsValidation() {
        assertThatThrownBy(() -> service.register("a:b", "secret123"))
                .isInstanceOf(ValidationException.class);
        verify(userRepository, never()).existsByUsername(any());
    }

    @Test
    void register_withBlankUsername_throwsValidation() {
        assertThatThrownBy(() -> service.register("  ", "secret123"))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void register_withShortPassword_throwsValidation() {
        assertThatThrownBy(() -> service.register("alice", "a"))
                .isInstanceOf(ValidationException.class);
    }
}
