package com.hr.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Gson 单例。JDK 17 的模块封装不允许 Gson 反射 java.time 类型，所以显式注册适配器。
 * 默认开启 HTML 安全转义（&lt; &gt; &amp; = ' 会转成 \\uXXXX），可以直接内嵌进页面的 script 标签。
 */
public final class JsonUtil {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(LocalDate.class, adapter(LocalDate::toString, LocalDate::parse))
            .registerTypeAdapter(LocalDateTime.class,
                    adapter(DATE_TIME::format, s -> LocalDateTime.parse(s, DATE_TIME)))
            .registerTypeAdapter(YearMonth.class, adapter(YearMonth::toString, YearMonth::parse))
            .create();

    private JsonUtil() {
    }

    public static Gson gson() {
        return GSON;
    }

    public static String toJson(Object o) {
        return GSON.toJson(o);
    }

    public static <T> T fromJson(String json, Class<T> type) {
        return GSON.fromJson(json, type);
    }

    /** 统一成功响应：{"ok": true, "data": …}。 */
    public static String ok(Object data) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", true);
        m.put("data", data);
        return GSON.toJson(m);
    }

    /** 统一失败响应：{"ok": false, "msg": "…"}。 */
    public static String fail(String msg) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", false);
        m.put("msg", msg);
        return GSON.toJson(m);
    }

    private static <T> TypeAdapter<T> adapter(Function<T, String> writer, Function<String, T> reader) {
        return new TypeAdapter<T>() {
            @Override
            public void write(JsonWriter out, T value) throws IOException {
                if (value == null) {
                    out.nullValue();
                } else {
                    out.value(writer.apply(value));
                }
            }

            @Override
            public T read(JsonReader in) throws IOException {
                if (in.peek() == JsonToken.NULL) {
                    in.nextNull();
                    return null;
                }
                return reader.apply(in.nextString());
            }
        }.nullSafe();
    }
}
