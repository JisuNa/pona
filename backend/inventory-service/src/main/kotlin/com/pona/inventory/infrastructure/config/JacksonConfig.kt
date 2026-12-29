package com.pona.inventory.infrastructure.config

import com.fasterxml.jackson.annotation.Nulls
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import tools.jackson.databind.DeserializationFeature
import tools.jackson.databind.MapperFeature
import tools.jackson.databind.cfg.CoercionAction
import tools.jackson.databind.cfg.CoercionInputShape
import tools.jackson.databind.cfg.EnumFeature
import tools.jackson.databind.type.LogicalType

@Configuration
class JacksonConfig {
    @Bean
    fun strictInputCustomizer(): JsonMapperBuilderCustomizer = JsonMapperBuilderCustomizer { builder ->
        builder.changeDefaultNullHandling { it.withContentNulls(Nulls.FAIL) }
        builder.disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
        builder.withCoercionConfig(LogicalType.Textual) { config ->
            listOf(CoercionInputShape.Integer, CoercionInputShape.Float, CoercionInputShape.Boolean)
                .forEach { config.setCoercion(it, CoercionAction.Fail) }
        }
        builder.disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
        builder.enable(EnumFeature.FAIL_ON_NUMBERS_FOR_ENUMS)
    }
}
