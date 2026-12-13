package pl.pw.bada.airline.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "Pasazerowie")
public class Pasazer {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "pasazer_seq")
    @SequenceGenerator(name = "pasazer_seq", sequenceName = "SEQ_PASAZEROWIE", allocationSize = 1)
    @Column(name = "ID_pasazera")
    private Integer id;

    @Column(name = "Imie")
    private String imie;

    @Column(name = "Nazwisko")
    private String nazwisko;

    @Column(name = "Email")
    private String email;

    @Column(name = "Numer_dokumentu")
    private String numerDokumentu;

    @Column(name = "Data_urodzenia")
    private LocalDate dataUrodzenia;

    @Column(name = "Nr_telefonu")
    private String nrTelefonu;

    @Column(name = "Haslo")
    private String haslo;

    @ManyToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "ID_adresu")
    private Adres adres;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getImie() { return imie; }
    public void setImie(String imie) { this.imie = imie; }
    public String getNazwisko() { return nazwisko; }
    public void setNazwisko(String nazwisko) { this.nazwisko = nazwisko; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getNumerDokumentu() { return numerDokumentu; }
    public void setNumerDokumentu(String numerDokumentu) { this.numerDokumentu = numerDokumentu; }
    public LocalDate getDataUrodzenia() { return dataUrodzenia; }
    public void setDataUrodzenia(LocalDate dataUrodzenia) { this.dataUrodzenia = dataUrodzenia; }
    public String getNrTelefonu() { return nrTelefonu; }
    public void setNrTelefonu(String nrTelefonu) { this.nrTelefonu = nrTelefonu; }
    public Adres getAdres() { return adres; }
    public void setAdres(Adres adres) { this.adres = adres; }
    public String getHaslo() { return haslo; }
    public void setHaslo(String haslo) { this.haslo = haslo; }
}