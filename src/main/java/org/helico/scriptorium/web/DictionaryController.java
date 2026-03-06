package org.helico.scriptorium.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.helico.scriptorium.service.AudioFetchService;
import org.helico.scriptorium.service.DictionaryService;
import org.helico.scriptorium.service.TranslationService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class DictionaryController {

    private final TranslationService translationService;
    private final DictionaryService  dictionaryService;
    private final AudioFetchService  audioFetchService;

    public DictionaryController(TranslationService translationService,
                                DictionaryService dictionaryService,
                                AudioFetchService audioFetchService) {
        this.translationService = translationService;
        this.dictionaryService  = dictionaryService;
        this.audioFetchService  = audioFetchService;
    }

    // -----------------------------------------------------------------------
    // Translation endpoints
    // -----------------------------------------------------------------------

    @Tag(name = "Translation")
    @Operation(summary = "Translate a word", description = "Returns translations and definitions for a word from one language to another.")
    @ApiResponse(responseCode = "200", description = "Translation found")
    @ApiResponse(responseCode = "404", description = "Word not found")
    @GetMapping("/translate/{srcLang}/{word}/{destLang}")
    public ResponseEntity<TranslationService.TranslateResult> translate(
        @Parameter(description = "Source language code (e.g. French, Spanish)") @PathVariable String srcLang,
        @Parameter(description = "Word to translate") @PathVariable String word,
        @Parameter(description = "Target language code (e.g. English, German)") @PathVariable String destLang
    ) {
        TranslationService.TranslateResult result = translationService.translate(srcLang, word, destLang);
        if (result == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(result);
    }

    @Tag(name = "Translation")
    @Operation(summary = "Translate a word (plain text)", description = "Returns only the first translated word as plain text.")
    @ApiResponse(responseCode = "200", description = "Translation found")
    @ApiResponse(responseCode = "404", description = "Word not found")
    @GetMapping(value = "/translate/{srcLang}/{word}/{destLang}/plain",
                produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> translatePlain(
        @Parameter(description = "Source language code") @PathVariable String srcLang,
        @Parameter(description = "Word to translate") @PathVariable String word,
        @Parameter(description = "Target language code") @PathVariable String destLang
    ) {
        String plain = translationService.translatePlain(srcLang, word, destLang);
        if (plain == null || plain.isBlank()) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(plain);
    }

    // -----------------------------------------------------------------------
    // Entry endpoints
    // -----------------------------------------------------------------------

    @Tag(name = "Dictionary")
    @Operation(summary = "Get dictionary entry", description = "Returns a full entry including definitions, IPA, etymology, translations, and audio.")
    @ApiResponse(responseCode = "200", description = "Entry found")
    @ApiResponse(responseCode = "404", description = "Entry not found")
    @GetMapping("/entries/{srcLang}/{word}")
    public ResponseEntity<DictionaryService.EntryResult> getEntry(
        @Parameter(description = "Source language code") @PathVariable String srcLang,
        @Parameter(description = "Word to look up") @PathVariable String word
    ) {
        DictionaryService.EntryResult entry = dictionaryService.getEntry(srcLang, word);
        if (entry == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(entry);
    }

    @Tag(name = "Dictionary")
    @Operation(summary = "Get audio files for a word", description = "Returns a list of audio file references for the given word.")
    @ApiResponse(responseCode = "200", description = "Audio files found")
    @ApiResponse(responseCode = "404", description = "No audio found")
    @GetMapping("/entries/{srcLang}/{word}/audio")
    public ResponseEntity<List<DictionaryService.AudioResult>> getEntryAudio(
        @Parameter(description = "Source language code") @PathVariable String srcLang,
        @Parameter(description = "Word to look up") @PathVariable String word
    ) {
        List<DictionaryService.AudioResult> audio = dictionaryService.getAudio(srcLang, word);
        if (audio.isEmpty()) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(audio);
    }

    // -----------------------------------------------------------------------
    // Audio serving — lazy fetch from Wikimedia Commons on first request
    // -----------------------------------------------------------------------

    @Tag(name = "Audio")
    @Operation(summary = "Serve audio file", description = "Streams an audio file (OGG). Fetches from Wikimedia Commons on first request and caches locally.")
    @ApiResponse(responseCode = "200", description = "Audio stream")
    @ApiResponse(responseCode = "404", description = "File not found")
    @GetMapping("/audio/{filename:.+}")
    public ResponseEntity<byte[]> serveAudio(
        @Parameter(description = "Audio filename (e.g. Fr-bonjour.ogg)") @PathVariable String filename
    ) {
        byte[] data = audioFetchService.getOrFetch(filename);
        if (data == null) return ResponseEntity.notFound().build();

        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType("audio/ogg"))
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
            .header(HttpHeaders.CACHE_CONTROL, "public, max-age=31536000")
            .body(data);
    }

    // -----------------------------------------------------------------------
    // Meta endpoints
    // -----------------------------------------------------------------------

    @Tag(name = "Meta")
    @Operation(summary = "List available languages", description = "Returns all source languages with their entry counts.")
    @GetMapping("/langs")
    public ResponseEntity<List<DictionaryService.LangCount>> getLangs() {
        return ResponseEntity.ok(dictionaryService.getLangs());
    }

    @Tag(name = "Meta")
    @Operation(summary = "Health check", description = "Returns API status and database entry/language counts.")
    @GetMapping("/health")
    public ResponseEntity<DictionaryService.HealthResult> getHealth() {
        return ResponseEntity.ok(dictionaryService.getHealth());
    }
}
