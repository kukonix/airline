package pl.pw.bada.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.TypSamolotu;

public interface TypSamolotuRepository extends JpaRepository<TypSamolotu,Integer> {
}
