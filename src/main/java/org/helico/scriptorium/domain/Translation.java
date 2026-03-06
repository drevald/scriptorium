package org.helico.scriptorium.domain;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "translation")
public class Translation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entry_id", nullable = false)
    private Entry entry;

    @Column(name = "dest_lang", nullable = false, length = 10)
    private String destLang;

    @Column(nullable = false, length = 512)
    private String word;

    @Column(length = 512)
    private String romanized;

    @Column(name = "sense_ref", length = 16)
    private String senseRef;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    public Long getId() { return id; }
    public Entry getEntry() { return entry; }
    public String getDestLang() { return destLang; }
    public String getWord() { return word; }
    public String getRomanized() { return romanized; }
    public String getSenseRef() { return senseRef; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
