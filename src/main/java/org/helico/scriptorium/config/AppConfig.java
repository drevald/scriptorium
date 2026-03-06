package org.helico.scriptorium.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    @Value("${scriptorium.audio.dir:./audio}")
    private String audioDir;

    public String getAudioDir() {
        return audioDir;
    }
}
