package pl.pw.bada.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.Zatrudnienie;

public interface ZatrudnienieRepository extends JpaRepository<Zatrudnienie, Zatrudnienie.ZatrudnienieId> {
}
