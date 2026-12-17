package cern.rade.services.codec.cbor;

import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.dataformat.cbor.CBORGenerator;
import tools.jackson.dataformat.cbor.CBORParser;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.function.Function;

/**
 * Writes {@code byte[]}, {@code short[]}, {@code int[]}, {@code long[]}, {@code float[]} and {@code double[]} as RFC 8746
 * typed arrays: one tag over a little-endian byte string. Reads the same, and also a plain CBOR array of numbers.
 * Register on a CBOR mapper only: other formats have no tags.
 */
final class TypedArrayModule extends SimpleModule {
    static final int TAG_SINT8 = 72;
    static final int TAG_SINT16_LE = 77;
    static final int TAG_SINT32_LE = 78;
    static final int TAG_SINT64_LE = 79;
    static final int TAG_FLOAT32_LE = 85;
    static final int TAG_FLOAT64_LE = 86;

    private interface PlainReader<A> {
        A read(JsonParser p, DeserializationContext ctxt);
    }

    TypedArrayModule() {
        super("TypedArrayModule");
        // japc-json holds byte arrays as short[], so byte_array_value is written with the short[] tag (77)
        add(byte[].class, TAG_SINT8, 1, a -> a, b -> b, (p, c) -> {
            long[] v = longs(p);
            byte[] out = new byte[v.length];
            for (int i = 0; i < v.length; i++) out[i] = (byte) inRange(v[i], Byte.MIN_VALUE, Byte.MAX_VALUE, c);
            return out;
        });
        add(short[].class, TAG_SINT16_LE, 2, a -> {
            ByteBuffer b = le(a.length * 2);
            b.asShortBuffer().put(a);
            return b.array();
        }, b -> {
            short[] out = new short[b.length / 2];
            wrap(b).asShortBuffer().get(out);
            return out;
        }, (p, c) -> {
            long[] v = longs(p);
            short[] out = new short[v.length];
            for (int i = 0; i < v.length; i++) out[i] = (short) inRange(v[i], Short.MIN_VALUE, Short.MAX_VALUE, c);
            return out;
        });
        add(int[].class, TAG_SINT32_LE, 4, a -> {
            ByteBuffer b = le(a.length * 4);
            b.asIntBuffer().put(a);
            return b.array();
        }, b -> {
            int[] out = new int[b.length / 4];
            wrap(b).asIntBuffer().get(out);
            return out;
        }, (p, c) -> {
            long[] v = longs(p);
            int[] out = new int[v.length];
            for (int i = 0; i < v.length; i++) out[i] = (int) inRange(v[i], Integer.MIN_VALUE, Integer.MAX_VALUE, c);
            return out;
        });
        add(long[].class, TAG_SINT64_LE, 8, a -> {
            ByteBuffer b = le(a.length * 8);
            b.asLongBuffer().put(a);
            return b.array();
        }, b -> {
            long[] out = new long[b.length / 8];
            wrap(b).asLongBuffer().get(out);
            return out;
        }, (p, c) -> longs(p));
        add(float[].class, TAG_FLOAT32_LE, 4, a -> {
            ByteBuffer b = le(a.length * 4);
            b.asFloatBuffer().put(a);
            return b.array();
        }, b -> {
            float[] out = new float[b.length / 4];
            wrap(b).asFloatBuffer().get(out);
            return out;
        }, (p, c) -> {
            double[] v = doubles(p);
            float[] out = new float[v.length];
            for (int i = 0; i < v.length; i++) out[i] = (float) v[i];
            return out;
        });
        add(double[].class, TAG_FLOAT64_LE, 8, a -> {
            ByteBuffer b = le(a.length * 8);
            b.asDoubleBuffer().put(a);
            return b.array();
        }, b -> {
            double[] out = new double[b.length / 8];
            wrap(b).asDoubleBuffer().get(out);
            return out;
        }, (p, c) -> doubles(p));
    }

    private <A> void add(Class<A> type, int tag, int elementSize, Function<A, byte[]> toBytes,
                         Function<byte[], A> fromBytes, PlainReader<A> fromPlain) {
        addSerializer(type, new ValueSerializer<A>() {
            @Override
            public void serialize(A value, JsonGenerator g, SerializationContext ctxt) {
                ((CBORGenerator) g).writeTag(tag);
                g.writeBinary(toBytes.apply(value));
            }
        });
        addDeserializer(type, new ValueDeserializer<A>() {
            @Override
            @SuppressWarnings("unchecked")
            public A deserialize(JsonParser p, DeserializationContext ctxt) {
                if (p.isExpectedStartArrayToken()) {
                    return fromPlain.read(p, ctxt);
                }
                if (p.currentToken() != JsonToken.VALUE_EMBEDDED_OBJECT) {
                    return (A) ctxt.handleUnexpectedToken(type, p);
                }
                int actual = ((CBORParser) p).getCurrentTag();
                if (actual != tag) {
                    return ctxt.reportInputMismatch(type, "Expected CBOR tag %d for %s but got %d", tag, type.getSimpleName(), actual);
                }
                byte[] bytes = p.getBinaryValue();
                if (bytes.length % elementSize != 0) {
                    return ctxt.reportInputMismatch(type, "Tag %d byte string of %d bytes is not a multiple of %d", tag, bytes.length, elementSize);
                }
                return fromBytes.apply(bytes);
            }
        });
    }

    private static ByteBuffer wrap(byte[] bytes) {
        return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
    }

    private static ByteBuffer le(int size) {
        return ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN);
    }

    private static long inRange(long v, long min, long max, DeserializationContext ctxt) {
        if (v < min || v > max) {
            return ctxt.reportInputMismatch(Number.class, "Value %d is out of range [%d, %d]", v, min, max);
        }
        return v;
    }

    private static long[] longs(JsonParser p) {
        long[] out = new long[16];
        int n = 0;
        while (p.nextToken() != JsonToken.END_ARRAY) {
            if (n == out.length) out = Arrays.copyOf(out, n * 2);
            out[n++] = p.getLongValue();
        }
        return Arrays.copyOf(out, n);
    }

    private static double[] doubles(JsonParser p) {
        double[] out = new double[16];
        int n = 0;
        while (p.nextToken() != JsonToken.END_ARRAY) {
            if (n == out.length) out = Arrays.copyOf(out, n * 2);
            out[n++] = p.getDoubleValue();
        }
        return Arrays.copyOf(out, n);
    }
}
