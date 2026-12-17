package pl.pw.bada.airline.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.Trasa;

import java.util.Optional;

public interface TrasaRepository extends JpaRepository<Trasa, Integer> {
    Optional<Trasa> findByLotniskoOdlotuIdAndLotniskoPrzylotuId(Integer odlotId, Integer przylotId);
}
