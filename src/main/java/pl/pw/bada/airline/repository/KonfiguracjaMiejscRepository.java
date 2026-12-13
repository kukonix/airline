package pl.pw.bada.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pw.bada.airline.model.KonfiguracjaMiejsc;
import java.util.List;

public interface KonfiguracjaMiejscRepository extends JpaRepository<KonfiguracjaMiejsc, KonfiguracjaMiejsc.KonfigId> {
    List<KonfiguracjaMiejsc> findByIdTypu(Integer idTypu);
}