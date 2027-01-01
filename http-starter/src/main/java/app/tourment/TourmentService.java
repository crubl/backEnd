package app.tourment;

import app.exception.NotFoundException;
import app.exception.ValidationException;
import app.repository.RegistrationRepository;
import app.repository.TourmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class TourmentService {
    private final TourmentRepository tourmentRepo;
    private final RegistrationRepository regRepo;

    public TourmentService(TourmentRepository tourmentRepo, RegistrationRepository regRepo) {
        this.tourmentRepo = tourmentRepo;
        this.regRepo = regRepo;
    }

    @Transactional(readOnly = true)
    public List<Tourment> getAll(String type) {
        return tourmentRepo.findAll().stream()
                .filter(t -> type == null || t.type().equalsIgnoreCase(type))
                .toList();
    }

    public Tourment getById(Long id) {
        if (id == null || id <= 0) throw new ValidationException("id должен быть положительным");
        return tourmentRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Турнир с id " + id + " не найден"));
    }

    @Transactional
    public Tourment create(String type, String name, int gameId, int minExp, int minPlayers, int duration) {
        if (name == null || name.isBlank()) throw new ValidationException("Название турнира не может быть пустым");
        if (name.length() > Tourment.MAX_NAME_LENGTH) {
            throw new ValidationException("Название турнира не должно превышать " + Tourment.MAX_NAME_LENGTH + " символов");
        }
        if (type == null || type.isBlank()) throw new ValidationException("Тип турнира не может быть пустым");
        if (gameId <= 0) throw new ValidationException("gameId должен быть положительным");
        if (minExp < 0) throw new ValidationException("minExp не может быть отрицательным");
        if (minPlayers < 1) throw new ValidationException("minPlayers должен быть не меньше 1");
        if (duration <= 0) throw new ValidationException("duration должен быть положительным");

        Tourment tourment = switch (type.toUpperCase(Locale.ROOT)) {
            case "NOOB" -> new NoobTourment(gameId, name, minExp, minPlayers, duration);
            case "PRO" -> new ProTourment(gameId, name, minExp, minPlayers, duration);
            default -> throw new ValidationException("Неизвестный тип турнира: " + type);
        };
        return tourmentRepo.save(tourment);
    }

    @Transactional
    public Tourment update(Long id, String newName) {
        Tourment tourment = getById(id);
        if (newName != null) tourment.setName(newName);
        return tourment;
    }

    @Transactional
    public Tourment changeStatus(Long id) {
        if (id == null || id <= 0) throw new ValidationException("id должен быть положительным");
        Tourment tourment = tourmentRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Турнир с id " + id + " не найден"));
        long registeredCount = regRepo.countByTournamentId(id);
        tourment.changeStatus((int) registeredCount);
        return tourment;
    }

    @Transactional
    public void delete(Long id) {
        Tourment tourment = getById(id);
        tourmentRepo.delete(tourment);
    }
}