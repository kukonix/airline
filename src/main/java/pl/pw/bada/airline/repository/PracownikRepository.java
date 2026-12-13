package pl.pw.bada.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.Pracownik;

public interface PracownikRepository extends JpaRepository<Pracownik, Integer> {
}
