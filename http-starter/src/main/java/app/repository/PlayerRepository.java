package app.repository;

import app.player.Player;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PlayerRepository extends JpaRepository<Player, Long> {
    @Query("SELECT DISTINCT p FROM Player p LEFT JOIN FETCH p.registrations r LEFT JOIN FETCH r.tournament")
    List<Player> findAllWithRegistrations();
}