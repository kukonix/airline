// KlasaPodrozy.java
package pl.pw.bada.airline.model;

import jakarta.persistence.*;

@Entity
@Table(name = "Klasy_Podrozy")
public class KlasaPodrozy {
    @Id
    @Column(name = "ID_klasy")
    private Integer id;

    @Column(name = "Nazwa")
    private String nazwa;

    @Column(name = "Maksymalny_bagaz_kg")
    private Integer maksymalnyBagazKg;

    @Column(name = "Czy_posilek_w_cenie")
    private String czyPosilekWCenie;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNazwa() { return nazwa; }
    public void setNazwa(String nazwa) { this.nazwa = nazwa; }
    public Integer getMaksymalnyBagazKg() { return maksymalnyBagazKg; }
    public void setMaksymalnyBagazKg(Integer maksymalnyBagazKg) { this.maksymalnyBagazKg = maksymalnyBagazKg; }
    public String getCzyPosilekWCenie() {return czyPosilekWCenie;}
    public void setCzyPosilekWCenie(String czyPosilekWCenie) {this.czyPosilekWCenie = czyPosilekWCenie;}
}