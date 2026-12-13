// PrzegladTechniczny.java
package pl.pw.bada.airline.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "Przeglady_Techniczne")
public class PrzegladTechniczny {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "przeglad_seq")
    @SequenceGenerator(name = "przeglad_seq", sequenceName = "SEQ_PRZEGLADY", allocationSize = 1)
    @Column(name = "ID_przegladu")
    private Integer id;

    @Column(name = "Data_rozpoczecia")
    private LocalDate dataRozpoczecia;

    @Column(name = "Data_zakonczenia")
    private LocalDate dataZakonczenia;

    @Column(name = "Koszt")
    private BigDecimal koszt;

    @Column(name = "Wynik_inspekcji")
    private String wynikInspekcji;

    @Column(name = "Opis_usterek")
    private String opisUsterek;

    @ManyToOne
    @JoinColumn(name = "ID_samolotu")
    private Samolot samolot;

    @ManyToOne
    @JoinColumn(name = "ID_typu_przegladu")
    private TypPrzegladu typPrzegladu;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public LocalDate getDataRozpoczecia() { return dataRozpoczecia; }
    public void setDataRozpoczecia(LocalDate dataRozpoczecia) { this.dataRozpoczecia = dataRozpoczecia; }
    public LocalDate getDataZakonczenia() { return dataZakonczenia; }
    public void setDataZakonczenia(LocalDate dataZakonczenia) { this.dataZakonczenia = dataZakonczenia; }
    public BigDecimal getKoszt() { return koszt; }
    public void setKoszt(BigDecimal koszt) { this.koszt = koszt; }
    public String getWynikInspekcji() { return wynikInspekcji; }
    public void setWynikInspekcji(String wynikInspekcji) { this.wynikInspekcji = wynikInspekcji; }
    public String getOpisUsterek() { return opisUsterek; }
    public void setOpisUsterek(String opisUsterek) { this.opisUsterek = opisUsterek; }
    public Samolot getSamolot() { return samolot; }
    public void setSamolot(Samolot samolot) { this.samolot = samolot; }
    public TypPrzegladu getTypPrzegladu() { return typPrzegladu; }
    public void setTypPrzegladu(TypPrzegladu typPrzegladu) { this.typPrzegladu = typPrzegladu; }
}