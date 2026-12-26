package com.usco.parqueaderos_api.common.config;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.ser.std.ToStringSerializer;
import java.sql.Date;

@Configuration
public class JacksonConfig {

    /** Las columnas DATE de las consultas nativas salen como "yyyy-MM-dd", no como instante. */
    @Bean
    JsonMapperBuilderCustomizer sqlDateAsIsoDay() {
        return builder -> builder.addModule(
                new SimpleModule().addSerializer(Date.class, ToStringSerializer.instance));
    }
}
