package app.repository;

import app.tourment.Registration;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {
    boolean existsByPlayerIdAndTournamentId(Long playerId, Long tournamentId);
    long countByTournamentId(Long tournamentId);
}