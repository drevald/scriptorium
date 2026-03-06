package org.helico.scriptorium.service;

import java.util.List;

public interface TranslationService {

    /** Translate word from srcLang to destLang. */
    TranslateResult translate(String srcLang, String word, String destLang);

    /** First translated word only (for /plain endpoint). */
    String translatePlain(String srcLang, String word, String destLang);

    // DTO records -------------------------------------------------------

    record TranslateResult(
        String word,
        String srcLang,
        String destLang,
        List<TranslationItem> translations,
        List<DefinitionItem> definitions
    ) {}

    record TranslationItem(String word, String senseRef, String romanized, String pos) {}

    record DefinitionItem(String senseNum, String gloss, String example) {}
}
