package app.repository;

import app.player.Player;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PlayerRepository extends JpaRepository<Player, Long> {
    @Query("SELECT DISTINCT p FROM Player p LEFT JOIN FETCH p.registrations r LEFT JOIN FETCH r.tournament LEFT JOIN FETCH p.owner")
    List<Player> findAllWithRegistrations();

    @Query("SELECT DISTINCT p FROM Player p LEFT JOIN FETCH p.registrations r LEFT JOIN FETCH r.tournament LEFT JOIN FETCH p.owner WHERE p.owner.id = :ownerId")
    List<Player> findAllByOwnerIdWithRegistrations(@Param("ownerId") Long ownerId);

    Optional<Player> findByOwnerId(Long ownerId);

    @Query("SELECT DISTINCT p FROM Player p LEFT JOIN FETCH p.registrations r LEFT JOIN FETCH r.tournament LEFT JOIN FETCH p.owner WHERE p.owner.id = :ownerId")
    Optional<Player> findDetailedByOwnerId(@Param("ownerId") Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Player p WHERE p.id = :id")
    Optional<Player> findByIdForUpdate(@Param("id") Long id);
}
