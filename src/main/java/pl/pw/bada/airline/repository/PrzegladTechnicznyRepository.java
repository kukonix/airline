package pl.pw.bada.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.PrzegladTechniczny;

public interface PrzegladTechnicznyRepository extends JpaRepository<PrzegladTechniczny, Integer> {
}
