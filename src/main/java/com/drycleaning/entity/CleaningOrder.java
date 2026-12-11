package com.drycleaning.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@Entity @Table(name="orders")
public class CleaningOrder {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional=false) @JoinColumn(name="client_id",nullable=false)
    private UserAccount client;
    @ManyToOne(optional=false) @JoinColumn(name="service_id",nullable=false)
    private CleaningService service;
    @Column(nullable=false,length=150)
    private String itemName;
    @Column(nullable=false,length=500)
    private String note;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20)
    private OrderStatus status;
    @Column(nullable=false,precision=12,scale=2)
    private BigDecimal totalPrice;
    @Column(nullable=false)
    private LocalDateTime createdAt;
    
    private LocalDateTime completedAt;
    public Long getId() { return id; }
    public void setId(Long id) { this.id=id; }
    public UserAccount getClient() { return client; }
    public void setClient(UserAccount client) { this.client=client; }
    public CleaningService getService() { return service; }
    public void setService(CleaningService service) { this.service=service; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName=itemName; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note=note; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status=status; }
    public BigDecimal getTotalPrice() { return totalPrice; }
    public void setTotalPrice(BigDecimal totalPrice) { this.totalPrice=totalPrice; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt=createdAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt=completedAt; }
}
