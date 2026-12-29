package pl.pw.bada.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.Zatrudnienie;

import java.util.List;

public interface ZatrudnienieRepository extends JpaRepository<Zatrudnienie, Zatrudnienie.ZatrudnienieId> {
    List<Zatrudnienie> findByIdPracownika(Integer idPracownika);
}
