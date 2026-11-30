package cern.rade.services.codec.json;

import cern.japc.json.JapcModule;
import cern.japc.value.ParameterValue;
import cern.rade.services.codec.CodecException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

public final class JSONCodec {
    private static final ObjectMapper mapper = JsonMapper.builder().addModule(new JapcModule()).build();

    private JSONCodec() {
    }

    public static String encode(ParameterValue value) throws CodecException {
        try {
            return mapper.writeValueAsString(value);
        } catch (JacksonException e) {
            throw new CodecException("Cannot encode ParameterValue to JSON", e);
        }
    }

    public static ParameterValue decode(String json) throws CodecException {
        try {
            return mapper.readValue(json, ParameterValue.class);
        } catch (JacksonException e) {
            throw new CodecException("Cannot decode JSON to ParameterValue", e);
        }
    }
}
