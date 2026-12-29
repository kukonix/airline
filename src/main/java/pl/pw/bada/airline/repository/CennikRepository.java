package pl.pw.bada.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.Cennik;

public interface CennikRepository extends JpaRepository<Cennik, Integer> {
}
