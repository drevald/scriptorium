package org.helico.scriptorium.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "definition")
public class Definition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entry_id", nullable = false)
    private Entry entry;

    @Column(name = "sense_num", length = 16)
    private String senseNum;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String gloss;

    @Column(columnDefinition = "TEXT")
    private String example;

    public Long getId() { return id; }
    public Entry getEntry() { return entry; }
    public String getSenseNum() { return senseNum; }
    public String getGloss() { return gloss; }
    public String getExample() { return example; }
}
