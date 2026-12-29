package pl.pw.bada.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.Poczta;

import java.util.Optional;

public interface PocztaRepository extends JpaRepository<Poczta, Integer> {
    Optional<Poczta> findByKodPocztowyIgnoreCase(String kodPocztowy);
}
