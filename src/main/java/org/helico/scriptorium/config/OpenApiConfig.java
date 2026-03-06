package org.helico.scriptorium.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
    info = @Info(
        title       = "Scriptorium API",
        version     = "1.0",
        description = "Multilingual dictionary and translation API powered by Wiktionary data."
    )
)
public class OpenApiConfig {}
