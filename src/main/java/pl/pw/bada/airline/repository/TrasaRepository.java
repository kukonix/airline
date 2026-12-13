package pl.pw.bada.airline.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.Trasa;

public interface TrasaRepository extends JpaRepository<Trasa, Integer> {
}
