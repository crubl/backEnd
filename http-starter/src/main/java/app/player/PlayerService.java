package app.player;

import app.exception.NotFoundException;
import app.exception.ValidationException;
import app.repository.PlayerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class PlayerService {
    private final PlayerRepository playerRepo;

    public PlayerService(PlayerRepository playerRepo) {
        this.playerRepo = playerRepo;
    }

    @Transactional(readOnly = true)
    public List<PlayerDataTransObj> getAll(String type) {
        return playerRepo.findAllWithRegistrations().stream()
                .filter(p -> type == null || p.type().equalsIgnoreCase(type))
                .map(this::toDto)
                .toList();
    }

    private PlayerDataTransObj toDto(Player p) {
        var regs = p.getRegistrations().stream()
                .map(r -> new PlayerDataTransObj.RegistrationDto(
                        r.getId(),
                        r.getTournament().getId(),
                        r.getTournament().getName()
                )).toList();
        return new PlayerDataTransObj(p.getId(), p.getName(), p.getExp(), p.type(), regs);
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
        return playerRepo.findById(id).orElseThrow(() -> new NotFoundException("Игрок с id " + id + " не найден"));
    }

    @Transactional
    public Player update(Long id, String newName) {
        Player player = getById(id);
        if (newName != null) player.setName(newName);
        return player;
    }

    @Transactional
    public Player addExp(Long id, BigDecimal amount) {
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

    @Transactional
    public void delete(Long id) {
        Player player = getById(id);
        playerRepo.delete(player);
    }
}