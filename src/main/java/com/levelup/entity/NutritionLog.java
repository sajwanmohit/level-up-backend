package com.levelup.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;
@Entity @Table(name="nutrition_log")
public class NutritionLog {
    @Id @UuidGenerator private UUID id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false) private User user;
    @Column(name="log_date",nullable=false) private LocalDate logDate;
    @Column(nullable=false,precision=9,scale=2) private BigDecimal calories;
    @Column(nullable=false,precision=9,scale=2) private BigDecimal protein;
    @Column(nullable=false,precision=9,scale=2) private BigDecimal carbohydrates;
    @Column(nullable=false,precision=9,scale=2) private BigDecimal fats;
    @Column(nullable=false,precision=9,scale=2) private BigDecimal fibre;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    @Column(name="updated_at",nullable=false) private Instant updatedAt;
    protected NutritionLog(){}
    public NutritionLog(User user,LocalDate logDate,BigDecimal calories,BigDecimal protein,BigDecimal carbohydrates,BigDecimal fats,BigDecimal fibre){
        this.user=user;this.logDate=logDate;this.calories=calories;this.protein=protein;this.carbohydrates=carbohydrates;this.fats=fats;this.fibre=fibre;
    }
    @PrePersist void createTimestamps(){createdAt=updatedAt=Instant.now();}
    @PreUpdate void updateTimestamp(){updatedAt=Instant.now();}
    public UUID getId(){return id;} public LocalDate getLogDate(){return logDate;} public BigDecimal getCalories(){return calories;}
    public BigDecimal getProtein(){return protein;} public BigDecimal getCarbohydrates(){return carbohydrates;}
    public BigDecimal getFats(){return fats;} public BigDecimal getFibre(){return fibre;}
    public User getUser(){return user;}
    public void update(BigDecimal calories,BigDecimal protein,BigDecimal carbohydrates,BigDecimal fats,BigDecimal fibre){
        this.calories=calories;this.protein=protein;this.carbohydrates=carbohydrates;this.fats=fats;this.fibre=fibre;
    }
}
