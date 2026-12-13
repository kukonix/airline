package pl.pw.bada.airline.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "Samoloty")
public class Samolot {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "samolot_seq")
    @SequenceGenerator(name = "samolot_seq", sequenceName = "SEQ_SAMOLOTY", allocationSize = 1)
    @Column(name = "ID_samolotu")
    private Integer id;

    @Column(name = "Numer_rejestracyjny")
    private String numerRejestracyjny;

    @Column(name = "Numer_seryjny")
    private String numerSeryjny;

    @Column(name = "Data_produkcji")
    private LocalDate dataProdukcji;

    @Column(name = "Data_zakupu")
    private LocalDate dataZakupu;

    @Column(name = "Wylatane_godziny")
    private Double wylataneGodziny;

    @Column(name = "Status_techniczny")
    private String statusTechniczny;

    @ManyToOne
    @JoinColumn(name = "ID_typu")
    private TypSamolotu typSamolotu;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNumerRejestracyjny() { return numerRejestracyjny; }
    public void setNumerRejestracyjny(String numerRejestracyjny) { this.numerRejestracyjny = numerRejestracyjny; }
    public String getNumerSeryjny() { return numerSeryjny; }
    public void setNumerSeryjny(String numerSeryjny) { this.numerSeryjny = numerSeryjny; }
    public LocalDate getDataProdukcji() { return dataProdukcji; }
    public void setDataProdukcji(LocalDate dataProdukcji) { this.dataProdukcji = dataProdukcji; }
    public LocalDate getDataZakupu() { return dataZakupu; }
    public void setDataZakupu(LocalDate dataZakupu) { this.dataZakupu = dataZakupu; }
    public Double getWylataneGodziny() { return wylataneGodziny; }
    public void setWylataneGodziny(Double wylataneGodziny) { this.wylataneGodziny = wylataneGodziny; }
    public String getStatusTechniczny() { return statusTechniczny; }
    public void setStatusTechniczny(String statusTechniczny) { this.statusTechniczny = statusTechniczny; }
    public TypSamolotu getTypSamolotu() { return typSamolotu; }
    public void setTypSamolotu(TypSamolotu typSamolotu) { this.typSamolotu = typSamolotu; }
}