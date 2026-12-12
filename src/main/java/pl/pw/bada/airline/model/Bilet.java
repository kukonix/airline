// Bilet.java
package pl.pw.bada.airline.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "Bilety")
public class Bilet {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "bilet_seq")
    @SequenceGenerator(name = "bilet_seq", sequenceName = "SEQ_BILETY", allocationSize = 1)
    @Column(name = "ID_biletu")
    private Integer id;

    @Column(name = "Nr_miejsca")
    private String nrMiejsca;

    @Column(name = "Cena")
    private BigDecimal cena;

    @Column(name = "Data_zakupu")
    private LocalDate dataZakupu;

    @ManyToOne
    @JoinColumn(name = "ID_lotu")
    private Lot lot;

    @ManyToOne
    @JoinColumn(name = "ID_pasazera")
    private Pasazer pasazer;

    @ManyToOne
    @JoinColumn(name = "ID_klasy")
    private KlasaPodrozy klasaPodrozy;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNrMiejsca() { return nrMiejsca; }
    public void setNrMiejsca(String nrMiejsca) { this.nrMiejsca = nrMiejsca; }
    public BigDecimal getCena() { return cena; }
    public void setCena(BigDecimal cena) { this.cena = cena; }
    public LocalDate getDataZakupu() { return dataZakupu; }
    public void setDataZakupu(LocalDate dataZakupu) { this.dataZakupu = dataZakupu; }
    public Lot getLot() { return lot; }
    public void setLot(Lot lot) { this.lot = lot; }
    public Pasazer getPasazer() { return pasazer; }
    public void setPasazer(Pasazer pasazer) { this.pasazer = pasazer; }
    public KlasaPodrozy getKlasaPodrozy() { return klasaPodrozy; }
    public void setKlasaPodrozy(KlasaPodrozy klasaPodrozy) { this.klasaPodrozy = klasaPodrozy; }
}