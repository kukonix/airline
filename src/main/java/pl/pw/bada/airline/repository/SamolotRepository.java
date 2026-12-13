package pl.pw.bada.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.Samolot;

public interface SamolotRepository extends JpaRepository<Samolot,Integer> {
}
