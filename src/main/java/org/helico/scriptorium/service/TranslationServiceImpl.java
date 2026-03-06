package org.helico.scriptorium.service;

import org.helico.scriptorium.dao.DefinitionDao;
import org.helico.scriptorium.dao.EntryDao;
import org.helico.scriptorium.dao.TranslationDao;
import org.helico.scriptorium.domain.Entry;
import org.helico.scriptorium.domain.Translation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TranslationServiceImpl implements TranslationService {

    private final TranslationDao translationDao;
    private final EntryDao       entryDao;
    private final DefinitionDao  definitionDao;

    public TranslationServiceImpl(TranslationDao translationDao,
                                  EntryDao entryDao,
                                  DefinitionDao definitionDao) {
        this.translationDao = translationDao;
        this.entryDao       = entryDao;
        this.definitionDao  = definitionDao;
    }

    @Override
    public TranslateResult translate(String srcLang, String word, String destLang) {
        List<Translation> translations = translationDao.findTranslations(word, srcLang, destLang);
        if (translations.isEmpty()) return null;

        Entry entry = translations.get(0).getEntry();

        List<TranslationItem> items = translations.stream()
            .map(t -> new TranslationItem(t.getWord(), t.getSenseRef(),
                                          t.getRomanized(), entry.getPos()))
            .toList();

        List<DefinitionItem> defs = definitionDao.findByEntryIdOrderBySenseNum(entry.getId())
            .stream()
            .map(d -> new DefinitionItem(d.getSenseNum(), d.getGloss(), d.getExample()))
            .toList();

        return new TranslateResult(word, srcLang, destLang, items, defs);
    }

    @Override
    public String translatePlain(String srcLang, String word, String destLang) {
        List<Translation> translations = translationDao.findTranslations(word, srcLang, destLang);
        return translations.isEmpty() ? "" : translations.get(0).getWord();
    }
}
