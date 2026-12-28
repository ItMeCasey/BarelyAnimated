package com.itmecasey.barelyanimated;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal zero-dependency JSON parser for Barely Animated custom emote keyframe files.
 *
 * <pre>{@code
 * {
 *   "id": "victory",
 *   "displayName": "Victory",
 *   "looping": false,
 *   "cancelOnMove": false,
 *   "units": "degrees",
 *   "duration": 1.6,
 *   "keyframes": [
 *     { "t": 0.0, "bodyYOffset": 0, "rightArm": [0, 0, 0] },
 *     { "t": 0.5, "rightArm": [-160, 0, -25], "rightElbow": -15 }
 *   ]
 * }
 * }</pre>
 */
public final class KeyframeJson {
    private final String src;
    private int pos;

    private KeyframeJson(String src) {
        this.src = src;
    }

    public static KeyframeClip parse(String json) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("Empty emote JSON");
        }
        Object root = new KeyframeJson(json).parseValue();
        if (!(root instanceof Map<?, ?> map)) {
            throw new IllegalArgumentException("Emote JSON root must be an object");
        }

        String id = asString(map.get("id"), "");
        if (id.isBlank()) {
            throw new IllegalArgumentException("Emote JSON requires non-empty 'id'");
        }
        if (id.trim().length() > 32) {
            throw new IllegalArgumentException("Emote 'id' must be 32 characters or fewer: " + id);
        }
        String displayName = asString(map.get("displayName"), id);
        boolean looping = asBoolean(map.get("looping"), false);
        boolean cancelOnMove = asBoolean(map.get("cancelOnMove"), false);
        String units = asString(map.get("units"), "degrees");
        float angleScale = "radians".equalsIgnoreCase(units) ? 1.0F : AnimMath.DEG_TO_RAD;
        float duration = asFloat(map.get("duration"), 0.0F);

        List<KeyframeClip.Keyframe> frames = new ArrayList<>();
        Object kfRaw = map.get("keyframes");
        if (kfRaw instanceof List<?> list) {
            for (Object entry : list) {
                if (entry instanceof Map<?, ?> f) {
                    float t = asFloat(f.get("t"), 0.0F);
                    float dy = asFloat(f.get("bodyYOffset"), 0.0F);
                    float[] head = asVec3(f.get("head"), angleScale);
                    float[] body = asVec3(f.get("body"), angleScale);
                    float[] rArm = asVec3(f.get("rightArm"), angleScale);
                    float[] lArm = asVec3(f.get("leftArm"), angleScale);
                    float[] rLeg = asVec3(f.get("rightLeg"), angleScale);
                    float[] lLeg = asVec3(f.get("leftLeg"), angleScale);
                    float rElbow = asFloat(f.get("rightElbow"), 0.0F) * angleScale;
                    float lElbow = asFloat(f.get("leftElbow"), 0.0F) * angleScale;
                    float rKnee = asFloat(f.get("rightKnee"), 0.0F) * angleScale;
                    float lKnee = asFloat(f.get("leftKnee"), 0.0F) * angleScale;
                    frames.add(new KeyframeClip.Keyframe(t, new EmotePoses.Pose(
                            dy,
                            head[0], head[1], head[2],
                            body[0], body[1], body[2],
                            rArm[0], rArm[1], rArm[2],
                            lArm[0], lArm[1], lArm[2],
                            rLeg[0], rLeg[2],
                            lLeg[0], lLeg[2],
                            rElbow, lElbow, rKnee, lKnee
                    )));
                }
            }
        }
        return new KeyframeClip(id, displayName, looping, cancelOnMove, duration, frames);
    }

    private static float[] asVec3(Object obj, float scale) {
        if (obj instanceof List<?> list && list.size() >= 3) {
            return new float[]{
                    asFloat(list.get(0), 0.0F) * scale,
                    asFloat(list.get(1), 0.0F) * scale,
                    asFloat(list.get(2), 0.0F) * scale
            };
        }
        return new float[]{0.0F, 0.0F, 0.0F};
    }

    private static String asString(Object obj, String def) {
        return obj instanceof String s ? s : def;
    }

    private static boolean asBoolean(Object obj, boolean def) {
        return obj instanceof Boolean b ? b : def;
    }

    private static float asFloat(Object obj, float def) {
        if (obj instanceof Number n) {
            float v = n.floatValue();
            return Float.isFinite(v) ? v : def;
        }
        return def;
    }

    private void skipWs() {
        while (pos < src.length()) {
            char c = src.charAt(pos);
            if (c == ' ' || c == '\t' || c == '\r' || c == '\n') {
                pos++;
            } else {
                break;
            }
        }
    }

    private Object parseValue() {
        skipWs();
        if (pos >= src.length()) {
            throw new IllegalArgumentException("Unexpected end of JSON");
        }
        char c = src.charAt(pos);
        return switch (c) {
            case '{' -> parseObject();
            case '[' -> parseArray();
            case '"' -> parseString();
            case 't' -> parseLiteral("true", Boolean.TRUE);
            case 'f' -> parseLiteral("false", Boolean.FALSE);
            case 'n' -> parseLiteral("null", null);
            default -> parseNumber();
        };
    }

    private Map<String, Object> parseObject() {
        pos++; // '{'
        Map<String, Object> map = new LinkedHashMap<>();
        skipWs();
        if (pos < src.length() && src.charAt(pos) == '}') {
            pos++;
            return map;
        }
        while (pos < src.length()) {
            skipWs();
            String key = parseString();
            skipWs();
            if (pos >= src.length() || src.charAt(pos) != ':') {
                throw new IllegalArgumentException("Expected ':' at index " + pos);
            }
            pos++;
            map.put(key, parseValue());
            skipWs();
            if (pos >= src.length()) {
                throw new IllegalArgumentException("Unterminated JSON object");
            }
            char sep = src.charAt(pos++);
            if (sep == '}') {
                return map;
            }
            if (sep != ',') {
                throw new IllegalArgumentException("Expected ',' or '}' at index " + (pos - 1));
            }
        }
        throw new IllegalArgumentException("Unterminated JSON object");
    }

    private List<Object> parseArray() {
        pos++; // '['
        List<Object> list = new ArrayList<>();
        skipWs();
        if (pos < src.length() && src.charAt(pos) == ']') {
            pos++;
            return list;
        }
        while (pos < src.length()) {
            list.add(parseValue());
            skipWs();
            if (pos >= src.length()) {
                throw new IllegalArgumentException("Unterminated JSON array");
            }
            char sep = src.charAt(pos++);
            if (sep == ']') {
                return list;
            }
            if (sep != ',') {
                throw new IllegalArgumentException("Expected ',' or ']' at index " + (pos - 1));
            }
        }
        throw new IllegalArgumentException("Unterminated JSON array");
    }

    private String parseString() {
        skipWs();
        if (pos >= src.length() || src.charAt(pos) != '"') {
            throw new IllegalArgumentException("Expected '\"' at index " + pos);
        }
        pos++;
        StringBuilder sb = new StringBuilder();
        while (pos < src.length()) {
            char c = src.charAt(pos++);
            if (c == '"') {
                return sb.toString();
            }
            if (c == '\\' && pos < src.length()) {
                char esc = src.charAt(pos++);
                switch (esc) {
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case '/' -> sb.append('/');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    default -> sb.append(esc);
                }
            } else {
                sb.append(c);
            }
        }
        throw new IllegalArgumentException("Unterminated JSON string");
    }

    private Object parseLiteral(String lit, Object value) {
        if (src.startsWith(lit, pos)) {
            pos += lit.length();
            return value;
        }
        throw new IllegalArgumentException("Expected '" + lit + "' at index " + pos);
    }

    private Double parseNumber() {
        int start = pos;
        while (pos < src.length()) {
            char c = src.charAt(pos);
            if ((c >= '0' && c <= '9') || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') {
                pos++;
            } else {
                break;
            }
        }
        if (start == pos) {
            throw new IllegalArgumentException("Expected number at index " + pos);
        }
        return Double.parseDouble(src.substring(start, pos));
    }
}
