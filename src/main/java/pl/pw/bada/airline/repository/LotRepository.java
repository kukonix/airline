package pl.pw.bada.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.pw.bada.airline.model.Lot;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface LotRepository extends JpaRepository<Lot, Integer> {

    @Query("""
           SELECT l FROM Lot l
           WHERE l.statusLotu IN ('P', 'S')
             AND (:odlotId IS NULL OR l.trasa.lotniskoOdlotu.id = :odlotId)
             AND (:przylotId IS NULL OR l.trasa.lotniskoPrzylotu.id = :przylotId)
             AND (:dataOd IS NULL OR l.planowanyOdlot >= :dataOd)
             AND (:dataDo IS NULL OR l.planowanyOdlot < :dataDo)
           ORDER BY l.planowanyOdlot ASC
           """)
    List<Lot> szukajLotow(@Param("odlotId") Integer odlotId,
                          @Param("przylotId") Integer przylotId,
                          @Param("dataOd") LocalDateTime dataOd,
                          @Param("dataDo") LocalDateTime dataDo);

    @Query("""
           SELECT DISTINCT l FROM Lot l
           LEFT JOIN FETCH l.zaloga
           WHERE EXISTS (SELECT z FROM l.zaloga z WHERE z.id = :pracownikId)
           ORDER BY l.planowanyOdlot ASC
           """)
    List<Lot> findByZalogaIdOrderByPlanowanyOdlotAsc(@Param("pracownikId") Integer pracownikId);

    @Query("SELECT DISTINCT l FROM Lot l LEFT JOIN FETCH l.zaloga")
    List<Lot> findAllWithZaloga();

    @Query("SELECT l FROM Lot l LEFT JOIN FETCH l.zaloga WHERE l.id = :id")
    Optional<Lot> findByIdWithZaloga(@Param("id") Integer id);
}