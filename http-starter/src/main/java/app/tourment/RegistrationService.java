package app.tourment;

import app.exception.ConflictException;
import app.exception.ForbiddenException;
import app.exception.NotFoundException;
import app.exception.ValidationException;
import app.player.Player;
import app.repository.PlayerRepository;
import app.repository.RegistrationRepository;
import app.repository.TourmentRepository;
import app.user.AppUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RegistrationService {
    private static final List<Tourment.Status> ACTIVE_STATUSES = List.of(Tourment.Status.Open, Tourment.Status.Going);

    private final RegistrationRepository regRepo;
    private final TourmentRepository tourmentRepo;
    private final PlayerRepository playerRepo;

    public RegistrationService(RegistrationRepository regRepo, TourmentRepository tourmentRepo, PlayerRepository playerRepo) {
        this.regRepo = regRepo;
        this.tourmentRepo = tourmentRepo;
        this.playerRepo = playerRepo;
    }

    @Transactional
    public Registration register(Long tournamentId, Long playerId, AppUser.Role role, Long currentUserId) {
        if (playerId == null || playerId <= 0) throw new ValidationException("playerId должен быть положительным");
        if (tournamentId == null || tournamentId <= 0) throw new ValidationException("tournamentId должен быть положительным");

        // Блокировки строк игрока и турнира сериализуют параллельные регистрации
        // и смену статуса турнира администратором (в едином порядке: игрок -> турнир).
        Player player = playerRepo.findByIdForUpdate(playerId)
                .orElseThrow(() -> new NotFoundException("Игрок с id " + playerId + " не найден"));
        if (role != AppUser.Role.ADMIN &&
                (player.getOwner() == null || !player.getOwner().getId().equals(currentUserId))) {
            throw new ForbiddenException("Можно регистрировать только своего игрока");
        }

        Tourment tourment = tourmentRepo.findByIdForUpdate(tournamentId)
                .orElseThrow(() -> new NotFoundException("Турнир с id " + tournamentId + " не найден"));

        if (regRepo.existsByPlayerIdAndTournamentId(playerId, tournamentId)) {
            throw new ConflictException("Игрок уже зарегистрирован на этот турнир");
        }

        if (player.getExp() < tourment.getMinExp()) {
            throw new ConflictException("Недостаточно опыта. Требуется: " + tourment.getMinExp() + ", у вас: " + player.getExp());
        }

        if (tourment.getStatus() != Tourment.Status.Open) {
            throw new ConflictException("Регистрация невозможна: статус турнира — " + tourment.getStatus());
        }

        long activeCount = regRepo.countByPlayerIdAndTournamentStatusIn(playerId, ACTIVE_STATUSES);
        if (activeCount >= player.maxActiveTourments()) {
            throw new ConflictException("Достигнут лимит активных турниров для игрока: " + player.maxActiveTourments());
        }

        Registration reg = new Registration(player, tourment);
        regRepo.save(reg);
        return reg;
    }

    @Transactional(readOnly = true)
    public List<Registration> getAll(AppUser.Role role, Long currentUserId) {
        if (role == AppUser.Role.ADMIN) {
            return regRepo.findAllWithPlayerAndTournament();
        }
        return regRepo.findAllByOwnerIdWithPlayerAndTournament(currentUserId);
    }
}
