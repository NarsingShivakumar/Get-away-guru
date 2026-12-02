package com.TravelWebsite.GetAwayGuru.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity
@Table(name="travel_packages", indexes=@Index(name="idx_package_location_category",columnList="location,category,active"))
public class HolidayPackage {
    public enum Category { affordable, luxury, coupleFriendly }
    public enum Region { NATIONAL, INTERNATIONAL }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false,length=160) public String name;
    @Column(nullable=false,length=4000) public String description;
    @Column(nullable=false,length=100) public String location;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=24) public Category category;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=24) public Region region;
    @Column(nullable=false,precision=12,scale=2) public BigDecimal price;
    @Column(length=500) public String seedImagePath;
    @Column(length=100) public String imageContentType;
    public byte[] photo;
    @Column(nullable=false) public boolean active=true;
    @Column(unique=true,length=64) public String seedKey;
    @Version public long version;
    public Long getId(){return id;}
}
