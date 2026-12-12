package pl.pw.bada.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.Lot;

public interface LotRepository extends JpaRepository<Lot, Integer> {
}