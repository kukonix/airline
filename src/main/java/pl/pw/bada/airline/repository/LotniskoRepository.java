package pl.pw.bada.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.Lotnisko;

public interface LotniskoRepository extends JpaRepository<Lotnisko, Integer> {
}