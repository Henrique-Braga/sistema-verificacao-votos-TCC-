package br.ufu.conselhos.votos.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Libera o acesso do front-end Angular (rodando em localhost:4200 durante o
 * desenvolvimento) a API REST deste backend (localhost:8080). Como o sistema
 * roda inteiramente na maquina local da secretaria, nao ha necessidade de
 * liberar outras origens.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
            .allowedOrigins("http://localhost:4200")
            .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
            .allowedHeaders("*");
    }
}
