package org.helico.scriptorium.service;

import java.util.List;
import java.util.Map;

public interface DictionaryService {

    /** Full entry: definitions, all translations, IPA, etymology, audio refs. */
    EntryResult getEntry(String srcLang, String word);

    /** Audio files for a word. */
    List<AudioResult> getAudio(String srcLang, String word);

    /** Available source languages with entry counts. */
    List<LangCount> getLangs();

    /** Health snapshot. */
    HealthResult getHealth();

    // DTO records -------------------------------------------------------

    record EntryResult(
        String word,
        String srcLang,
        String pos,
        String ipa,
        String etymology,
        List<DefinitionResult> definitions,
        List<TranslationResult> translations,
        List<AudioResult> audio
    ) {}

    record DefinitionResult(String senseNum, String gloss, String example) {}

    record TranslationResult(String word, String destLang, String senseRef, String romanized, String pos) {}

    record AudioResult(String filename, String commonsUrl, boolean cached) {}

    record LangCount(String lang, long count) {}

    record HealthResult(String status, long entryCount, long langCount) {}
}
