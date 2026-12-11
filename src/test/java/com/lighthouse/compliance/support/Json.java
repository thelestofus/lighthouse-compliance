package com.lighthouse.compliance.support;

import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.Option;
import java.math.BigDecimal;
import java.util.List;

public final class Json {

    private static final Configuration LENIENT = Configuration.defaultConfiguration().addOptions(Option.SUPPRESS_EXCEPTIONS);

    private final DocumentContext context;

    private Json(DocumentContext context) {
        this.context = context;
    }

    public static Json of(String body) {
        return new Json(JsonPath.using(LENIENT).parse(body));
    }

    public String text(String path) {
        Object value = context.read(path);
        return value == null ? null : String.valueOf(value);
    }

    public String first(String path) {
        List<?> value = context.read(path);
        return value == null || value.isEmpty() ? null : String.valueOf(value.getFirst());
    }

    public int integer(String path) {
        Object value = context.read(path);
        return ((Number) value).intValue();
    }

    public BigDecimal decimal(String path) {
        Object value = context.read(path);
        return value == null ? null : new BigDecimal(String.valueOf(value));
    }

    public boolean bool(String path) {
        return (Boolean) context.read(path);
    }

    public List<String> texts(String path) {
        List<?> values = context.read(path);
        return values.stream().map(value -> value == null ? null : String.valueOf(value)).toList();
    }

    public int size(String path) {
        List<?> value = context.read(path);
        return value.size();
    }

    public boolean isNull(String path) {
        return context.read(path) == null;
    }
}
