package pl.pw.bada.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.Kraj;

public interface KrajRepository extends JpaRepository<Kraj, Integer> {
}
