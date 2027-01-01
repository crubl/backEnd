package app.player;

import app.exception.ConflictException;
import app.exception.ForbiddenException;
import app.exception.NotFoundException;
import app.exception.ValidationException;
import app.repository.PlayerRepository;
import app.repository.UserRepository;
import app.user.AppUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlayerServiceTest {

    @Mock
    private PlayerRepository playerRepo;
    @Mock
    private UserRepository userRepository;

    private PlayerService service;

    private AppUser user(long id, String username) {
        AppUser u = new AppUser(username, "hash", AppUser.Role.USER);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    @BeforeEach
    void setUp() {
        service = new PlayerService(playerRepo, userRepository);
    }

    @Test
    void create_withValidData_assignsOwner() {
        AppUser owner = user(1L, "alice");
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(playerRepo.save(any(Player.class))).thenAnswer(inv -> inv.getArgument(0));

        Player result = service.create("Ivan", "NOOB", 1L);

        assertThat(result).isInstanceOf(NoobPlayer.class);
        assertThat(result.getName()).isEqualTo("Ivan");
        assertThat(result.getOwner()).isEqualTo(owner);
    }

    @Test
    void create_whenUserAlreadyHasPlayer_throwsConflict() {
        when(playerRepo.findByOwnerId(1L)).thenReturn(Optional.of(new NoobPlayer("Existing")));

        assertThatThrownBy(() -> service.create("Ivan", "NOOB", 1L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("уже есть профиль");
        verify(playerRepo, never()).save(any());
    }

    @Test
    void create_withBlankName_throwsValidationException() {
        assertThatThrownBy(() -> service.create("", "NOOB", 1L))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void create_withNullType_throwsValidationException() {
        assertThatThrownBy(() -> service.create("Ivan", null, 1L))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void create_withTooLongName_throwsValidationException() {
        assertThatThrownBy(() -> service.create("x".repeat(256), "NOOB", 1L))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("255");
    }

    @Test
    void create_withUnknownType_throwsValidationException() {
        assertThatThrownBy(() -> service.create("Ivan", "GOD", 1L))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Неизвестный тип");
    }

    @Test
    void getById_whenNotExists_throwsNotFoundException() {
        when(playerRepo.findById(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getById(999L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getById_whenIdNotPositive_throwsValidationException() {
        assertThatThrownBy(() -> service.getById(0L))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void addExp_withNegativeAmount_throwsValidationException() {
        assertThatThrownBy(() -> service.addExp(1L, new BigDecimal("-5"), AppUser.Role.USER, 1L))
                .isInstanceOf(ValidationException.class);
        verify(playerRepo, never()).findById(any());
    }

    @Test
    void addExp_withFractionalAmount_throwsValidationException() {
        assertThatThrownBy(() -> service.addExp(1L, new BigDecimal("-0.5"), AppUser.Role.USER, 1L))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> service.addExp(1L, new BigDecimal("1.9"), AppUser.Role.USER, 1L))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void update_changesName_whenOwner() {
        Player p = new NoobPlayer("Ivan");
        p.setOwner(user(1L, "alice"));
        when(playerRepo.findById(1L)).thenReturn(Optional.of(p));

        service.update(1L, "Petr", AppUser.Role.USER, 1L);

        assertThat(p.getName()).isEqualTo("Petr");
    }

    @Test
    void update_whenForeignPlayer_throwsForbidden_andDoesNotChangeData() {
        Player p = new NoobPlayer("Ivan");
        p.setOwner(user(1L, "alice"));
        when(playerRepo.findById(1L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> service.update(1L, "Hacked", AppUser.Role.USER, 2L))
                .isInstanceOf(ForbiddenException.class);
        assertThat(p.getName()).isEqualTo("Ivan");
    }

    @Test
    void addExp_whenForeignPlayer_throwsForbidden_andDoesNotChangeData() {
        Player p = new NoobPlayer("Ivan");
        p.setOwner(user(1L, "alice"));
        when(playerRepo.findById(1L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> service.addExp(1L, BigDecimal.TEN, AppUser.Role.USER, 2L))
                .isInstanceOf(ForbiddenException.class);
        assertThat(p.getExp()).isZero();
    }

    @Test
    void delete_whenForeignPlayer_throwsForbidden_andDoesNotDelete() {
        Player p = new NoobPlayer("Ivan");
        p.setOwner(user(1L, "alice"));
        when(playerRepo.findById(1L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> service.delete(1L, AppUser.Role.USER, 2L))
                .isInstanceOf(ForbiddenException.class);
        verify(playerRepo, never()).delete(any());
    }

    @Test
    void adminCanUpdateAndAddExpToAnyPlayer() {
        Player p = new NoobPlayer("Ivan");
        p.setOwner(user(1L, "alice"));
        when(playerRepo.findById(1L)).thenReturn(Optional.of(p));

        service.update(1L, "Petr", AppUser.Role.ADMIN, 99L);
        service.addExp(1L, BigDecimal.valueOf(100), AppUser.Role.ADMIN, 99L);

        assertThat(p.getName()).isEqualTo("Petr");
        assertThat(p.getExp()).isEqualTo(100L);
    }

    @Test
    void getAll_forUser_loadsOnlyOwnPlayersFromDb_andFiltersByType() {
        Player p1 = new NoobPlayer("Ivan");
        p1.setOwner(user(1L, "alice"));
        Player p2 = new ProPlayer("Petr");
        p2.setOwner(user(2L, "bob"));
        when(playerRepo.findAllByOwnerIdWithRegistrations(1L)).thenReturn(List.of(p1));
        when(playerRepo.findAllWithRegistrations()).thenReturn(List.of(p1, p2));

        List<PlayerDataTransObj> own = service.getAll(null, AppUser.Role.USER, 1L);
        assertThat(own).hasSize(1);
        assertThat(own.get(0).name()).isEqualTo("Ivan");
        assertThat(own.get(0).ownerUsername()).isEqualTo("alice");

        assertThat(service.getAll("PRO", AppUser.Role.USER, 1L)).isEmpty();
        verify(playerRepo, never()).findAllWithRegistrations();
        verify(playerRepo, times(2)).findAllByOwnerIdWithRegistrations(1L);

        assertThat(service.getAll("PRO", AppUser.Role.ADMIN, 99L)).hasSize(1);
        assertThat(service.getAll(null, AppUser.Role.ADMIN, 99L)).hasSize(2);
        verify(playerRepo, times(2)).findAllWithRegistrations();
    }

    @Test
    void getMyProfile_usesDetailedQueryByOwnerId() {
        Player p = new NoobPlayer("Ivan");
        AppUser owner = user(1L, "alice");
        p.setOwner(owner);
        when(playerRepo.findDetailedByOwnerId(1L)).thenReturn(Optional.of(p));

        PlayerDataTransObj dto = service.getMyProfile(1L);

        assertThat(dto.name()).isEqualTo("Ivan");
        assertThat(dto.ownerUsername()).isEqualTo("alice");
        verify(playerRepo).findDetailedByOwnerId(1L);
        verify(playerRepo, never()).findAllWithRegistrations();
    }
}
