package pl.pw.bada.airline.model;

import jakarta.persistence.*;

@Entity
@Table(name = "Lotniska")
public class Lotnisko {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "lotnisko_seq")
    @SequenceGenerator(name = "lotnisko_seq", sequenceName = "SEQ_LOTNISKA", allocationSize = 1)
    @Column(name = "ID_lotniska")
    private Integer id;

    @Column(name = "Kod_IATA")
    private String kodIata;

    @Column(name = "Kod_ICAO")
    private String kodIcao;

    @Column(name = "Nazwa")
    private String nazwa;

    @Column(name = "Miasto")
    private String miasto;

    @Column(name = "Strefa_czasowa")
    private String strefaCzasowa;

    @Column(name = "Czy_baza")
    private String czyBaza;

    @Column(name = "ID_kraju")
    private Integer idKraju;

    @ManyToOne
    @JoinColumn(name = "ID_kraju", insertable = false, updatable = false)
    private Kraj kraj;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getKodIata() { return kodIata; }
    public void setKodIata(String kodIata) { this.kodIata = kodIata; }
    public String getKodIcao() { return kodIcao; }
    public void setKodIcao(String kodIcao) { this.kodIcao = kodIcao; }
    public String getNazwa() { return nazwa; }
    public void setNazwa(String nazwa) { this.nazwa = nazwa; }
    public String getMiasto() { return miasto; }
    public void setMiasto(String miasto) { this.miasto = miasto; }
    public String getStrefaCzasowa() { return strefaCzasowa; }
    public void setStrefaCzasowa(String strefaCzasowa) { this.strefaCzasowa = strefaCzasowa; }
    public String getCzyBaza() { return czyBaza; }
    public void setCzyBaza(String czyBaza) { this.czyBaza = czyBaza; }
    public Integer getIdKraju() { return idKraju; }
    public void setIdKraju(Integer idKraju) { this.idKraju = idKraju; }
    public Kraj getKraj() { return kraj; }
}