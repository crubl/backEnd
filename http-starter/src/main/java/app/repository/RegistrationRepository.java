package app.repository;

import app.tourment.Registration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {
    boolean existsByPlayerIdAndTournamentId(Long playerId, Long tournamentId);
    long countByTournamentId(Long tournamentId);

    @Query("SELECT DISTINCT r FROM Registration r JOIN FETCH r.player p LEFT JOIN FETCH p.owner JOIN FETCH r.tournament")
    java.util.List<Registration> findAllWithPlayerAndTournament();
}
