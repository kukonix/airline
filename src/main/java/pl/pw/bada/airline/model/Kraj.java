package pl.pw.bada.airline.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "Kraje")
public class Kraj {
    @Id
    @Column(name = "ID_kraju")
    private Integer id;

    @Column(name = "Nazwa")
    private String nazwa;

    @Column(name = "Kod_ISO")
    private String kodIso;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNazwa() { return nazwa; }
    public void setNazwa(String nazwa) { this.nazwa = nazwa; }
    public String getKodIso() { return kodIso; }
    public void setKodIso(String kodIso) { this.kodIso = kodIso; }
}
