package org.helico.scriptorium.web;

import org.helico.scriptorium.service.AudioFetchService;
import org.helico.scriptorium.service.DictionaryService;
import org.helico.scriptorium.service.TranslationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DictionaryController.class)
class DictionaryControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockBean TranslationService translationService;
    @MockBean DictionaryService  dictionaryService;
    @MockBean AudioFetchService  audioFetchService;

    @Test
    void translateReturns200WhenFound() throws Exception {
        var item   = new TranslationService.TranslationItem("heart", null, null, "noun");
        var result = new TranslationService.TranslateResult("hjarta", "is", "en",
                         List.of(item), List.of());
        when(translationService.translate("is", "hjarta", "en")).thenReturn(result);

        mockMvc.perform(get("/api/v1/translate/is/hjarta/en"))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.word").value("hjarta"))
               .andExpect(jsonPath("$.destLang").value("en"))
               .andExpect(jsonPath("$.translations[0].word").value("heart"));
    }

    @Test
    void translateReturns404WhenNotFound() throws Exception {
        when(translationService.translate("is", "xyz", "en")).thenReturn(null);

        mockMvc.perform(get("/api/v1/translate/is/xyz/en"))
               .andExpect(status().isNotFound());
    }

    @Test
    void translatePlainReturnsText() throws Exception {
        when(translationService.translatePlain("is", "hjarta", "en")).thenReturn("heart");

        mockMvc.perform(get("/api/v1/translate/is/hjarta/en/plain"))
               .andExpect(status().isOk())
               .andExpect(content().string("heart"));
    }

    @Test
    void audioServes200WhenCached() throws Exception {
        when(audioFetchService.getOrFetch("Is-hundur.oga"))
            .thenReturn(new byte[]{0x4f, 0x67, 0x67, 0x53}); // OGG magic bytes

        mockMvc.perform(get("/api/v1/audio/Is-hundur.oga"))
               .andExpect(status().isOk())
               .andExpect(header().string("Content-Type", "audio/ogg"));
    }

    @Test
    void audioReturns404WhenUnknown() throws Exception {
        when(audioFetchService.getOrFetch("unknown.oga")).thenReturn(null);

        mockMvc.perform(get("/api/v1/audio/unknown.oga"))
               .andExpect(status().isNotFound());
    }

    @Test
    void healthReturnsUp() throws Exception {
        when(dictionaryService.getHealth())
            .thenReturn(new DictionaryService.HealthResult("UP", 80000L, 4L));

        mockMvc.perform(get("/api/v1/health"))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.status").value("UP"))
               .andExpect(jsonPath("$.entryCount").value(80000));
    }

    @Test
    void langsReturnsListOfLanguages() throws Exception {
        when(dictionaryService.getLangs())
            .thenReturn(List.of(
                new DictionaryService.LangCount("is", 80000L),
                new DictionaryService.LangCount("en", 500000L)
            ));

        mockMvc.perform(get("/api/v1/langs"))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[0].lang").value("is"))
               .andExpect(jsonPath("$[0].count").value(80000));
    }
}
