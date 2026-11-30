package cern.rade.services.codec.json;

import cern.rade.services.codec.CodecException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.Map;

public final class JSONErrorEncoder {
    private static final ObjectMapper mapper = JsonMapper.builder().build();

    private JSONErrorEncoder() {
    }

    public static String encode(boolean status, int code, String source, String message) throws CodecException {
        return encode(null, status, code, source, message);
    }

    public static String encode(String type, boolean status, int code, String source, String message) throws CodecException {
        Map<String, Object> error = new LinkedHashMap<>();
        if (type != null) {
            error.put("type", type);
        }
        error.put("status", status);
        error.put("code", code);
        error.put("source", source);
        error.put("message", message);
        try {
            return mapper.writeValueAsString(error);
        } catch (JacksonException e) {
            throw new CodecException("Cannot encode error to JSON", e);
        }
    }
}
