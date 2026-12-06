package app.repository;

import app.Storage;
import app.tourment.Registration;
import app.tourment.Tourment;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class RegistrationRepository {
    private final Storage store;

    public RegistrationRepository(Storage store) {
        this.store = store;
    }

    public Registration save(Registration reg) {
        store.registrations.put(reg.getId(), reg);
        return reg;
    }

    public Optional<Registration> findById(int id) {
        return Optional.ofNullable(store.registrations.get(id));
    }

    public List<Registration> findAll() {
        return List.copyOf(store.registrations.values());
    }

    public boolean existsByTournamentAndPlayer(int tournamentId, int playerId) {
        return store.registrations.values().stream()
                .anyMatch(r -> r.getTournamentId() == tournamentId && r.getPlayerId() == playerId);
    }

    public long countActiveByPlayer(int playerId) {
        return store.registrations.values().stream()
                .filter(r -> r.getPlayerId() == playerId)
                .map(r -> store.tourments.get(r.getTournamentId()))
                .filter(t -> t != null && t.getStatus() != Tourment.Status.Finished)
                .count();
    }

    public long countByTournament(int tournamentId) {
        return store.registrations.values().stream()
                .filter(r -> r.getTournamentId() == tournamentId)
                .count();
    }

    public void deleteByPlayerId(int playerId) {
        store.registrations.values().removeIf(r -> r.getPlayerId() == playerId);
    }

    public void deleteByTournamentId(int tournamentId) {
        store.registrations.values().removeIf(r -> r.getTournamentId() == tournamentId);
    }

    public int nextId() {
        return store.registrationSeq.getAndIncrement();
    }
}