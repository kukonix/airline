package pl.pw.bada.airline.model;

import jakarta.persistence.*;

@Entity
@Table(name = "Typy_Samolotow")
public class TypSamolotu {
    @Id
    @Column(name = "ID_typu")
    private Integer id;

    @Column(name = "Producent")
    private String producent;

    @Column(name = "Model")
    private String model;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getProducent() { return producent; }
    public void setProducent(String producent) { this.producent = producent; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
}