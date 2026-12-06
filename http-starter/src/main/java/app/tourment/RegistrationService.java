package app.tourment;

import app.Storage;
import app.exception.ConflictException;
import app.player.Player;
import app.player.PlayerService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RegistrationService {
    private final Storage store;
    private final PlayerService playerService;
    private final TourmentService tourmentService;

    private final Object registrationLock = new Object();

    public RegistrationService(Storage store, PlayerService playerService, TourmentService tourmentService) {
        this.store = store;
        this.playerService = playerService;
        this.tourmentService = tourmentService;
    }

    public Registration register(int tournamentId, int playerId) {
        Player player = playerService.getById(playerId);
        Tourment tourment = tourmentService.getById(tournamentId);

        synchronized (registrationLock) {
            boolean alreadyRegistered = store.registrations.values().stream()
                    .anyMatch(r -> r.getTournamentId() == tournamentId && r.getPlayerId() == playerId);
            if (alreadyRegistered) {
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

            long activeCount = store.registrations.values().stream()
                    .filter(r -> r.getPlayerId() == playerId)
                    .map(r -> store.tourments.get(r.getTournamentId()))
                    .filter(t -> t != null && t.getStatus() != Tourment.Status.Finished)
                    .count();
            if (activeCount >= player.maxActiveTourments()) {
                throw new ConflictException("Достигнут лимит активных турниров для игрока типа "
                        + player.type() + ": " + player.maxActiveTourments());
            }

            int id = store.registrationSeq.getAndIncrement();
            Registration reg = new Registration(id, tournamentId, playerId);
            store.registrations.put(id, reg);
            return reg;
        }
    }

    public List<Registration> getAll() {
        return List.copyOf(store.registrations.values());
    }
}