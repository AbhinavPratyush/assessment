package com.assessment.platform.report;

import com.assessment.platform.config.BrandingProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

@Component
public class BrandingAssetLoader {

    private static final Logger log = LoggerFactory.getLogger(BrandingAssetLoader.class);

    private final ResourceLoader resourceLoader;
    private final BrandingProperties brandingProperties;

    public BrandingAssetLoader() {
        this(new DefaultResourceLoader(), new BrandingProperties());
    }

    public BrandingAssetLoader(ResourceLoader resourceLoader, BrandingProperties brandingProperties) {
        this.resourceLoader = resourceLoader;
        this.brandingProperties = brandingProperties;
    }

    public Optional<byte[]> loadLogo() {
        return loadBytes(brandingProperties.getLogo());
    }

    public Optional<byte[]> loadLogoSmall() {
        return loadBytes(brandingProperties.getLogoSmall());
    }

    public Optional<byte[]> loadWatermark() {
        return loadBytes(brandingProperties.getWatermark());
    }

    public Optional<byte[]> loadBytes(String location) {
        if (location == null || location.isBlank()) {
            return Optional.empty();
        }
        String trimmed = location.trim();
        try {
            if (!trimmed.contains(":")) {
                Path p = Path.of(trimmed);
                if (Files.isRegularFile(p)) {
                    return Optional.of(Files.readAllBytes(p));
                }
            }
            Resource resource = resourceLoader.getResource(trimmed);
            if (!resource.exists()) {
                log.warn("Branding asset not found (skipping): {}", trimmed);
                return Optional.empty();
            }
            try (InputStream is = resource.getInputStream()) {
                return Optional.of(is.readAllBytes());
            }
        } catch (IOException e) {
            log.warn("Failed to read branding asset (skipping) {}: {}", trimmed, e.getMessage());
            return Optional.empty();
        }
    }
}

