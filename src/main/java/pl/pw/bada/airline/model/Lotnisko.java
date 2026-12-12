package pl.pw.bada.airline.model;

import jakarta.persistence.*;

@Entity
@Table(name = "Lotniska")
public class Lotnisko {
    @Id
    @Column(name = "ID_lotniska")
    private Integer id;

    @Column(name = "Kod_IATA")
    private String kodIata;

    @Column(name = "Nazwa")
    private String nazwa;

    @Column(name = "Miasto")
    private String miasto;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getKodIata() { return kodIata; }
    public void setKodIata(String kodIata) { this.kodIata = kodIata; }
    public String getNazwa() { return nazwa; }
    public void setNazwa(String nazwa) { this.nazwa = nazwa; }
    public String getMiasto() { return miasto; }
    public void setMiasto(String miasto) { this.miasto = miasto; }
}