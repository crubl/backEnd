package app.player;

import app.exception.NotFoundException;
import app.exception.ValidationException;
import app.repository.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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

    private PlayerService service;

    @BeforeEach
    void setUp() {
        service = new PlayerService(playerRepo);
    }

    @Test
    void create_withValidData_returnsPlayer() {
        Player p = new NoobPlayer("Ivan");
        when(playerRepo.save(any(Player.class))).thenReturn(p);

        Player result = service.create("Ivan", "NOOB");

        assertThat(result).isInstanceOf(NoobPlayer.class);
        assertThat(result.getName()).isEqualTo("Ivan");
    }

    @Test
    void create_withBlankName_throwsValidationException() {
        assertThatThrownBy(() -> service.create("", "NOOB"))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void create_withNullType_throwsValidationException() {
        assertThatThrownBy(() -> service.create("Ivan", null))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void create_withUnknownType_throwsValidationException() {
        assertThatThrownBy(() -> service.create("Ivan", "GOD"))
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
        Player p = new NoobPlayer("Ivan");
        when(playerRepo.findById(1L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> service.addExp(1L, new BigDecimal("-5")))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void addExp_withFractionalAmount_throwsValidationException() {
        Player p = new NoobPlayer("Ivan");
        when(playerRepo.findById(1L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> service.addExp(1L, new BigDecimal("-0.5")))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> service.addExp(1L, new BigDecimal("1.9")))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void update_changesName() {
        Player p = new NoobPlayer("Ivan");
        when(playerRepo.findById(1L)).thenReturn(Optional.of(p));

        service.update(1L, "Petr");

        assertThat(p.getName()).isEqualTo("Petr");
    }

    @Test
    void getAll_filtersByType() {
        Player p1 = new NoobPlayer("Ivan");
        Player p2 = new ProPlayer("Petr");
        when(playerRepo.findAllWithRegistrations()).thenReturn(List.of(p1, p2));

        // Теперь getAll возвращает List<PlayerDataTransObj>
        List<PlayerDataTransObj> noobs = service.getAll("NOOB");

        assertThat(noobs).hasSize(1);
        assertThat(noobs.get(0).type()).isEqualTo("Noob");
    }
}