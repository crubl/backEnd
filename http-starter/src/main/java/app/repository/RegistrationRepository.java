package app.repository;

import app.tourment.Registration;
import app.tourment.Tourment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {
    boolean existsByPlayerIdAndTournamentId(Long playerId, Long tournamentId);
    long countByTournamentId(Long tournamentId);
    long countByPlayerIdAndTournamentStatusIn(Long playerId, Collection<Tourment.Status> statuses);

    @Query("SELECT DISTINCT r FROM Registration r JOIN FETCH r.player p LEFT JOIN FETCH p.owner JOIN FETCH r.tournament")
    List<Registration> findAllWithPlayerAndTournament();

    @Query("SELECT DISTINCT r FROM Registration r JOIN FETCH r.player p LEFT JOIN FETCH p.owner JOIN FETCH r.tournament WHERE p.owner.id = :ownerId")
    List<Registration> findAllByOwnerIdWithPlayerAndTournament(@Param("ownerId") Long ownerId);
}
