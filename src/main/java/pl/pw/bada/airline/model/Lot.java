package pl.pw.bada.airline.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "Loty")
public class Lot {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "lot_seq")
    @SequenceGenerator(name = "lot_seq", sequenceName = "SEQ_LOTY", allocationSize = 1)
    @Column(name = "ID_lotu")
    private Integer id;

    @Column(name = "Numer_lotu")
    private String numerLotu;

    @Column(name = "Planowany_odlot")
    private LocalDateTime planowanyOdlot;

    @Column(name = "Planowany_przylot")
    private LocalDateTime planowanyPrzylot;

    @Column(name = "Rzeczywisty_odlot")
    private LocalDateTime rzeczywistyOdlot;

    @Column(name = "Rzeczywisty_przylot")
    private LocalDateTime rzeczywistyPrzylot;

    @Column(name = "Status_lotu")
    private String statusLotu;

    @Column(name = "Bramka")
    private String bramka;

    @ManyToOne
    @JoinColumn(name = "ID_trasy")
    private Trasa trasa;

    @ManyToOne
    @JoinColumn(name = "ID_samolotu")
    private Samolot samolot;

    @ManyToMany
    @JoinTable(
            name = "Obsady_Lotow",
            joinColumns = @JoinColumn(name = "ID_lotu"),
            inverseJoinColumns = @JoinColumn(name = "ID_pracownika")
    )

    private java.util.List<Pracownik> zaloga = new java.util.ArrayList<>();

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNumerLotu() { return numerLotu; }
    public void setNumerLotu(String numerLotu) { this.numerLotu = numerLotu; }
    public LocalDateTime getPlanowanyOdlot() { return planowanyOdlot; }
    public void setPlanowanyOdlot(LocalDateTime planowanyOdlot) { this.planowanyOdlot = planowanyOdlot; }
    public LocalDateTime getPlanowanyPrzylot() { return planowanyPrzylot; }
    public void setPlanowanyPrzylot(LocalDateTime planowanyPrzylot) { this.planowanyPrzylot = planowanyPrzylot; }
    public LocalDateTime getRzeczywistyOdlot() { return rzeczywistyOdlot; }
    public void setRzeczywistyOdlot(LocalDateTime rzeczywistyOdlot) { this.rzeczywistyOdlot = rzeczywistyOdlot; }
    public LocalDateTime getRzeczywistyPrzylot() { return rzeczywistyPrzylot; }
    public void setRzeczywistyPrzylot(LocalDateTime rzeczywistyPrzylot) { this.rzeczywistyPrzylot = rzeczywistyPrzylot; }
    public String getStatusLotu() { return statusLotu; }
    public void setStatusLotu(String statusLotu) { this.statusLotu = statusLotu; }
    public String getBramka() { return bramka; }
    public void setBramka(String bramka) { this.bramka = bramka; }
    public Trasa getTrasa() { return trasa; }
    public void setTrasa(Trasa trasa) { this.trasa = trasa; }
    public Samolot getSamolot() { return samolot; }
    public void setSamolot(Samolot samolot) { this.samolot = samolot; }
    public java.util.List<Pracownik> getZaloga() { return zaloga; }
    public void setZaloga(List<Pracownik> zaloga) {this.zaloga = zaloga;}
}