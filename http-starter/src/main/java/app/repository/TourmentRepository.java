package app.repository;

import app.tourment.Tourment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TourmentRepository extends JpaRepository<Tourment, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Tourment t WHERE t.id = :id")
    Optional<Tourment> findByIdForUpdate(@Param("id") Long id);
}
