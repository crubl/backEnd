package app.repository;

import app.tourment.Tourment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TourmentRepository extends JpaRepository<Tourment, Long> {
}