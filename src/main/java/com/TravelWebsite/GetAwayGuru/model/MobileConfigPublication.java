package com.TravelWebsite.GetAwayGuru.model;
import com.TravelWebsite.GetAwayGuru.dto.MobileDtos.MobileConfig;
import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
/** Immutable published snapshot. Exactly one row is active; history enables rollback. */
@Entity
@Table(name="mobile_config_publications",uniqueConstraints=@UniqueConstraint(name="uk_mobile_config_version",columnNames="config_version"),indexes=@Index(name="idx_mobile_config_active",columnList="active"))
public class MobileConfigPublication {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(name="config_version",nullable=false) public int configVersion;
    @Column(nullable=false,length=40) public String themeId;
    @JdbcTypeCode(SqlTypes.JSON) @Column(nullable=false) public MobileConfig payload;
    @Column(nullable=false) public boolean active;
    @Column(nullable=false,length=64) public String publishedBy;
    @Column(nullable=false) public Instant publishedAt=Instant.now();
}
