package com.example.events.config;

import com.example.events.service.UploadStorageService;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class UploadWebConfig implements WebMvcConfigurer {
    private final UploadStorageService storage;
    public UploadWebConfig(UploadStorageService storage){this.storage=storage;}
    @Override public void addResourceHandlers(ResourceHandlerRegistry registry){registry.addResourceHandler("/uploads/**").addResourceLocations(storage.root().toUri().toString());}
}
