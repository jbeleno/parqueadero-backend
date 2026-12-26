package com.usco.parqueaderos_api.common.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/** Las cachés viven en memoria del proceso: valen con una sola instancia de la API. */
@Configuration
@EnableCaching
public class CacheConfig {
}
