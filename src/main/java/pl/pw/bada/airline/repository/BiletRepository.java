package pl.pw.bada.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.Bilet;
import java.util.List;

public interface BiletRepository extends JpaRepository<Bilet, Integer> {
    List<Bilet> findByPasazerEmail(String email);
    List<Bilet> findByLotId(Integer lotId);
    boolean existsByLotIdAndNrMiejsca(Integer lotId, String nrMiejsca);
}