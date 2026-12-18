package cern.rade.services.codec.cbor;

import cern.japc.json.JapcModule;
import cern.japc.value.ParameterValue;
import cern.rade.services.codec.CodecException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.dataformat.cbor.CBORMapper;

public final class CBORCodec {
    private static final ObjectMapper mapper = CBORMapper.builder()
            .addModule(new JapcModule())
            .addModule(new TypedArrayModule())
            .build();

    private CBORCodec() {
    }

    public static byte[] encode(ParameterValue value) throws CodecException {
        try {
            return mapper.writeValueAsBytes(value);
        } catch (JacksonException e) {
            throw new CodecException("Cannot encode ParameterValue to CBOR", e);
        }
    }

    public static ParameterValue decode(byte[] cbor) throws CodecException {
        try {
            return mapper.readValue(cbor, ParameterValue.class);
        } catch (JacksonException e) {
            throw new CodecException("Cannot decode CBOR to ParameterValue", e);
        }
    }
}
