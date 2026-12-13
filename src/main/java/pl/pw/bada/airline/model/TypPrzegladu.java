// TypPrzegladu.java
package pl.pw.bada.airline.model;

import jakarta.persistence.*;

@Entity
@Table(name = "Typy_Przegladow")
public class TypPrzegladu {
    @Id
    @Column(name = "ID_typu_przegladu")
    private Integer id;

    @Column(name = "Kod")
    private String kod;

    @Column(name = "Nazwa")
    private String nazwa;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getKod() { return kod; }
    public void setKod(String kod) { this.kod = kod; }
    public String getNazwa() { return nazwa; }
    public void setNazwa(String nazwa) { this.nazwa = nazwa; }
}