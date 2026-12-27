package app.tourment;

import app.exception.ConflictException;
import app.exception.ForbiddenException;
import app.player.Player;
import app.exception.NotFoundException;
import app.exception.ValidationException;
import app.repository.PlayerRepository;
import app.repository.RegistrationRepository;
import app.repository.TourmentRepository;
import app.user.AppUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RegistrationService {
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
        Player player = playerRepo.findById(playerId)
                .orElseThrow(() -> new NotFoundException("Игрок с id " + playerId + " не найден"));
        if (role != AppUser.Role.ADMIN &&
                (player.getOwner() == null || !player.getOwner().getId().equals(currentUserId))) {
            throw new ForbiddenException("Можно регистрировать только своего игрока");
        }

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

    @Transactional(readOnly = true)
    public List<Registration> getAll(AppUser.Role role, Long currentUserId) {
        List<Registration> all = regRepo.findAllWithPlayerAndTournament();
        if (role == AppUser.Role.ADMIN) return all;
        return all.stream()
                .filter(r -> r.getPlayer().getOwner() != null
                        && r.getPlayer().getOwner().getId().equals(currentUserId))
                .toList();
    }
}
