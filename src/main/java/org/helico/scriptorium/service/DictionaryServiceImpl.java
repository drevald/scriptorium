package org.helico.scriptorium.service;

import org.helico.scriptorium.dao.AudioFileDao;
import org.helico.scriptorium.dao.DefinitionDao;
import org.helico.scriptorium.dao.EntryDao;
import org.helico.scriptorium.dao.TranslationDao;
import org.helico.scriptorium.domain.AudioFile;
import org.helico.scriptorium.domain.Definition;
import org.helico.scriptorium.domain.Entry;
import org.helico.scriptorium.domain.Translation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class DictionaryServiceImpl implements DictionaryService {

    private final EntryDao      entryDao;
    private final DefinitionDao definitionDao;
    private final TranslationDao translationDao;
    private final AudioFileDao  audioFileDao;

    public DictionaryServiceImpl(EntryDao entryDao, DefinitionDao definitionDao,
                                 TranslationDao translationDao, AudioFileDao audioFileDao) {
        this.entryDao       = entryDao;
        this.definitionDao  = definitionDao;
        this.translationDao = translationDao;
        this.audioFileDao   = audioFileDao;
    }

    @Override
    public EntryResult getEntry(String srcLang, String word) {
        List<Entry> entries = entryDao.findByLemmaAndSrcLang(word, srcLang);
        if (entries.isEmpty()) return null;

        Entry e = entries.get(0);

        List<DefinitionResult> defs = definitionDao.findByEntryIdOrderBySenseNum(e.getId())
            .stream()
            .map(d -> new DefinitionResult(d.getSenseNum(), d.getGloss(), d.getExample()))
            .toList();

        List<TranslationResult> trans = translationDao.findByEntryId(e.getId())
            .stream()
            .map(t -> new TranslationResult(t.getWord(), t.getDestLang(), t.getSenseRef(),
                                            t.getRomanized(), e.getPos()))
            .toList();

        List<AudioResult> audio = audioFileDao.findByEntryId(e.getId())
            .stream()
            .map(a -> new AudioResult(a.getFilename(), a.getCommonsUrl(), a.getData() != null))
            .toList();

        return new EntryResult(e.getLemma(), e.getSrcLang(), e.getPos(),
                               e.getIpa(), e.getEtymology(), defs, trans, audio);
    }

    @Override
    public List<AudioResult> getAudio(String srcLang, String word) {
        List<Entry> entries = entryDao.findByLemmaAndSrcLang(word, srcLang);
        if (entries.isEmpty()) return List.of();

        return audioFileDao.findByEntryId(entries.get(0).getId())
            .stream()
            .map(a -> new AudioResult(a.getFilename(), a.getCommonsUrl(), a.getData() != null))
            .toList();
    }

    @Override
    public List<LangCount> getLangs() {
        return entryDao.countBySrcLang()
            .stream()
            .map(row -> new LangCount((String) row[0], (Long) row[1]))
            .toList();
    }

    @Override
    public HealthResult getHealth() {
        long entryCount = entryDao.countAll();
        long langCount  = entryDao.countBySrcLang().size();
        return new HealthResult("UP", entryCount, langCount);
    }
}
