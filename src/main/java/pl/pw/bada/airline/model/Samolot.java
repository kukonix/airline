package pl.pw.bada.airline.model;

import jakarta.persistence.*;

@Entity
@Table(name = "Samoloty")
public class Samolot {
    @Id
    @Column(name = "ID_samolotu")
    private Integer id;

    @Column(name = "Numer_rejestracyjny")
    private String numerRejestracyjny;

    @Column(name = "Status_techniczny")
    private String statusTechniczny;

    @ManyToOne
    @JoinColumn(name = "ID_typu")
    private TypSamolotu typSamolotu;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNumerRejestracyjny() { return numerRejestracyjny; }
    public void setNumerRejestracyjny(String numerRejestracyjny) { this.numerRejestracyjny = numerRejestracyjny; }
    public String getStatusTechniczny() { return statusTechniczny; }
    public void setStatusTechniczny(String statusTechniczny) { this.statusTechniczny = statusTechniczny; }
    public TypSamolotu getTypSamolotu() { return typSamolotu; }
    public void setTypSamolotu(TypSamolotu typSamolotu) { this.typSamolotu = typSamolotu; }
}