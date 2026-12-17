package com.vacances.webui.config;

import com.vacances.webui.controller.PorteeInterceptor;
import com.vacances.webui.security.AuthInterceptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import org.springframework.http.CacheControl;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final Path dossierPhotos;
    // ObjectProvider : évite une dépendance circulaire (l'intercepteur utilise le RestClient défini ici)
    private final ObjectProvider<PorteeInterceptor> porteeInterceptor;

    public WebConfig(@Value("${app.uploads-dir}") String dossier, ObjectProvider<PorteeInterceptor> porteeInterceptor) {
        this.dossierPhotos = Paths.get(dossier).toAbsolutePath().normalize();
        this.porteeInterceptor = porteeInterceptor;
    }

    @Bean
    public RestClient gatewayRestClient(@Value("${gateway.url}") String url) {
        return RestClient.builder().baseUrl(url).build();
    }

    @Bean
    public Path dossierPhotos() {
        return dossierPhotos;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AuthInterceptor())
                .excludePathPatterns("/css/**", "/js/**", "/favicon.ico", "/error");
        registry.addInterceptor(porteeInterceptor.getObject())
                .addPathPatterns("/gestion/**", "/reservations/**", "/sejours/**")
                .excludePathPatterns("/css/**", "/js/**");
    }

    /** Les photos envoyées depuis l'appareil sont servies sous /uploads/... */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(dossierPhotos.toUri().toString())
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(7)));
    }
}
