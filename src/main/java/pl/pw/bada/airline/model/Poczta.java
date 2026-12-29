package pl.pw.bada.airline.model;

import jakarta.persistence.*;

@Entity
@Table(name = "Poczty")
public class Poczta {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "poczta_seq")
    @SequenceGenerator(name = "poczta_seq", sequenceName = "SEQ_POCZTY", allocationSize = 1)
    @Column(name = "ID_poczty")
    private Integer id;

    @Column(name = "Kod_pocztowy")
    private String kodPocztowy;

    @Column(name = "Poczta")
    private String poczta;

    public Poczta() {}

    public Poczta(String kodPocztowy, String poczta) {
        this.kodPocztowy = kodPocztowy;
        this.poczta = poczta;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getKodPocztowy() { return kodPocztowy; }
    public void setKodPocztowy(String kodPocztowy) { this.kodPocztowy = kodPocztowy; }
    public String getPoczta() { return poczta; }
    public void setPoczta(String poczta) { this.poczta = poczta; }
}
