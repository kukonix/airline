package pl.pw.bada.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.KlasaPodrozy;

public interface KlasaPodrozyRepository extends JpaRepository<KlasaPodrozy, Integer> {
}