package pl.pw.bada.airline.model;

import jakarta.persistence.*;

@Entity
@Table(name = "Trasy")
public class Trasa {
    @Id
    @Column(name = "ID_trasy")
    private Integer id;

    @Column(name = "Kod_trasy")
    private String kodTrasy;

    @Column(name = "Dystans_km")
    private Integer dystansKm;

    @Column(name = "Standardowy_czas_lotu")
    private Integer standardowyCzasLotu;

    @ManyToOne
    @JoinColumn(name = "ID_lotniska_odlotu")
    private Lotnisko lotniskoOdlotu;

    @ManyToOne
    @JoinColumn(name = "ID_lotniska_przylotu")
    private Lotnisko lotniskoPrzylotu;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getKodTrasy() { return kodTrasy; }
    public void setKodTrasy(String kodTrasy) { this.kodTrasy = kodTrasy; }
    public Integer getDystansKm() { return dystansKm; }
    public void setDystansKm(Integer dystansKm) { this.dystansKm = dystansKm; }
    public Integer getStandardowyCzasLotu() { return standardowyCzasLotu; }
    public void setStandardowyCzasLotu(Integer standardowyCzasLotu) { this.standardowyCzasLotu = standardowyCzasLotu; }
    public Lotnisko getLotniskoOdlotu() { return lotniskoOdlotu; }
    public void setLotniskoOdlotu(Lotnisko lotniskoOdlotu) { this.lotniskoOdlotu = lotniskoOdlotu; }
    public Lotnisko getLotniskoPrzylotu() { return lotniskoPrzylotu; }
    public void setLotniskoPrzylotu(Lotnisko lotniskoPrzylotu) { this.lotniskoPrzylotu = lotniskoPrzylotu; }
}