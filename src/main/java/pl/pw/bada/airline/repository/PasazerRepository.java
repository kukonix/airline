package pl.pw.bada.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.Pasazer;
import java.util.Optional;

public interface PasazerRepository extends JpaRepository<Pasazer, Integer> {
    Optional<Pasazer> findByEmail(String email);
}