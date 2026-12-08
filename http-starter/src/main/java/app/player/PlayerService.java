package app.player;

import app.exception.NotFoundException;
import app.exception.ValidationException;
import app.repository.PlayerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PlayerService {
    private final PlayerRepository playerRepo;

    public PlayerService(PlayerRepository playerRepo) {
        this.playerRepo = playerRepo;
    }

    public List<Player> getAll(String type) {
        return playerRepo.findAllWithRegistrations().stream()
                .filter(p -> type == null || p.type().equalsIgnoreCase(type))
                .toList();
    }

    @Transactional
    public Player create(String name, String type) {
        if (name == null || name.isBlank()) throw new ValidationException("name не должно быть пустым");
        if (type == null || type.isBlank()) throw new ValidationException("type не должно быть пустым");

        Player player = switch (type.toUpperCase()) {
            case "NOOB" -> new NoobPlayer(name);
            case "PRO" -> new ProPlayer(name);
            default -> throw new ValidationException("Неизвестный тип игрока: " + type);
        };
        return playerRepo.save(player);
    }

    public Player getById(Long id) {
        if (id <= 0) throw new ValidationException("id должен быть положительным");
        return playerRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Игрок с id " + id + " не найден"));
    }

    @Transactional
    public Player update(Long id, String newName) {
        Player player = getById(id);
        if (newName != null) player.setName(newName);
        return player;
    }

    @Transactional
    public Player addExp(Long id, long amount) {
        Player player = getById(id);
        player.addExp(amount);
        return player;
    }

    @Transactional
    public void delete(Long id) {
        Player player = getById(id);
        playerRepo.delete(player);
    }
}