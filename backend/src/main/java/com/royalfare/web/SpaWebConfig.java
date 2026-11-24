package com.royalfare.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Serves the built Angular app (like the original Express static folder).
 * Resolves static directory dynamically whether launched from repo root or backend/.
 * Unknown non-API paths fall back to index.html so deep links work seamlessly.
 */
@Configuration
public class SpaWebConfig implements WebMvcConfigurer {
    private static final Logger log = LoggerFactory.getLogger(SpaWebConfig.class);
    private final Path root;

    public SpaWebConfig(@Value("${app.frontend-dir:../frontend/dist/frontend/browser}") String dir) {
        Path direct = Paths.get(dir).toAbsolutePath().normalize();
        if (Files.isDirectory(direct)) {
            this.root = direct;
        } else {
            Path fromRoot = Paths.get("frontend/dist/frontend/browser").toAbsolutePath().normalize();
            Path fromBackend = Paths.get("../frontend/dist/frontend/browser").toAbsolutePath().normalize();
            Path appPublic = Paths.get("/app/public").toAbsolutePath().normalize();
            if (Files.isDirectory(fromRoot)) {
                this.root = fromRoot;
            } else if (Files.isDirectory(fromBackend)) {
                this.root = fromBackend;
            } else if (Files.isDirectory(appPublic)) {
                this.root = appPublic;
            } else {
                this.root = direct;
            }
        }
        log.info("Serving Angular frontend from: {}", this.root);
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        // Forward root / directly to index.html
        registry.addViewController("/").setViewName("forward:/index.html");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        if (!Files.isDirectory(root)) {
            log.warn("Frontend directory does not exist or is not a directory: {}", root);
            return;
        }
        registry.addResourceHandler("/**")
            .addResourceLocations(root.toUri().toString())
            .resourceChain(true)
            .addResolver(new PathResourceResolver() {
                @Override
                protected Resource getResource(String resourcePath, Resource location) throws IOException {
                    Resource requested = location.createRelative(resourcePath);
                    if (requested.exists() && requested.isReadable() && !resourcePath.isEmpty()) return requested;
                    if (resourcePath.startsWith("api/")) return null;
                    return location.createRelative("index.html");
                }
            });
    }
}
