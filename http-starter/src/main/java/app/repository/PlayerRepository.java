package app.repository;

import app.Storage;
import app.player.Player;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class PlayerRepository {
    private final Storage store;

    public PlayerRepository(Storage store) {
        this.store = store;
    }

    public Player save(Player player) {
        store.players.put(player.getId(), player);
        return player;
    }

    public Optional<Player> findById(int id) {
        return Optional.ofNullable(store.players.get(id));
    }

    public List<Player> findAll() {
        return List.copyOf(store.players.values());
    }

    public void deleteById(int id) {
        store.players.remove(id);
    }

    public int nextId() {
        return store.playerSeq.getAndIncrement();
    }
}