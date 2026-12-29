package pl.pw.bada.airline.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "Cennik")
public class Cennik {
    @Id
    @Column(name = "ID_cennika")
    private Integer id;

    @Column(name = "Stawka_bazowa")
    private Double stawkaBazowa;

    @Column(name = "Stawka_za_km")
    private Double stawkaZaKm;

    @Column(name = "Mnoznik_business")
    private Double mnoznikBusiness;

    public Cennik() {}

    public Cennik(Integer id, Double stawkaBazowa, Double stawkaZaKm, Double mnoznikBusiness) {
        this.id = id;
        this.stawkaBazowa = stawkaBazowa;
        this.stawkaZaKm = stawkaZaKm;
        this.mnoznikBusiness = mnoznikBusiness;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Double getStawkaBazowa() { return stawkaBazowa; }
    public void setStawkaBazowa(Double stawkaBazowa) { this.stawkaBazowa = stawkaBazowa; }
    public Double getStawkaZaKm() { return stawkaZaKm; }
    public void setStawkaZaKm(Double stawkaZaKm) { this.stawkaZaKm = stawkaZaKm; }
    public Double getMnoznikBusiness() { return mnoznikBusiness; }
    public void setMnoznikBusiness(Double mnoznikBusiness) { this.mnoznikBusiness = mnoznikBusiness; }
}
