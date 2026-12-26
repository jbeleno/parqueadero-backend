package com.usco.parqueaderos_api.common.config;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.jdk.NumberDeserializers;
import tools.jackson.databind.deser.std.StdScalarDeserializer;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.sql.Date;

@Configuration
public class JacksonConfig {

    /** Las columnas DATE de las consultas nativas salen como "yyyy-MM-dd", no como instante. */
    @Bean
    JsonMapperBuilderCustomizer numerosYFechas() {
        return builder -> builder.addModule(new SimpleModule()
                .addSerializer(Date.class, ToStringSerializer.instance)
                .addDeserializer(Double.class, new Finito()));
    }

    /** Jackson lee "NaN" y 1e999 como números, y un saldo que los suma deja de tener valor. */
    private static final class Finito extends StdScalarDeserializer<Double> {

        private static final NumberDeserializers.DoubleDeserializer LECTOR =
                new NumberDeserializers.DoubleDeserializer(Double.class, null);

        private Finito() {
            super(Double.class);
        }

        @Override
        public Double deserialize(JsonParser json, DeserializationContext contexto) {
            Double numero = LECTOR.deserialize(json, contexto);
            if (numero == null || Double.isFinite(numero)) return numero;
            return (Double) contexto.handleWeirdNumberValue(Double.class, numero, "tiene que ser finito");
        }
    }
}
