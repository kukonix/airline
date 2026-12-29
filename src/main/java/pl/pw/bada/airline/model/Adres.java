package pl.pw.bada.airline.model;

import jakarta.persistence.*;

@Entity
@Table(name = "Adresy")
public class Adres {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "adres_seq")
    @SequenceGenerator(name = "adres_seq", sequenceName = "SEQ_ADRESY", allocationSize = 1)
    @Column(name = "ID_adresu")
    private Integer id;

    @Column(name = "Ulica")
    private String ulica;

    @Column(name = "Numer_domu")
    private String numerDomu;

    @Column(name = "Numer_mieszkania")
    private String numerMieszkania;

    @Column(name = "Miasto")
    private String miasto;

    @Column(name = "ID_poczty")
    private Integer idPoczty;

    @Column(name = "ID_kraju")
    private Integer idKraju;

    @ManyToOne
    @JoinColumn(name = "ID_poczty", insertable = false, updatable = false)
    private Poczta poczta;

    @ManyToOne
    @JoinColumn(name = "ID_kraju", insertable = false, updatable = false)
    private Kraj kraj;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getUlica() { return ulica; }
    public void setUlica(String ulica) { this.ulica = ulica; }
    public String getNumerDomu() { return numerDomu; }
    public void setNumerDomu(String numerDomu) { this.numerDomu = numerDomu; }
    public String getNumerMieszkania() { return numerMieszkania; }
    public void setNumerMieszkania(String numerMieszkania) { this.numerMieszkania = numerMieszkania; }
    public String getMiasto() { return miasto; }
    public void setMiasto(String miasto) { this.miasto = miasto; }
    public Integer getIdPoczty() { return idPoczty; }
    public void setIdPoczty(Integer idPoczty) { this.idPoczty = idPoczty; }
    public Integer getIdKraju() { return idKraju; }
    public void setIdKraju(Integer idKraju) { this.idKraju = idKraju; }
    public Poczta getPoczta() { return poczta; }
    public Kraj getKraj() { return kraj; }
}