package app.user;

import app.exception.ConflictException;
import app.exception.NotFoundException;
import app.player.NoobPlayer;
import app.player.Player;
import app.repository.PlayerRepository;
import app.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PlayerRepository playerRepository;

    private PasswordEncoder encoder;
    private UserService service;

    @BeforeEach
    void setUp() {
        encoder = new BCryptPasswordEncoder();
        service = new UserService(userRepository, playerRepository, encoder);
    }

    @Test
    void create_withAdminRole_assignsRoleAndEncodesPassword() {
        when(userRepository.existsByUsername("root2")).thenReturn(false);
        when(userRepository.save(any(AppUser.class))).thenAnswer(inv -> inv.getArgument(0));

        AppUser u = service.create("root2", "pass123", AppUser.Role.ADMIN);

        assertThat(u.getRole()).isEqualTo(AppUser.Role.ADMIN);
        assertThat(encoder.matches("pass123", u.getPassword())).isTrue();
    }

    @Test
    void create_duplicateUsername_throwsConflict() {
        when(userRepository.existsByUsername("alice")).thenReturn(true);
        assertThatThrownBy(() -> service.create("alice", "pass123", AppUser.Role.USER))
                .isInstanceOf(ConflictException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void assignOwner_attachesLegacyPlayerToUser() {
        Player legacy = new NoobPlayer("Legacy Player");
        AppUser alice = new AppUser("alice", "hash", AppUser.Role.USER);
        when(playerRepository.findById(10L)).thenReturn(Optional.of(legacy));
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(playerRepository.findByOwnerId(1L)).thenReturn(Optional.empty());

        Player result = service.assignOwner(10L, 1L);

        assertThat(result.getOwner()).isEqualTo(alice);
        assertThat(result.getName()).isEqualTo("Legacy Player");
        assertThat(result.getExp()).isZero();
    }

    @Test
    void assignOwner_whenUserAlreadyHasPlayer_throwsConflict() {
        Player legacy = new NoobPlayer("Legacy Player");
        AppUser alice = new AppUser("alice", "hash", AppUser.Role.USER);
        when(playerRepository.findById(10L)).thenReturn(Optional.of(legacy));
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));
        when(playerRepository.findByOwnerId(1L)).thenReturn(Optional.of(new NoobPlayer("Alice Old")));

        assertThatThrownBy(() -> service.assignOwner(10L, 1L))
                .isInstanceOf(ConflictException.class);
        assertThat(legacy.getOwner()).isNull();
    }

    @Test
    void changeRole_updatesRole() {
        AppUser u = new AppUser("bob", "hash", AppUser.Role.USER);
        when(userRepository.findById(2L)).thenReturn(Optional.of(u));

        service.changeRole(2L, AppUser.Role.ADMIN);

        assertThat(u.getRole()).isEqualTo(AppUser.Role.ADMIN);
    }

    @Test
    void delete_whenMissing_throwsNotFound() {
        when(userRepository.findById(42L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.delete(42L)).isInstanceOf(NotFoundException.class);
    }
}
