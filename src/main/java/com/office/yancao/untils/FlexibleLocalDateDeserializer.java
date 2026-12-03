package com.office.yancao.untils;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;
import java.time.LocalDate;

/**
 * 兼容旧版 APP 的 1999-01-02、19990102、1999012 等日期格式。
 */
public class FlexibleLocalDateDeserializer extends JsonDeserializer<LocalDate> {

    @Override
    public LocalDate deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        String value = parser.getText();
        if (value == null || value.trim().isEmpty() || "-".equals(value.trim())) {
            return null;
        }

        String normalized = value.trim().replace("/", "-").replace(".", "-");
        try {
            if (normalized.matches("\\d{8}")) {
                return LocalDate.of(
                        Integer.parseInt(normalized.substring(0, 4)),
                        Integer.parseInt(normalized.substring(4, 6)),
                        Integer.parseInt(normalized.substring(6, 8))
                );
            }
            if (normalized.matches("\\d{7}")) {
                return LocalDate.of(
                        Integer.parseInt(normalized.substring(0, 4)),
                        Integer.parseInt(normalized.substring(4, 6)),
                        Integer.parseInt(normalized.substring(6, 7))
                );
            }
            String[] parts = normalized.split("-");
            if (parts.length == 3) {
                return LocalDate.of(
                        Integer.parseInt(parts[0]),
                        Integer.parseInt(parts[1]),
                        Integer.parseInt(parts[2])
                );
            }
        } catch (RuntimeException ignored) {
            // 交给统一异常处理返回参数错误。
        }

        return (LocalDate) context.handleWeirdStringValue(
                LocalDate.class,
                value,
                "生日格式必须为 yyyy-MM-dd"
        );
    }
}
