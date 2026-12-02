package com.TravelWebsite.GetAwayGuru.model;
import jakarta.persistence.*;
@Entity @Table(name="seed_imports")
public class SeedImport {
    @Id public String id;
    protected SeedImport() {}
    public SeedImport(String id){this.id=id;}
}
