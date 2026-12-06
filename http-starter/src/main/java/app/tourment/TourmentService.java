package app.tourment;

import app.LockRegistry;
import app.exception.NotFoundException;
import app.exception.ValidationException;
import app.repository.RegistrationRepository;
import app.repository.TourmentRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TourmentService {
    private final TourmentRepository tourmentRepo;
    private final RegistrationRepository registrationRepo;
    private final LockRegistry locks;

    public TourmentService(TourmentRepository tourmentRepo,
                           RegistrationRepository registrationRepo,
                           LockRegistry locks) {
        this.tourmentRepo = tourmentRepo;
        this.registrationRepo = registrationRepo;
        this.locks = locks;
    }

    public List<Tourment> getAll(String type) {
        return tourmentRepo.findAll().stream()
                .filter(t -> type == null || t.type().equalsIgnoreCase(type))
                .toList();
    }

    public Tourment getById(int id) {
        if (id <= 0) {
            throw new ValidationException("id должен быть положительным");
        }
        return tourmentRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Турнир с id " + id + " не найден"));
    }

    public Tourment create(String type, String name, int gameId,
                           int minExp, int minPlayers, int duration) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Название турнира не может быть пустым");
        }
        if (type == null || type.isBlank()) {
            throw new ValidationException("Тип турнира не может быть пустым");
        }

        int id = tourmentRepo.nextId();
        Tourment tourment = switch (type.toUpperCase()) {
            case "NOOB" -> new NoobTourment(id, gameId, name, minExp, minPlayers, duration);
            case "PRO" -> new ProTourment(id, gameId, name, minExp, minPlayers, duration);
            default -> throw new ValidationException("Неизвестный тип турнира: " + type);
        };
        return tourmentRepo.save(tourment);
    }

    public Tourment update(int id, String newName) {
        Tourment tourment = getById(id);
        if (newName == null) {
            return tourment;
        }
        tourment.setName(newName);  // "" → ValidationException → 400
        return tourment;
    }

    public Tourment changeStatus(int id) {
        synchronized (locks.domainLock) {
            Tourment tourment = getById(id);
            long registeredCount = registrationRepo.countByTournament(id);
            tourment.changeStatus((int) registeredCount);
            return tourment;
        }
    }

    public void delete(int id) {
        synchronized (locks.domainLock) {
            getById(id);
            tourmentRepo.deleteById(id);
            registrationRepo.deleteByTournamentId(id);
        }
    }
}