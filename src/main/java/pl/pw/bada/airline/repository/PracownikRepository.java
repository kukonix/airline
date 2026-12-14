package pl.pw.bada.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.Pracownik;

import java.util.Optional;

public interface PracownikRepository extends JpaRepository<Pracownik, Integer> {
    Optional<Pracownik> findByPesel(String pesel);
    Optional<Pracownik> findByNrLicencjiLotniczejIgnoreCase(String nrLicencjiLotniczej);
}
