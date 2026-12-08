package app.tourment;

import app.exception.ConflictException;
import app.player.Player;
import app.player.PlayerService;
import app.repository.RegistrationRepository;
import app.repository.TourmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RegistrationService {
    private final RegistrationRepository regRepo;
    private final TourmentRepository tourmentRepo;
    private final PlayerService playerService;

    public RegistrationService(RegistrationRepository regRepo, TourmentRepository tourmentRepo, PlayerService playerService) {
        this.regRepo = regRepo;
        this.tourmentRepo = tourmentRepo;
        this.playerService = playerService;
    }

    @Transactional
    public Registration register(Long tournamentId, Long playerId) {
        Player player = playerService.getById(playerId);
        Tourment tourment = tourmentRepo.findById(tournamentId)
                .orElseThrow(() -> new ConflictException("Турнир не найден"));

        if (regRepo.existsByPlayerIdAndTournamentId(playerId, tournamentId)) {
            throw new ConflictException("Игрок уже зарегистрирован на этот турнир");
        }

        if (player.getExp() < tourment.getMinExp()) {
            throw new ConflictException("Недостаточно опыта. Требуется: " + tourment.getMinExp() + ", у вас: " + player.getExp());
        }

        if (tourment.getStatus() != Tourment.Status.Open) {
            throw new ConflictException("Регистрация невозможна: статус турнира — " + tourment.getStatus());
        }

        Registration reg = new Registration(player, tourment);
        regRepo.save(reg);
        return reg;
    }

    public List<Registration> getAll() {
        return regRepo.findAll();
    }
}