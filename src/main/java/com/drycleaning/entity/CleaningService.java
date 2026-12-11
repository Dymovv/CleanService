package com.drycleaning.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity @Table(name="services")
public class CleaningService {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false,unique=true,length=120)
    private String name;
    @Column(nullable=false,length=500)
    private String description;
    @Column(nullable=false,precision=12,scale=2)
    private BigDecimal price;
    public Long getId() { return id; }
    public void setId(Long id) { this.id=id; }
    public String getName() { return name; }
    public void setName(String name) { this.name=name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description=description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price=price; }
}
