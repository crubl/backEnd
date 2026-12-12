package app.player;

import app.LockRegistry;
import app.exception.NotFoundException;
import app.exception.ValidationException;
import app.repository.PlayerRepository;
import app.repository.RegistrationRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class PlayerService {
    private final PlayerRepository playerRepo;
    private final RegistrationRepository registrationRepo;
    private final LockRegistry locks;

    public PlayerService(PlayerRepository playerRepo, RegistrationRepository registrationRepo, LockRegistry locks) {
        this.playerRepo = playerRepo;
        this.registrationRepo = registrationRepo;
        this.locks = locks;
    }

    public List<Player> getAll(String type) {
        return playerRepo.findAll().stream()
                .filter(p -> type == null || p.type().equalsIgnoreCase(type))
                .toList();
    }

    public Player create(String name, String type) {
        if (name == null || name.isBlank()) throw new ValidationException("name не должно быть пустым");
        if (type == null || type.isBlank()) throw new ValidationException("type не должно быть пустым");

        int id = playerRepo.nextId();
        Player player = switch (type.toUpperCase()) {
            case "NOOB" -> new NoobPlayer(id, name);
            case "PRO" -> new ProPlayer(id, name);
            default -> throw new ValidationException("Неизвестный тип игрока: " + type);
        };
        return playerRepo.save(player);
    }

    public Player getById(int id) {
        if (id <= 0) throw new ValidationException("id должен быть положительным");
        return playerRepo.findById(id).orElseThrow(() -> new NotFoundException("Игрок с id " + id + " не найден"));
    }

    public Player update(int id, String newName) {
        Player player = getById(id);
        if (newName != null) player.setName(newName);
        return player;
    }

    public Player addExp(int id, BigDecimal amount) {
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
        player.addExp(time);
        return player;
    }

    public void delete(int id) {
        synchronized (locks.domainLock) {
            getById(id);
            playerRepo.deleteById(id);
            registrationRepo.deleteByPlayerId(id);
        }
    }
}