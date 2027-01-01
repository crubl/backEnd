package app.player;

import app.exception.ConflictException;
import app.exception.NotFoundException;
import app.exception.ValidationException;
import app.repository.PlayerRepository;
import app.repository.UserRepository;
import app.user.AppUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@Service
public class PlayerService {
    private final PlayerRepository playerRepo;
    private final UserRepository userRepository;

    public PlayerService(PlayerRepository playerRepo, UserRepository userRepository) {
        this.playerRepo = playerRepo;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<PlayerDataTransObj> getAll(String type, AppUser.Role role, Long currentUserId) {
        List<Player> players = role == AppUser.Role.ADMIN
                ? playerRepo.findAllWithRegistrations()
                : playerRepo.findAllByOwnerIdWithRegistrations(currentUserId);
        return players.stream()
                .filter(p -> type == null || p.type().equalsIgnoreCase(type))
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public PlayerDataTransObj getByIdDto(Long id, AppUser.Role role, Long currentUserId) {
        Player p = getById(id);
        assertCanAccess(p, role, currentUserId);
        return toDto(p);
    }

    private PlayerDataTransObj toDto(Player p) {
        var regs = p.getRegistrations().stream()
                .map(r -> new PlayerDataTransObj.RegistrationDto(
                        r.getId(),
                        r.getTournament().getId(),
                        r.getTournament().getName()
                )).toList();
        String ownerUsername = p.getOwner() == null ? null : p.getOwner().getUsername();
        return new PlayerDataTransObj(p.getId(), p.getName(), p.getExp(), p.type(), ownerUsername, regs);
    }

    @Transactional
    public Player create(String name, String type, Long ownerUserId) {
        if (name == null || name.isBlank()) throw new ValidationException("name не должно быть пустым");
        if (type == null || type.isBlank()) throw new ValidationException("type не должно быть пустым");
        if (ownerUserId == null) throw new ValidationException("ownerUserId обязателен");

        Player player = switch (type.toUpperCase(Locale.ROOT)) {
            case "NOOB" -> new NoobPlayer(name);
            case "PRO" -> new ProPlayer(name);
            default -> throw new ValidationException("Неизвестный тип игрока: " + type);
        };

        playerRepo.findByOwnerId(ownerUserId).ifPresent(p -> {
            throw new ConflictException("У пользователя уже есть профиль игрока");
        });

        AppUser owner = userRepository.findById(ownerUserId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));

        player.setOwner(owner);
        return playerRepo.save(player);
    }

    public Player getById(Long id) {
        if (id == null || id <= 0) throw new ValidationException("id должен быть положительным");
        return playerRepo.findById(id).orElseThrow(() -> new NotFoundException("Игрок с id " + id + " не найден"));
    }

    @Transactional(readOnly = true)
    public PlayerDataTransObj getMyProfile(Long ownerUserId) {
        Player player = playerRepo.findDetailedByOwnerId(ownerUserId)
                .orElseThrow(() -> new NotFoundException("Профиль игрока для текущего пользователя не найден"));
        return toDto(player);
    }

    public void assertCanAccess(Player player, AppUser.Role role, Long currentUserId) {
        if (role == AppUser.Role.ADMIN) return;
        if (player.getOwner() == null || !player.getOwner().getId().equals(currentUserId)) {
            throw new app.exception.ForbiddenException("Недостаточно прав для доступа к этому игроку");
        }
    }

    @Transactional
    public Player update(Long id, String newName, AppUser.Role role, Long currentUserId) {
        Player player = getById(id);
        assertCanAccess(player, role, currentUserId);
        if (newName != null) player.setName(newName);
        return player;
    }

    @Transactional
    public Player addExp(Long id, BigDecimal amount, AppUser.Role role, Long currentUserId) {
        if (amount == null) throw new ValidationException("amount обязателен");
        if (amount.compareTo(BigDecimal.ZERO) < 0) throw new ValidationException("Опыт не может быть отрицательным");
        if (amount.stripTrailingZeros().scale() > 0) throw new ValidationException("Опыт должен быть целым числом");

        long time;
        try {
            time = amount.longValueExact();
        } catch (ArithmeticException e) {
            throw new ValidationException("Опыт слишком велик");
        }

        Player player = getById(id);
        assertCanAccess(player, role, currentUserId);
        player.addExp(time);
        return player;
    }

    @Transactional
    public void delete(Long id, AppUser.Role role, Long currentUserId) {
        Player player = getById(id);
        assertCanAccess(player, role, currentUserId);
        playerRepo.delete(player);
    }
}
