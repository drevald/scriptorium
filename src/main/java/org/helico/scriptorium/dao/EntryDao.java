package org.helico.scriptorium.dao;

import org.helico.scriptorium.domain.Entry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EntryDao extends JpaRepository<Entry, Long> {

    @Query("SELECT e FROM Entry e WHERE LOWER(e.lemma) = LOWER(:lemma) AND e.srcLang = :srcLang")
    List<Entry> findByLemmaAndSrcLang(@Param("lemma") String lemma, @Param("srcLang") String srcLang);

    @Query("SELECT e.srcLang, COUNT(e) FROM Entry e GROUP BY e.srcLang ORDER BY COUNT(e) DESC")
    List<Object[]> countBySrcLang();

    @Query("SELECT COUNT(e) FROM Entry e")
    long countAll();
}
