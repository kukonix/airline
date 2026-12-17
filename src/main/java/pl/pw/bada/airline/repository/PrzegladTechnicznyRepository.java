package pl.pw.bada.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.PrzegladTechniczny;

import java.util.List;

public interface PrzegladTechnicznyRepository extends JpaRepository<PrzegladTechniczny, Integer> {
    List<PrzegladTechniczny> findBySamolotId(Integer samolotId);
}
