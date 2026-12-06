package app.tourment;

import app.LockRegistry;
import app.exception.ConflictException;
import app.player.Player;
import app.player.PlayerService;
import app.repository.RegistrationRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RegistrationService {
    private final RegistrationRepository registrationRepo;
    private final PlayerService playerService;
    private final TourmentService tourmentService;
    private final LockRegistry locks;

    public RegistrationService(RegistrationRepository registrationRepo,
                               PlayerService playerService,
                               TourmentService tourmentService,
                               LockRegistry locks) {
        this.registrationRepo = registrationRepo;
        this.playerService = playerService;
        this.tourmentService = tourmentService;
        this.locks = locks;
    }

    public Registration register(int tournamentId, int playerId) {
        synchronized (locks.domainLock) {
            Player player = playerService.getById(playerId);
            Tourment tourment = tourmentService.getById(tournamentId);

            if (registrationRepo.existsByTournamentAndPlayer(tournamentId, playerId)) {
                throw new ConflictException("Игрок уже зарегистрирован на этот турнир");
            }

            if (player.getExp() < tourment.getMinExp()) {
                throw new ConflictException("Недостаточно опыта. Требуется: " + tourment.getMinExp()
                        + ", у вас: " + player.getExp());
            }

            if (tourment.getStatus() != Tourment.Status.Open) {
                throw new ConflictException("Регистрация на турнир невозможна: статус турнира — "
                        + tourment.getStatus() + ", регистрация открыта только для статуса Open");
            }

            long activeCount = registrationRepo.countActiveByPlayer(playerId);
            if (activeCount >= player.maxActiveTourments()) {
                throw new ConflictException("Достигнут лимит активных турниров для игрока типа "
                        + player.type() + ": " + player.maxActiveTourments());
            }

            int id = registrationRepo.nextId();
            Registration reg = new Registration(id, tournamentId, playerId);
            return registrationRepo.save(reg);
        }
    }

    public List<Registration> getAll() {
        return registrationRepo.findAll();
    }
}