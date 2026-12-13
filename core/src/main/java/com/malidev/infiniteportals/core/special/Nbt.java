package com.malidev.infiniteportals.core.special;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.GZIPInputStream;

/**
 * Gzipped NBT as Java values, and SNBT out. A compound is a sorted map, a list a list; numbers keep their tag type
 * (Byte, Short, Integer, Long, Float, Double), arrays are byte[], int[] and long[].
 */
final class Nbt {
    private Nbt() {}

    static Map<String, Object> read(InputStream in) throws IOException {
        DataInputStream data = new DataInputStream(new GZIPInputStream(in));
        if (data.readByte() != 10) throw new IOException("not a compound");
        data.readUTF();
        @SuppressWarnings("unchecked")
        Map<String, Object> root = (Map<String, Object>) payload(data, 10);
        return root;
    }

    private static Object payload(DataInputStream in, int type) throws IOException {
        switch (type) {
            case 1: return in.readByte();
            case 2: return in.readShort();
            case 3: return in.readInt();
            case 4: return in.readLong();
            case 5: return in.readFloat();
            case 6: return in.readDouble();
            case 7: {
                byte[] a = new byte[in.readInt()];
                in.readFully(a);
                return a;
            }
            case 8: return in.readUTF();
            case 9: {
                int element = in.readByte();
                int n = in.readInt();
                List<Object> list = new ArrayList<Object>(n);
                for (int i = 0; i < n; i++) list.add(payload(in, element));
                return list;
            }
            case 10: {
                Map<String, Object> map = new TreeMap<String, Object>();
                for (int t; (t = in.readByte()) != 0; ) {
                    String key = in.readUTF();
                    map.put(key, payload(in, t));
                }
                return map;
            }
            case 11: {
                int[] a = new int[in.readInt()];
                for (int i = 0; i < a.length; i++) a[i] = in.readInt();
                return a;
            }
            case 12: {
                long[] a = new long[in.readInt()];
                for (int i = 0; i < a.length; i++) a[i] = in.readLong();
                return a;
            }
            default: throw new IOException("unknown tag " + type);
        }
    }

    /** SNBT with sorted keys, quoting only the keys that need it. */
    static String snbt(Object tag) {
        StringBuilder b = new StringBuilder();
        snbt(tag, b);
        return b.toString();
    }

    private static void snbt(Object tag, StringBuilder b) {
        if (tag instanceof Map) {
            b.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> e : new TreeMap<Object, Object>((Map<?, ?>) tag).entrySet()) {
                if (!first) b.append(',');
                first = false;
                String key = (String) e.getKey();
                b.append(key.matches("[A-Za-z0-9._+-]+") ? key : quote(key)).append(':');
                snbt(e.getValue(), b);
            }
            b.append('}');
        } else if (tag instanceof List) {
            b.append('[');
            List<?> list = (List<?>) tag;
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) b.append(',');
                snbt(list.get(i), b);
            }
            b.append(']');
        } else if (tag instanceof byte[]) {
            b.append("[B;");
            byte[] a = (byte[]) tag;
            for (int i = 0; i < a.length; i++) b.append(i > 0 ? "," : "").append(a[i]).append('b');
            b.append(']');
        } else if (tag instanceof int[]) {
            b.append("[I;");
            int[] a = (int[]) tag;
            for (int i = 0; i < a.length; i++) b.append(i > 0 ? "," : "").append(a[i]);
            b.append(']');
        } else if (tag instanceof long[]) {
            b.append("[L;");
            long[] a = (long[]) tag;
            for (int i = 0; i < a.length; i++) b.append(i > 0 ? "," : "").append(a[i]).append('L');
            b.append(']');
        } else if (tag instanceof String) {
            b.append(quote((String) tag));
        } else if (tag instanceof Byte) {
            b.append(tag).append('b');
        } else if (tag instanceof Short) {
            b.append(tag).append('s');
        } else if (tag instanceof Integer) {
            b.append(tag);
        } else if (tag instanceof Long) {
            b.append(tag).append('L');
        } else if (tag instanceof Float) {
            b.append(tag).append('f');
        } else if (tag instanceof Double) {
            b.append(tag).append('d');
        } else {
            throw new IllegalArgumentException(String.valueOf(tag));
        }
    }

    static String quote(String s) {
        return '"' + s.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }
}
