package pl.pw.bada.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.TypPrzegladu;

public interface TypPrzegladuRepository extends JpaRepository<TypPrzegladu,Integer> {
}
