package org.helico.scriptorium.domain;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "entry")
public class Entry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 512)
    private String lemma;

    @Column(name = "src_lang", nullable = false, length = 10)
    private String srcLang;

    @Column(length = 64)
    private String pos;

    @Column(length = 512)
    private String ipa;

    @Column(columnDefinition = "TEXT")
    private String etymology;

    @Column(name = "dump_src", nullable = false, length = 64)
    private String dumpSrc;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @OneToMany(mappedBy = "entry", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Definition> definitions = new ArrayList<>();

    @OneToMany(mappedBy = "entry", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Translation> translations = new ArrayList<>();

    @OneToMany(mappedBy = "entry", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<AudioFile> audioFiles = new ArrayList<>();

    public Long getId() { return id; }
    public String getLemma() { return lemma; }
    public String getSrcLang() { return srcLang; }
    public String getPos() { return pos; }
    public String getIpa() { return ipa; }
    public String getEtymology() { return etymology; }
    public String getDumpSrc() { return dumpSrc; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public List<Definition> getDefinitions() { return definitions; }
    public List<Translation> getTranslations() { return translations; }
    public List<AudioFile> getAudioFiles() { return audioFiles; }
}
