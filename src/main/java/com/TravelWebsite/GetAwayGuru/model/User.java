package com.TravelWebsite.GetAwayGuru.model;
import jakarta.persistence.*;
@Entity
@Table(name="app_users", uniqueConstraints=@UniqueConstraint(columnNames="username"))
public class User {
    public enum Role { USER, ADMIN }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false,length=64) public String username;
    @Column(nullable=false,length=100) public String passwordHash;
    @Column(nullable=false,length=254) public String email;
    @Column(length=20) public String phoneNumber;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) public Role role;
    protected User() {}
    public User(String username,String passwordHash,String email,String phoneNumber,Role role) {
        this.username=username; this.passwordHash=passwordHash; this.email=email; this.phoneNumber=phoneNumber; this.role=role;
    }
}
