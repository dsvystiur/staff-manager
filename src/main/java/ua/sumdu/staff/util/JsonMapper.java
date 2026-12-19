package ua.sumdu.staff.util;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.json.JsonMapper.Builder;
import com.fasterxml.jackson.databind.module.SimpleModule;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

public final class JsonMapper {
    private static final ObjectMapper MAPPER = create();

    private JsonMapper() {
    }

    public static ObjectMapper get() {
        return MAPPER;
    }

    private static ObjectMapper create() {
        SimpleModule dates = new SimpleModule("iso-dates");
        dates.addSerializer(LocalDate.class, new ToStringSerializer<>());
        dates.addSerializer(LocalDateTime.class, new ToStringSerializer<>());
        dates.addDeserializer(LocalDate.class, new JsonDeserializer<>() {
            @Override
            public LocalDate deserialize(JsonParser p, DeserializationContext ctx) throws IOException {
                try {
                    return LocalDate.parse(p.getValueAsString());
                } catch (DateTimeParseException e) {
                    throw ctx.weirdStringException(p.getText(), LocalDate.class, "очікується формат РРРР-ММ-ДД");
                }
            }
        });
        dates.addDeserializer(LocalDateTime.class, new JsonDeserializer<>() {
            @Override
            public LocalDateTime deserialize(JsonParser p, DeserializationContext ctx) throws IOException {
                return LocalDateTime.parse(p.getValueAsString());
            }
        });

        Builder b = com.fasterxml.jackson.databind.json.JsonMapper.builder()
                .addModule(dates)
                .enable(SerializationFeature.INDENT_OUTPUT)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .configure(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY, false);
        ObjectMapper mapper = b.build();

        mapper.addMixIn(ua.sumdu.staff.model.Employee.class, EmployeeMixIn.class);
        return mapper;
    }

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(value = {"fullName"}, allowGetters = false)
    private abstract static class EmployeeMixIn {
    }

    private static final class ToStringSerializer<T> extends JsonSerializer<T> {
        @Override
        public void serialize(T value, JsonGenerator gen, SerializerProvider sp) throws IOException {
            gen.writeString(value.toString());
        }
    }
}
