// Pracownik.java
package pl.pw.bada.airline.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "Pracownicy")
public class Pracownik {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "pracownik_seq")
    @SequenceGenerator(name = "pracownik_seq", sequenceName = "SEQ_PRACOWNICY", allocationSize = 1)
    @Column(name = "ID_pracownika")
    private Integer id;

    @Column(name = "Imie")
    private String imie;

    @Column(name = "Nazwisko")
    private String nazwisko;

    @Column(name = "PESEL")
    private String pesel;

    @Column(name = "Data_urodzenia")
    private LocalDate dataUrodzenia;

    @Column(name = "Nr_licencji_lotniczej")
    private String nrLicencjiLotniczej;

    @ManyToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "ID_adresu")
    private Adres adres;

    @OneToMany(mappedBy = "idPracownika", fetch = FetchType.EAGER)
    private List<Zatrudnienie> zatrudnienia = new ArrayList<>();

    // Metoda pomocnicza zwracająca aktualne stanowisko pracownika (np. "Kapitan")
    public String getAktualneStanowisko() {
        return zatrudnienia.stream()
                .filter(z -> z.getDataDo() == null && z.getStanowisko() != null)
                .map(z -> z.getStanowisko().getNazwa())
                .findFirst()
                .orElse("Brak przypisania");
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getImie() { return imie; }
    public void setImie(String imie) { this.imie = imie; }
    public String getNazwisko() { return nazwisko; }
    public void setNazwisko(String nazwisko) { this.nazwisko = nazwisko; }
    public String getPesel() { return pesel; }
    public void setPesel(String pesel) { this.pesel = pesel; }
    public LocalDate getDataUrodzenia() { return dataUrodzenia; }
    public void setDataUrodzenia(LocalDate dataUrodzenia) { this.dataUrodzenia = dataUrodzenia; }
    public String getNrLicencjiLotniczej() { return nrLicencjiLotniczej; }
    public void setNrLicencjiLotniczej(String nrLicencjiLotniczej) { this.nrLicencjiLotniczej = nrLicencjiLotniczej; }
    public Adres getAdres() { return adres; }
    public void setAdres(Adres adres) { this.adres = adres; }
    public List<Zatrudnienie> getZatrudnienia() { return zatrudnienia; }
}