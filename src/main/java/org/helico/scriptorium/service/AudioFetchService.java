package org.helico.scriptorium.service;

import org.helico.scriptorium.dao.AudioFileDao;
import org.helico.scriptorium.domain.AudioFile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Lazy audio cache: serves from DB if already fetched, otherwise pulls from
 * Wikimedia Commons, stores the bytes, and returns them.
 */
@Service
public class AudioFetchService {

    private static final String COMMONS_BASE =
        "https://upload.wikimedia.org/wikipedia/commons";

    private final AudioFileDao audioFileDao;

    public AudioFetchService(AudioFileDao audioFileDao) {
        this.audioFileDao = audioFileDao;
    }

    /**
     * Returns audio bytes for the given filename, fetching from Commons on first call.
     * Returns null if the file is unknown or the fetch fails.
     */
    public byte[] getOrFetch(String filename) {
        Optional<AudioFile> opt = audioFileDao.findFirstByFilename(filename);
        if (opt.isEmpty()) return null;

        AudioFile af = opt.get();
        if (af.getData() != null) return af.getData();

        String url = af.getCommonsUrl() != null ? af.getCommonsUrl() : commonsUrl(filename);
        byte[] data = fetchBytes(url);
        if (data == null) return null;

        store(af.getId(), url, data);
        return data;
    }

    @Transactional
    protected void store(Long id, String url, byte[] data) {
        audioFileDao.updateData(id, url, data);
    }

    private byte[] fetchBytes(String url) {
        try {
            java.net.URL u = new java.net.URL(url);
            try (var in = u.openStream()) {
                return in.readAllBytes();
            }
        } catch (Exception e) {
            return null;
        }
    }

    public static String commonsUrl(String filename) {
        String n = filename.replace(" ", "_");
        if (!n.isEmpty()) n = Character.toUpperCase(n.charAt(0)) + n.substring(1);
        String md5 = DigestUtils.md5DigestAsHex(n.getBytes(StandardCharsets.UTF_8));
        String enc = UriUtils.encodePath(n, StandardCharsets.UTF_8);
        return COMMONS_BASE + "/" + md5.charAt(0) + "/" + md5.substring(0, 2) + "/" + enc;
    }
}
