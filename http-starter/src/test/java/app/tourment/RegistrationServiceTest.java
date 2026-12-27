package app.tourment;

import app.exception.ConflictException;
import app.exception.ForbiddenException;
import app.player.NoobPlayer;
import app.player.Player;
import app.repository.PlayerRepository;
import app.repository.RegistrationRepository;
import app.repository.TourmentRepository;
import app.user.AppUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {

    @Mock
    private RegistrationRepository regRepo;
    @Mock
    private TourmentRepository tourmentRepo;
    @Mock
    private PlayerRepository playerRepo;

    private RegistrationService service;

    private AppUser user(long id, String username) {
        AppUser u = new AppUser(username, "hash", AppUser.Role.USER);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    @BeforeEach
    void setUp() {
        service = new RegistrationService(regRepo, tourmentRepo, playerRepo);
    }

    @Test
    void register_whenAlreadyRegistered_throwsConflict() {
        Player p = new NoobPlayer("Ivan");
        p.setOwner(user(1L, "alice"));
        Tourment t = new NoobTourment(1, "Cup", 0, 1, 7);

        when(playerRepo.findById(1L)).thenReturn(Optional.of(p));
        when(tourmentRepo.findById(1L)).thenReturn(Optional.of(t));
        when(regRepo.existsByPlayerIdAndTournamentId(1L, 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.register(1L, 1L, AppUser.Role.USER, 1L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("уже зарегистрирован");
        verify(regRepo, never()).save(any());
    }

    @Test
    void register_whenNotEnoughExp_throwsConflict() {
        Player p = new NoobPlayer("Ivan");
        p.setOwner(user(1L, "alice"));
        Tourment t = new NoobTourment(1, "Pro Cup", 100, 1, 7);

        when(playerRepo.findById(1L)).thenReturn(Optional.of(p));
        when(tourmentRepo.findById(1L)).thenReturn(Optional.of(t));
        when(regRepo.existsByPlayerIdAndTournamentId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> service.register(1L, 1L, AppUser.Role.USER, 1L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Недостаточно опыта");
    }

    @Test
    void register_whenTourmentNotOpen_throwsConflict() {
        Player p = new NoobPlayer("Ivan");
        p.setOwner(user(1L, "alice"));
        Tourment t = new NoobTourment(1, "Cup", 0, 1, 7);
        t.changeStatus(1);

        when(playerRepo.findById(1L)).thenReturn(Optional.of(p));
        when(tourmentRepo.findById(1L)).thenReturn(Optional.of(t));
        when(regRepo.existsByPlayerIdAndTournamentId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> service.register(1L, 1L, AppUser.Role.USER, 1L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("статус турнира");
    }

    @Test
    void register_whenForeignPlayer_throwsForbidden_andDoesNotSave() {
        Player p = new NoobPlayer("Ivan");
        p.setOwner(user(1L, "alice"));
        Tourment t = new NoobTourment(1, "Cup", 0, 1, 7);

        when(playerRepo.findById(1L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> service.register(1L, 1L, AppUser.Role.USER, 2L))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("только своего игрока");
        verify(regRepo, never()).save(any());
        verifyNoInteractions(tourmentRepo);
    }

    @Test
    void register_whenAdminRegistersForeignPlayer_succeeds() {
        Player p = new NoobPlayer("Ivan");
        p.setOwner(user(1L, "alice"));
        Tourment t = new NoobTourment(1, "Cup", 0, 1, 7);

        when(playerRepo.findById(1L)).thenReturn(Optional.of(p));
        when(tourmentRepo.findById(1L)).thenReturn(Optional.of(t));
        when(regRepo.existsByPlayerIdAndTournamentId(1L, 1L)).thenReturn(false);

        Registration result = service.register(1L, 1L, AppUser.Role.ADMIN, 99L);

        assertThat(result.getPlayer()).isEqualTo(p);
        assertThat(result.getTournament()).isEqualTo(t);
        verify(regRepo).save(any());
    }

    @Test
    void getAll_forUser_returnsOnlyOwnRegistrations_forAdmin_all() {
        Player alice = new NoobPlayer("Alice");
        alice.setOwner(user(1L, "alice"));
        Player bob = new NoobPlayer("Bob");
        bob.setOwner(user(2L, "bob"));
        Tourment t = new NoobTourment(1, "Cup", 0, 1, 7);
        var r1 = new Registration(alice, t);
        var r2 = new Registration(bob, t);
        when(regRepo.findAllWithPlayerAndTournament()).thenReturn(List.of(r1, r2));

        assertThat(service.getAll(AppUser.Role.USER, 1L)).containsExactly(r1);
        assertThat(service.getAll(AppUser.Role.ADMIN, 99L)).containsExactly(r1, r2);
    }
}
