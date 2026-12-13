// Zatrudnienie.java
package pl.pw.bada.airline.model;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

@Entity
@Table(name = "Zatrudnienia")
@IdClass(Zatrudnienie.ZatrudnienieId.class)
public class Zatrudnienie {
    @Id
    @Column(name = "ID_pracownika")
    private Integer idPracownika;

    @Id
    @Column(name = "ID_stanowiska")
    private Integer idStanowiska;

    @Id
    @Column(name = "Data_od")
    private LocalDate dataOd;

    @Column(name = "Data_do")
    private LocalDate dataDo;

    @ManyToOne
    @JoinColumn(name = "ID_stanowiska", insertable = false, updatable = false)
    private Stanowisko stanowisko;

    public Integer getIdPracownika() { return idPracownika; }
    public void setIdPracownika(Integer idPracownika) { this.idPracownika = idPracownika; }
    public Integer getIdStanowiska() { return idStanowiska; }
    public void setIdStanowiska(Integer idStanowiska) { this.idStanowiska = idStanowiska; }
    public LocalDate getDataOd() { return dataOd; }
    public void setDataOd(LocalDate dataOd) { this.dataOd = dataOd; }
    public LocalDate getDataDo() { return dataDo; }
    public void setDataDo(LocalDate dataDo) { this.dataDo = dataDo; }
    public Stanowisko getStanowisko() { return stanowisko; }

    public static class ZatrudnienieId implements Serializable {
        private Integer idPracownika;
        private Integer idStanowiska;
        private LocalDate dataOd;
        public ZatrudnienieId() {}
        public ZatrudnienieId(Integer idPracownika, Integer idStanowiska, LocalDate dataOd) {
            this.idPracownika = idPracownika; this.idStanowiska = idStanowiska; this.dataOd = dataOd;
        }
        @Override public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ZatrudnienieId that)) return false;
            return Objects.equals(idPracownika, that.idPracownika) && Objects.equals(idStanowiska, that.idStanowiska) && Objects.equals(dataOd, that.dataOd);
        }
        @Override public int hashCode() { return Objects.hash(idPracownika, idStanowiska, dataOd); }
    }
}