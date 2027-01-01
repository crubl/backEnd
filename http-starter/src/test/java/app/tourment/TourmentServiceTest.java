package app.tourment;

import app.exception.ConflictException;
import app.exception.NotFoundException;
import app.exception.ValidationException;
import app.repository.RegistrationRepository;
import app.repository.TourmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TourmentServiceTest {

    @Mock
    private TourmentRepository tourmentRepo;
    @Mock
    private RegistrationRepository regRepo;

    private TourmentService service;

    @BeforeEach
    void setUp() {
        service = new TourmentService(tourmentRepo, regRepo);
    }

    @Test
    void create_withValidData_returnsOpenTourment() {
        Tourment t = new NoobTourment(1, "Cup", 0, 2, 7);
        when(tourmentRepo.save(any(Tourment.class))).thenReturn(t);

        Tourment result = service.create("NOOB", "Cup", 1, 0, 2, 7);

        assertThat(result).isInstanceOf(NoobTourment.class);
        assertThat(result.getStatus()).isEqualTo(Tourment.Status.Open);
    }

    @Test
    void create_withBlankName_throwsValidationException() {
        assertThatThrownBy(() -> service.create("NOOB", "", 1, 0, 2, 7))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void create_withInvalidFields_throwsValidationException() {
        assertThatThrownBy(() -> service.create("NOOB", "Cup", 0, 0, 1, 7))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("gameId");
        assertThatThrownBy(() -> service.create("NOOB", "Cup", 1, -1, 1, 7))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("minExp");
        assertThatThrownBy(() -> service.create("NOOB", "Cup", 1, 0, 0, 7))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("minPlayers");
        assertThatThrownBy(() -> service.create("NOOB", "Cup", 1, 0, 1, 0))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("duration");
        assertThatThrownBy(() -> service.create("NOOB", "x".repeat(256), 1, 0, 1, 7))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("255");
        verifyNoInteractions(tourmentRepo);
    }

    @Test
    void getById_whenNotExists_throwsNotFoundException() {
        when(tourmentRepo.findById(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getById(999L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void changeStatus_openToGoing_whenEnoughRegistered() {
        Tourment t = new NoobTourment(1, "Cup", 0, 1, 7);
        when(tourmentRepo.findByIdForUpdate(1L)).thenReturn(Optional.of(t));
        when(regRepo.countByTournamentId(1L)).thenReturn(1L);

        service.changeStatus(1L);

        assertThat(t.getStatus()).isEqualTo(Tourment.Status.Going);
    }

    @Test
    void changeStatus_openToGoing_whenNotEnoughRegistered_throwsConflict() {
        Tourment t = new NoobTourment(1, "Cup", 0, 3, 7);
        when(tourmentRepo.findByIdForUpdate(1L)).thenReturn(Optional.of(t));
        when(regRepo.countByTournamentId(1L)).thenReturn(0L);

        assertThatThrownBy(() -> service.changeStatus(1L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Недостаточно участников");
    }

    @Test
    void changeStatus_finished_throwsConflict() {
        Tourment t = new NoobTourment(1, "Cup", 0, 1, 7);
        t.changeStatus(1); // Open -> Going
        t.changeStatus(1); // Going -> Finished

        when(tourmentRepo.findByIdForUpdate(1L)).thenReturn(Optional.of(t));
        when(regRepo.countByTournamentId(1L)).thenReturn(1L);

        assertThatThrownBy(() -> service.changeStatus(1L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("уже закончился");
    }
}