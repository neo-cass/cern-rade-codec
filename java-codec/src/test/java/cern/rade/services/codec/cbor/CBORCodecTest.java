package cern.rade.services.codec.cbor;

import cern.japc.core.factory.MapParameterValueFactory;
import cern.japc.core.factory.SimpleParameterValueFactory;
import cern.japc.value.EnumItem;
import cern.japc.value.EnumItemSet;
import cern.japc.value.MapParameterValue;
import cern.japc.value.ParameterValue;
import cern.japc.value.SimpleParameterValue;
import cern.japc.value.Type;
import cern.japc.value.factory.DomainValueFactory;
import cern.rade.services.codec.CodecException;
import cern.rade.services.codec.json.JSONCodec;
import cern.rade.services.codec.labview.TestEnumType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.dataformat.cbor.CBORFactory;
import tools.jackson.dataformat.cbor.CBORParser;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class CBORCodecTest {
    private static final TestEnumType MODE = TestEnumType.mode();
    private static final TestEnumType FLAGS = TestEnumType.flags();
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static SimpleParameterValue simple(Object value) {
        return SimpleParameterValueFactory.newSimpleParameterValue(value);
    }

    private static SimpleParameterValue simple2D(Object array, int rows, int columns) {
        return SimpleParameterValueFactory.newSimpleParameterValue(array, new int[]{rows, columns});
    }

    private static EnumItemSet flags(String... symbols) {
        EnumItem[] items = new EnumItem[symbols.length];
        for (int i = 0; i < items.length; i++) {
            items[i] = FLAGS.valueOf(symbols[i]);
        }
        return DomainValueFactory.newEnumItemSet(FLAGS, items);
    }

    private static SimpleParameterValue function(double[] x, double[] y) {
        return simple(DomainValueFactory.newDiscreteFunction(x, y));
    }

    private static Map<String, ParameterValue> values() {
        Map<String, ParameterValue> v = new LinkedHashMap<>();
        v.put("boolean", simple(true));
        v.put("byte", simple((byte) -5));
        v.put("short", simple((short) -300));
        v.put("int", simple(70000));
        v.put("long", simple(1L << 40));
        v.put("float", simple(0.1f));
        v.put("double", simple(Math.PI));
        v.put("string", simple("héllo"));
        v.put("boolean[]", simple(new boolean[]{true, false}));
        v.put("byte[]", simple(new byte[]{1, -2, 127, -128}));
        v.put("short[]", simple(new short[]{1, -2, Short.MAX_VALUE, Short.MIN_VALUE}));
        v.put("int[]", simple(new int[]{1, -2, Integer.MAX_VALUE, Integer.MIN_VALUE}));
        v.put("long[]", simple(new long[]{1, -2, Long.MAX_VALUE, Long.MIN_VALUE}));
        v.put("float[]", simple(new float[]{0.1f, -2.5f, Float.MAX_VALUE}));
        v.put("double[]", simple(new double[]{0.1, -2.5, Double.MAX_VALUE}));
        v.put("string[]", simple(new String[]{"a", "", "bc"}));
        v.put("empty double[]", simple(new double[0]));
        v.put("boolean[][]", simple2D(new boolean[]{true, false, false, true, true, false}, 2, 3));
        v.put("byte[][]", simple2D(new byte[]{1, 2, 3, 4, 5, 6}, 2, 3));
        v.put("short[][]", simple2D(new short[]{1, 2, 3, 4, 5, 6}, 3, 2));
        v.put("int[][]", simple2D(new int[]{1, 2, 3, 4, 5, 6}, 3, 2));
        v.put("long[][]", simple2D(new long[]{1, 2, 3, 4, 5, 6}, 1, 6));
        v.put("float[][]", simple2D(new float[]{0.1f, 2, 3, 4, 5, 6}, 6, 1));
        v.put("double[][]", simple2D(new double[]{0.1, 2, 3, 4, 5, 6}, 2, 3));
        v.put("string[][]", simple2D(new String[]{"a", "b", "c", "d"}, 2, 2));
        v.put("enum", simple(MODE.valueOf(5)));
        v.put("enum[]", simple(new EnumItem[]{MODE.valueOf(5), MODE.valueOf(1)}));
        v.put("enum[][]", simple2D(new EnumItem[]{MODE.valueOf(5), MODE.valueOf(1), MODE.valueOf(10), MODE.valueOf(5)}, 2, 2));
        v.put("enumSet", simple(flags("READY", "BUSY")));
        v.put("enumSet[]", simple(new EnumItemSet[]{flags("FAULT"), flags()}));
        v.put("discreteFunction", function(new double[]{1, 2}, new double[]{3, 4}));
        v.put("discreteFunctionList", simple(DomainValueFactory.newDiscreteFunctionList(
                DomainValueFactory.newDiscreteFunction(new double[]{1}, new double[]{2}),
                DomainValueFactory.newDiscreteFunction(new double[]{}, new double[]{}))));
        MapParameterValue map = MapParameterValueFactory.newMapParameterValue();
        map.put("count", simple(42));
        map.put("samples", simple(new double[]{1.5, 2.5}));
        map.put("grid", simple2D(new int[]{1, 2, 3, 4}, 2, 2));
        map.put("mode", simple(MODE.valueOf(10)));
        map.put("flags", simple(flags("READY")));
        map.put("fn", function(new double[]{1}, new double[]{2}));
        map.put("name", simple("x"));
        v.put("map", map);
        return v;
    }

    static Stream<String> names() {
        return values().keySet().stream();
    }

    @ParameterizedTest
    @MethodSource("names")
    void roundTripGivesAnEqualValue(String name) throws CodecException {
        ParameterValue expected = values().get(name);
        ParameterValue actual = CBORCodec.decode(CBORCodec.encode(expected));
        assertSameValue(expected, actual);
    }

    @ParameterizedTest
    @MethodSource("names")
    void cborTreeReadBackAsJsonEqualsJsonCodecOutput(String name) throws Exception {
        ParameterValue value = values().get(name);
        JsonNode tree = readCborAsJson(CBORCodec.encode(value));
        assertEquals(JSONCodec.encode(value), JSON.writeValueAsString(tree));
    }

    /** Maps and enum values have no equals: maps are compared member by member, enums by their toString. */
    private static void assertSameValue(ParameterValue expected, ParameterValue actual) throws CodecException {
        if (expected.getType() == Type.MAP) {
            MapParameterValue map = expected.castAsMap();
            MapParameterValue other = assertInstanceOf(MapParameterValue.class, actual);
            assertEquals(map.size(), other.size());
            for (String key : map.getNames()) {
                assertSameValue(map.get(key), other.get(key));
            }
        } else if (expected.toString().contains("(Enum")) {
            assertEquals(expected.toString(), actual.toString());
        } else {
            assertEquals(expected, actual);
        }
    }

    /** Reads CBOR into a JSON tree, turning each RFC 8746 typed array back into a JSON array of numbers. */
    static JsonNode readCborAsJson(byte[] cbor) throws Exception {
        try (CBORParser p = (CBORParser) new CBORFactory().createParser(tools.jackson.core.ObjectReadContext.empty(), cbor)) {
            p.nextToken();
            return readNode(p);
        }
    }

    private static JsonNode readNode(CBORParser p) {
        JsonNodeFactory f = JsonNodeFactory.instance;
        switch (p.currentToken()) {
            case START_OBJECT: {
                ObjectNode o = f.objectNode();
                while (p.nextToken() == JsonToken.PROPERTY_NAME) {
                    String key = p.currentName();
                    p.nextToken();
                    o.set(key, readNode(p));
                }
                return o;
            }
            case START_ARRAY: {
                ArrayNode a = f.arrayNode();
                while (p.nextToken() != JsonToken.END_ARRAY) {
                    a.add(readNode(p));
                }
                return a;
            }
            case VALUE_EMBEDDED_OBJECT:
                return typedArray(p.getCurrentTag(), p.getBinaryValue());
            case VALUE_STRING:
                return f.stringNode(p.getString());
            case VALUE_TRUE:
                return f.booleanNode(true);
            case VALUE_FALSE:
                return f.booleanNode(false);
            case VALUE_NULL:
                return f.nullNode();
            case VALUE_NUMBER_INT:
                return f.numberNode(p.getLongValue());
            case VALUE_NUMBER_FLOAT:
                return p.getNumberType() == tools.jackson.core.JsonParser.NumberType.FLOAT
                        ? f.numberNode(Double.parseDouble(Float.toString(p.getFloatValue())))
                        : f.numberNode(p.getDoubleValue());
            default:
                throw new IllegalStateException("Unexpected token " + p.currentToken());
        }
    }

    private static ArrayNode typedArray(int tag, byte[] bytes) {
        java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        ArrayNode a = JsonNodeFactory.instance.arrayNode();
        switch (tag) {
            case 72 -> { for (byte x : bytes) a.add((long) x); }
            case 77 -> { while (b.hasRemaining()) a.add((long) b.getShort()); }
            case 78 -> { while (b.hasRemaining()) a.add((long) b.getInt()); }
            case 79 -> { while (b.hasRemaining()) a.add(b.getLong()); }
            case 85 -> { while (b.hasRemaining()) a.add(Double.parseDouble(Float.toString(b.getFloat()))); }
            case 86 -> { while (b.hasRemaining()) a.add(b.getDouble()); }
            default -> throw new IllegalStateException("Unexpected tag " + tag);
        }
        return a;
    }
}
