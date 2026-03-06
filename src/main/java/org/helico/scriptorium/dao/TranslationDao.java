package org.helico.scriptorium.dao;

import org.helico.scriptorium.domain.Translation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TranslationDao extends JpaRepository<Translation, Long> {

    @Query("""
        SELECT t FROM Translation t
        JOIN t.entry e
        WHERE LOWER(e.lemma) = LOWER(:word)
          AND e.srcLang       = :srcLang
          AND t.destLang      = :destLang
        ORDER BY e.id
        LIMIT 50
        """)
    List<Translation> findTranslations(
        @Param("word")     String word,
        @Param("srcLang")  String srcLang,
        @Param("destLang") String destLang
    );

    List<Translation> findByEntryId(Long entryId);
}
