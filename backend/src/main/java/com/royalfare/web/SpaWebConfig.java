package com.royalfare.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Serves the built Angular app (like the original Express static folder). Unknown non-API paths fall back to
 * index.html so deep links such as /menu.html or /pay-mobile.html?orderId=... open the right Angular route.
 */
@Configuration
public class SpaWebConfig implements WebMvcConfigurer {
    private final Path root;

    public SpaWebConfig(@Value("${app.frontend-dir}") String dir) {
        this.root = Paths.get(dir).toAbsolutePath().normalize();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        if (!Files.isDirectory(root)) return;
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
