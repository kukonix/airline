// Stanowisko.java
package pl.pw.bada.airline.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "Stanowiska")
public class Stanowisko {
    @Id
    @Column(name = "ID_stanowiska")
    private Integer id;

    @Column(name = "Nazwa")
    private String nazwa;

    @Column(name = "Wynagrodzenie")
    private BigDecimal wynagrodzenie;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNazwa() { return nazwa; }
    public void setNazwa(String nazwa) { this.nazwa = nazwa; }
    public BigDecimal getWynagrodzenie() { return wynagrodzenie; }
    public void setWynagrodzenie(BigDecimal wynagrodzenie) { this.wynagrodzenie = wynagrodzenie; }
}