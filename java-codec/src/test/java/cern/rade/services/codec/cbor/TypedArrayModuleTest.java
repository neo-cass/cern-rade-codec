package cern.rade.services.codec.cbor;

import cern.japc.core.factory.SimpleParameterValueFactory;
import cern.japc.value.ParameterValue;
import cern.rade.services.codec.CodecException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.core.JsonToken;
import tools.jackson.core.ObjectReadContext;
import tools.jackson.dataformat.cbor.CBORFactory;
import tools.jackson.dataformat.cbor.CBORGenerator;
import tools.jackson.dataformat.cbor.CBORMapper;
import tools.jackson.dataformat.cbor.CBORParser;

import java.io.ByteArrayOutputStream;
import java.util.HexFormat;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TypedArrayModuleTest {
    private static final CBORFactory FACTORY = new CBORFactory();

    static Stream<Arguments> primitiveArrays() {
        return Stream.of(
                // japc-json holds byte arrays as short[], so through CBORCodec they are tag 77; tag 72 is in realByteArrayIsTag72
                Arguments.of("byte[] as byte_array_value", new byte[]{1, -2, 127}, 77, "0100feff7f00"),
                Arguments.of("short[]", new short[]{1, -2, 0x0102}, 77, "0100feff0201"),
                Arguments.of("int[]", new int[]{1, -2, 0x01020304}, 78, "01000000feffffff04030201"),
                Arguments.of("long[]", new long[]{1, -2, 0x0102030405060708L}, 79,
                        "0100000000000000" + "feffffffffffffff" + "0807060504030201"),
                Arguments.of("float[]", new float[]{1.5f, -2f}, 85, "0000c03f" + "000000c0"),
                Arguments.of("double[]", new double[]{1.5, -2}, 86, "000000000000f83f" + "00000000000000c0"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("primitiveArrays")
    void arrayIsOneTagOverLittleEndianBytes(String name, Object array, int tag, String hex) throws Exception {
        byte[] cbor = CBORCodec.encode(SimpleParameterValueFactory.newSimpleParameterValue(array));
        try (CBORParser p = (CBORParser) FACTORY.createParser(ObjectReadContext.empty(), cbor)) {
            while (p.nextToken() != JsonToken.VALUE_EMBEDDED_OBJECT) {
                // skip to the first byte string
            }
            assertEquals(tag, p.getCurrentTag());
            assertEquals(hex, HexFormat.of().formatHex(p.getBinaryValue()));
        }
    }

    @Test
    void plainCborArrayIsAccepted() throws Exception {
        assertArrayEquals(new double[]{1.5, 2}, decodePlain("double_array_value", new double[]{1.5, 2}).getDoubles());
        assertArrayEquals(new float[]{1.5f, 2}, decodePlain("float_array_value", new double[]{1.5, 2}).getFloats());
        assertArrayEquals(new long[]{1, -2}, decodePlain("long_array_value", new long[]{1, -2}).getLongs());
        assertArrayEquals(new int[]{1, -2}, decodePlain("int_array_value", new long[]{1, -2}).getInts());
        assertArrayEquals(new short[]{1, -2}, decodePlain("short_array_value", new long[]{1, -2}).getShorts());
        assertArrayEquals(new byte[]{1, -2}, decodePlain("byte_array_value", new long[]{1, -2}).getBytes());
    }

    @Test
    void plainCborArrayOutOfRangeIsRejected() throws Exception {
        byte[] cbor = document("byte_array_value", g -> {
            g.writeStartArray();
            g.writeNumber(128);
            g.writeEndArray();
        });
        assertThrows(CodecException.class, () -> CBORCodec.decode(cbor));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("malformedByteStrings")
    void malformedByteStringIsRejected(String name, ValueWriter value) throws Exception {
        byte[] cbor = document("double_array_value", value);
        assertThrows(CodecException.class, () -> CBORCodec.decode(cbor));
    }

    static Stream<Arguments> malformedByteStrings() {
        return Stream.of(
                Arguments.of("wrong tag", (ValueWriter) g -> {
                    g.writeTag(85);
                    g.writeBinary(new byte[8]);
                }),
                Arguments.of("untagged byte string", (ValueWriter) g -> g.writeBinary(new byte[8])),
                Arguments.of("not a whole number of elements", (ValueWriter) g -> {
                    g.writeTag(86);
                    g.writeBinary(new byte[9]);
                }));
    }

    private interface ValueWriter {
        void write(CBORGenerator g) throws Exception;
    }

    private static byte[] document(String type, ValueWriter value) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (CBORGenerator g = (CBORGenerator) FACTORY.createGenerator(tools.jackson.core.ObjectWriteContext.empty(), out)) {
            g.writeStartObject();
            g.writeStringProperty("@type", type);
            g.writeName("value");
            value.write(g);
            g.writeEndObject();
        }
        return out.toByteArray();
    }

    private static cern.japc.value.SimpleParameterValue decodePlain(String type, Object numbers) throws Exception {
        byte[] cbor = document(type, g -> {
            g.writeStartArray();
            if (numbers instanceof double[] ds) {
                for (double d : ds) g.writeNumber(d);
            } else {
                for (long l : (long[]) numbers) g.writeNumber(l);
            }
            g.writeEndArray();
        });
        ParameterValue decoded = CBORCodec.decode(cbor);
        return decoded.castAsSimple();
    }

    @Test
    void realByteArrayIsTag72() throws Exception {
        byte[] cbor = CBORMapper.builder().addModule(new TypedArrayModule()).build().writeValueAsBytes(new byte[]{1, -2, 127});
        try (CBORParser p = (CBORParser) FACTORY.createParser(ObjectReadContext.empty(), cbor)) {
            assertEquals(JsonToken.VALUE_EMBEDDED_OBJECT, p.nextToken());
            assertEquals(72, p.getCurrentTag());
            assertArrayEquals(new byte[]{1, -2, 127}, p.getBinaryValue());
        }
    }
}
