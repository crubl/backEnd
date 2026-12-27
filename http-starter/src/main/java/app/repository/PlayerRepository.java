package app.repository;

import app.player.Player;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface PlayerRepository extends JpaRepository<Player, Long> {
    @Query("SELECT DISTINCT p FROM Player p LEFT JOIN FETCH p.registrations r LEFT JOIN FETCH r.tournament LEFT JOIN FETCH p.owner")
    List<Player> findAllWithRegistrations();

    Optional<Player> findByOwnerId(Long ownerId);

    @Query("SELECT DISTINCT p FROM Player p LEFT JOIN FETCH p.registrations r LEFT JOIN FETCH r.tournament LEFT JOIN FETCH p.owner WHERE p.owner.id = :ownerId")
    Optional<Player> findDetailedByOwnerId(Long ownerId);
}
