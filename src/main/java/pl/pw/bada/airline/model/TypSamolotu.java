package pl.pw.bada.airline.model;

import jakarta.persistence.*;

@Entity
@Table(name = "Typy_Samolotow")
public class TypSamolotu {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "typ_samolotu_seq")
    @SequenceGenerator(name = "typ_samolotu_seq", sequenceName = "SEQ_TYPY_SAMOLOTOW", allocationSize = 1)
    @Column(name = "ID_typu")
    private Integer id;

    @Column(name = "Producent")
    private String producent;

    @Column(name = "Model")
    private String model;

    @Column(name = "Predkosc_przelotowa")
    private Integer predkoscPrzelotowa;

    @Column(name = "Zasieg_km")
    private Integer zasiegKm;

    @Column(name = "Wymagana_zaloga")
    private Integer wymaganaZaloga;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getProducent() { return producent; }
    public void setProducent(String producent) { this.producent = producent; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public Integer getPredkoscPrzelotowa() { return predkoscPrzelotowa; }
    public void setPredkoscPrzelotowa(Integer predkoscPrzelotowa) { this.predkoscPrzelotowa = predkoscPrzelotowa; }
    public Integer getZasiegKm() { return zasiegKm; }
    public void setZasiegKm(Integer zasiegKm) { this.zasiegKm = zasiegKm; }
    public Integer getWymaganaZaloga() { return wymaganaZaloga; }
    public void setWymaganaZaloga(Integer wymaganaZaloga) { this.wymaganaZaloga = wymaganaZaloga; }
}