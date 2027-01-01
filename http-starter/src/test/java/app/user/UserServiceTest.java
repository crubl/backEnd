package app.user;

import app.exception.ConflictException;
import app.exception.NotFoundException;
import app.exception.ValidationException;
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
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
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

    private AppUser account(long id, String username, AppUser.Role role) {
        AppUser u = new AppUser(username, "hash", role);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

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
    void create_trimsUsername() {
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(userRepository.save(any(AppUser.class))).thenAnswer(inv -> inv.getArgument(0));

        AppUser u = service.create("  alice  ", "pass123", AppUser.Role.USER);

        assertThat(u.getUsername()).isEqualTo("alice");
    }

    @Test
    void create_duplicateUsername_throwsConflict() {
        when(userRepository.existsByUsername("alice")).thenReturn(true);
        assertThatThrownBy(() -> service.create("alice", "pass123", AppUser.Role.USER))
                .isInstanceOf(ConflictException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void create_usernameWithColon_throwsValidation() {
        assertThatThrownBy(() -> service.create("a:b", "pass123", AppUser.Role.USER))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("username");
        verify(userRepository, never()).existsByUsername(any());
    }

    @Test
    void create_usernameWithSpaceOrControlChars_throwsValidation() {
        assertThatThrownBy(() -> service.create("a b", "pass123", AppUser.Role.USER))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> service.create("ab\ncd", "pass123", AppUser.Role.USER))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> service.create("ab", "pass123", AppUser.Role.USER))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void create_withShortPassword_throwsValidation() {
        assertThatThrownBy(() -> service.create("alice", "a", AppUser.Role.USER))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void changeRole_promotesUserToAdmin() {
        AppUser u = account(2L, "bob", AppUser.Role.USER);
        when(userRepository.findAllByRoleForUpdate(AppUser.Role.ADMIN)).thenReturn(List.of());
        when(userRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(u));

        service.changeRole(2L, AppUser.Role.ADMIN, 99L);

        assertThat(u.getRole()).isEqualTo(AppUser.Role.ADMIN);
    }

    @Test
    void changeRole_selfDemotion_throwsConflict() {
        AppUser admin = account(1L, "admin", AppUser.Role.ADMIN);
        when(userRepository.findAllByRoleForUpdate(AppUser.Role.ADMIN)).thenReturn(List.of(admin));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.changeRole(1L, AppUser.Role.USER, 1L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("собственной");
        assertThat(admin.getRole()).isEqualTo(AppUser.Role.ADMIN);
    }

    @Test
    void changeRole_demotingLastAdmin_throwsConflict() {
        AppUser admin = account(1L, "admin", AppUser.Role.ADMIN);
        when(userRepository.findAllByRoleForUpdate(AppUser.Role.ADMIN)).thenReturn(List.of(admin));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.changeRole(1L, AppUser.Role.USER, 99L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("последнего");
        assertThat(admin.getRole()).isEqualTo(AppUser.Role.ADMIN);
    }

    @Test
    void changeRole_demotingAnotherAdmin_whenAnotherAdminRemains_succeeds() {
        AppUser actor = account(1L, "admin", AppUser.Role.ADMIN);
        AppUser target = account(2L, "admin2", AppUser.Role.ADMIN);
        when(userRepository.findAllByRoleForUpdate(AppUser.Role.ADMIN)).thenReturn(List.of(actor, target));
        when(userRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(target));

        service.changeRole(2L, AppUser.Role.USER, 1L);

        assertThat(target.getRole()).isEqualTo(AppUser.Role.USER);
    }

    @Test
    void changeRole_whenRoleNull_throwsValidation() {
        assertThatThrownBy(() -> service.changeRole(2L, null, 1L))
                .isInstanceOf(ValidationException.class);
        verifyNoInteractions(userRepository);
    }

    @Test
    void delete_self_throwsConflict() {
        AppUser admin = account(1L, "admin", AppUser.Role.ADMIN);
        when(userRepository.findAllByRoleForUpdate(AppUser.Role.ADMIN)).thenReturn(List.of(admin));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.delete(1L, 1L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("собственную");
        verify(userRepository, never()).delete(any());
    }

    @Test
    void delete_lastAdmin_throwsConflict() {
        AppUser admin = account(1L, "admin", AppUser.Role.ADMIN);
        when(userRepository.findAllByRoleForUpdate(AppUser.Role.ADMIN)).thenReturn(List.of(admin));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.delete(1L, 99L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("последнего");
        verify(userRepository, never()).delete(any());
    }

    @Test
    void delete_otherAdmin_whenAnotherAdminRemains_succeeds() {
        AppUser actor = account(1L, "admin", AppUser.Role.ADMIN);
        AppUser target = account(2L, "admin2", AppUser.Role.ADMIN);
        when(userRepository.findAllByRoleForUpdate(AppUser.Role.ADMIN)).thenReturn(List.of(actor, target));
        when(userRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(target));

        service.delete(2L, 1L);

        verify(userRepository).delete(target);
    }

    @Test
    void delete_regularUser_succeeds() {
        AppUser target = account(3L, "bob", AppUser.Role.USER);
        when(userRepository.findAllByRoleForUpdate(AppUser.Role.ADMIN)).thenReturn(List.of());
        when(userRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(target));

        service.delete(3L, 1L);

        verify(userRepository).delete(target);
    }

    @Test
    void delete_whenMissing_throwsNotFound() {
        when(userRepository.findAllByRoleForUpdate(AppUser.Role.ADMIN)).thenReturn(List.of());
        when(userRepository.findByIdForUpdate(42L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.delete(42L, 1L)).isInstanceOf(NotFoundException.class);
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
    void assignOwner_withNullUserId_throwsValidation() {
        assertThatThrownBy(() -> service.assignOwner(10L, null))
                .isInstanceOf(ValidationException.class);
        verifyNoInteractions(playerRepository, userRepository);
    }
}
