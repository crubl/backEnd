package app.repository;

import app.Storage;
import app.tourment.Tourment;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class TourmentRepository {
    private final Storage store;

    public TourmentRepository(Storage store) {
        this.store = store;
    }

    public Tourment save(Tourment tourment) {
        store.tourments.put(tourment.getId(), tourment);
        return tourment;
    }

    public Optional<Tourment> findById(int id) {
        return Optional.ofNullable(store.tourments.get(id));
    }

    public List<Tourment> findAll() {
        return List.copyOf(store.tourments.values());
    }

    public void deleteById(int id) {
        store.tourments.remove(id);
    }

    public int nextId() {
        return store.tourmentSeq.getAndIncrement();
    }
}