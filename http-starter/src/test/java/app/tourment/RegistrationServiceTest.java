package app.tourment;

import app.exception.ConflictException;
import app.player.NoobPlayer;
import app.player.Player;
import app.player.PlayerService;
import app.repository.RegistrationRepository;
import app.repository.TourmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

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
    private PlayerService playerService;

    private RegistrationService service;

    @BeforeEach
    void setUp() {
        service = new RegistrationService(regRepo, tourmentRepo, playerService);
    }

    @Test
    void register_whenAlreadyRegistered_throwsConflict() {
        Player p = new NoobPlayer("Ivan");
        Tourment t = new NoobTourment(1, "Cup", 0, 1, 7);

        when(playerService.getById(1L)).thenReturn(p);
        when(tourmentRepo.findById(1L)).thenReturn(Optional.of(t));
        when(regRepo.existsByPlayerIdAndTournamentId(1L, 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.register(1L, 1L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("уже зарегистрирован");
    }

    @Test
    void register_whenNotEnoughExp_throwsConflict() {
        Player p = new NoobPlayer("Ivan");
        Tourment t = new NoobTourment(1, "Pro Cup", 100, 1, 7); // Требует 100 опыта

        when(playerService.getById(1L)).thenReturn(p);
        when(tourmentRepo.findById(1L)).thenReturn(Optional.of(t));
        when(regRepo.existsByPlayerIdAndTournamentId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> service.register(1L, 1L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Недостаточно опыта");
    }

    @Test
    void register_whenTourmentNotOpen_throwsConflict() {
        Player p = new NoobPlayer("Ivan");
        Tourment t = new NoobTourment(1, "Cup", 0, 1, 7);
        t.changeStatus(1); // Переводим в Going

        when(playerService.getById(1L)).thenReturn(p);
        when(tourmentRepo.findById(1L)).thenReturn(Optional.of(t));
        when(regRepo.existsByPlayerIdAndTournamentId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> service.register(1L, 1L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("статус турнира");
    }
}