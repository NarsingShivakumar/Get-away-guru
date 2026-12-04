package com.TravelWebsite.GetAwayGuru.model;
import com.TravelWebsite.GetAwayGuru.dto.MobileDtos.DraftPayload;
import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
/** The single editable draft (id = 1). Locked during publish so publications are serialized. */
@Entity @Table(name="mobile_config_draft")
public class MobileConfigDraft {
    public static final long ID=1L;
    @Id public Long id=ID;
    @Column(nullable=false,length=40) public String activeThemeId;
    @JdbcTypeCode(SqlTypes.JSON) @Column(nullable=false) public DraftPayload payload;
    @Column(nullable=false,length=64) public String updatedBy;
    @Column(nullable=false) public Instant updatedAt=Instant.now();
    @Version public long version;
}
