package pl.pw.bada.airline.model;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name = "Konfiguracje_Miejsc")
@IdClass(KonfiguracjaMiejsc.KonfigId.class)
public class KonfiguracjaMiejsc {

    @Id
    @Column(name = "ID_typu")
    private Integer idTypu;

    @Id
    @Column(name = "ID_klasy")
    private Integer idKlasy;

    @Column(name = "Liczba_miejsc")
    private Integer liczbaMiejsc;

    public Integer getIdTypu() { return idTypu; }
    public void setIdTypu(Integer idTypu) { this.idTypu = idTypu; }
    public Integer getIdKlasy() { return idKlasy; }
    public void setIdKlasy(Integer idKlasy) { this.idKlasy = idKlasy; }
    public Integer getLiczbaMiejsc() { return liczbaMiejsc; }
    public void setLiczbaMiejsc(Integer liczbaMiejsc) { this.liczbaMiejsc = liczbaMiejsc; }

    public static class KonfigId implements Serializable {
        private Integer idTypu;
        private Integer idKlasy;
        public KonfigId() {}
        public KonfigId(Integer idTypu, Integer idKlasy) { this.idTypu = idTypu; this.idKlasy = idKlasy; }
        @Override public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof KonfigId that)) return false;
            return Objects.equals(idTypu, that.idTypu) && Objects.equals(idKlasy, that.idKlasy);
        }
        @Override public int hashCode() { return Objects.hash(idTypu, idKlasy); }
    }
}