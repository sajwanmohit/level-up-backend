package com.levelup.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;
@Entity @Table(name="body_weight_entry")
public class BodyWeightEntry {
    @Id @UuidGenerator private UUID id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false) private User user;
    @Column(name="entry_date",nullable=false) private LocalDate entryDate;
    @Column(nullable=false,precision=7,scale=2) private BigDecimal weight;
    @Column(nullable=false,length=8) private String unit;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    @Column(name="updated_at",nullable=false) private Instant updatedAt;
    protected BodyWeightEntry(){}
    public BodyWeightEntry(User user,LocalDate entryDate,BigDecimal weight,String unit){this.user=user;this.entryDate=entryDate;this.weight=weight;this.unit=unit;}
    @PrePersist void createTimestamps(){createdAt=updatedAt=Instant.now();}
    @PreUpdate void updateTimestamp(){updatedAt=Instant.now();}
    public UUID getId(){return id;} public LocalDate getEntryDate(){return entryDate;} public BigDecimal getWeight(){return weight;} public String getUnit(){return unit;}
    public User getUser(){return user;}
    public void update(LocalDate entryDate,BigDecimal weight,String unit){this.entryDate=entryDate;this.weight=weight;this.unit=unit;}
}
