package org.helico.scriptorium.domain;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "audio_file")
public class AudioFile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entry_id", nullable = false)
    private Entry entry;

    @Column(nullable = false, length = 512)
    private String filename;

    @Column(name = "commons_url", length = 1024)
    private String commonsUrl;

    @Column(name = "data", columnDefinition = "bytea")
    private byte[] data;

    @Column(name = "lang_hint", length = 10)
    private String langHint;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    public Long getId() { return id; }
    public Entry getEntry() { return entry; }
    public String getFilename() { return filename; }
    public String getCommonsUrl() { return commonsUrl; }
    public byte[] getData() { return data; }
    public String getLangHint() { return langHint; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
