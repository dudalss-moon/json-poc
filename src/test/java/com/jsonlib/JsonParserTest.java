package com.jsonlib;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class JsonParserTest {

    // ── 파싱 기본 타입 ────────────────────────────────────────────────

    @Test
    void parseString() {
        JsonValue v = Json.parse("\"hello world\"");
        assertTrue(v.isString());
        assertEquals("hello world", v.asString());
    }

    @Test
    void parseStringWithEscapes() {
        JsonValue v = Json.parse("\"line1\\nline2\\ttab\\\"quote\\\"\"");
        assertEquals("line1\nline2\ttab\"quote\"", v.asString());
    }

    @Test
    void parseStringWithUnicode() {
        JsonValue v = Json.parse("\"\\uAC00\\uAC01\"");
        assertEquals("가각", v.asString());
    }

    @Test
    void parseIntegerNumber() {
        JsonValue v = Json.parse("42");
        assertTrue(v.isNumber());
        assertEquals(42, v.asInt());
        assertEquals(42L, v.asLong());
    }

    @Test
    void parseNegativeNumber() {
        JsonValue v = Json.parse("-17");
        assertEquals(-17, v.asInt());
    }

    @Test
    void parseFloatNumber() {
        JsonValue v = Json.parse("3.14");
        assertEquals(3.14, v.asDouble(), 1e-9);
    }

    @Test
    void parseExponentNumber() {
        JsonValue v = Json.parse("1.5e2");
        assertEquals(150.0, v.asDouble(), 1e-9);
    }

    @Test
    void parseBooleanTrue() {
        JsonValue v = Json.parse("true");
        assertTrue(v.isBoolean());
        assertTrue(v.asBoolean());
    }

    @Test
    void parseBooleanFalse() {
        JsonValue v = Json.parse("false");
        assertFalse(v.asBoolean());
    }

    @Test
    void parseNull() {
        JsonValue v = Json.parse("null");
        assertTrue(v.isNull());
    }

    // ── Object 파싱 ───────────────────────────────────────────────────

    @Test
    void parseEmptyObject() {
        JsonObject obj = Json.parseObject("{}");
        assertEquals(0, obj.size());
    }

    @Test
    void parseSimpleObject() {
        JsonObject obj = Json.parseObject("{\"name\":\"Alice\",\"age\":30,\"active\":true}");
        assertEquals("Alice", obj.getString("name"));
        assertEquals(30, obj.getInt("age"));
        assertTrue(obj.getBoolean("active"));
    }

    @Test
    void parseObjectWithNull() {
        JsonObject obj = Json.parseObject("{\"x\":null}");
        assertTrue(obj.isNull("x"));
        assertNull(obj.getString("x"));
    }

    @Test
    void parseNestedObject() {
        JsonObject obj = Json.parseObject("{\"address\":{\"city\":\"Seoul\",\"zip\":\"12345\"}}");
        JsonObject addr = obj.getObject("address");
        assertNotNull(addr);
        assertEquals("Seoul", addr.getString("city"));
    }

    // ── Array 파싱 ────────────────────────────────────────────────────

    @Test
    void parseEmptyArray() {
        JsonArray arr = Json.parseArray("[]");
        assertEquals(0, arr.size());
    }

    @Test
    void parseMixedArray() {
        JsonArray arr = Json.parseArray("[1,\"two\",true,null]");
        assertEquals(4, arr.size());
        assertEquals(1, arr.get(0).asInt());
        assertEquals("two", arr.get(1).asString());
        assertTrue(arr.get(2).asBoolean());
        assertTrue(arr.get(3).isNull());
    }

    @Test
    void parseNestedArray() {
        JsonArray arr = Json.parseArray("[[1,2],[3,4]]");
        assertEquals(2, arr.size());
        assertEquals(2, arr.get(0).asArray().size());
    }

    @Test
    void parseWhitespace() {
        JsonObject obj = Json.parseObject("{\n  \"key\" : \"value\"\n}");
        assertEquals("value", obj.getString("key"));
    }

    // ── 파싱 오류 처리 ────────────────────────────────────────────────

    @Test
    void parseInvalidJson() {
        assertThrows(JsonException.class, () -> Json.parse("{invalid}"));
    }

    @Test
    void parseTrailingGarbage() {
        assertThrows(JsonException.class, () -> Json.parse("{} garbage"));
    }

    @Test
    void parseUnterminatedString() {
        assertThrows(JsonException.class, () -> Json.parse("\"unterminated"));
    }

    // ── 직렬화 ───────────────────────────────────────────────────────

    @Test
    void toJsonCompact() {
        JsonObject obj = Json.object().put("a", 1).put("b", "hello");
        String json = Json.toJson(obj);
        assertEquals("{\"a\":1,\"b\":\"hello\"}", json);
    }

    @Test
    void toPrettyJson() {
        JsonObject obj = Json.object().put("x", 10);
        String pretty = Json.toPrettyJson(obj);
        assertTrue(pretty.contains("\n"));
        assertTrue(pretty.contains("\"x\": 10"));
    }

    @Test
    void serializeAndParseRoundTrip() {
        JsonObject original = Json.object()
                .put("name", "홍길동")
                .put("score", 99.5)
                .put("passed", true)
                .put("note", (String) null);
        String json = Json.toJson(original);
        JsonObject parsed = Json.parseObject(json);
        assertEquals("홍길동", parsed.getString("name"));
        assertEquals(99.5, parsed.getDouble("score"), 1e-9);
        assertTrue(parsed.getBoolean("passed"));
        assertTrue(parsed.isNull("note"));
    }

    @Test
    void serializeArray() {
        JsonArray arr = Json.array().add("a").add(1).add(false).add((String) null);
        String json = Json.toJson(arr);
        assertEquals("[\"a\",1,false,null]", json);
    }

    // ── 파일 저장 / 읽기 ──────────────────────────────────────────────

    @Test
    void saveAndLoadFile(@TempDir Path tmpDir) {
        JsonObject obj = Json.object()
                .put("library", "json-poc")
                .put("version", 1);

        Path file = tmpDir.resolve("test.json");
        Json.savePretty(obj, file);
        assertTrue(file.toFile().exists());

        JsonObject loaded = Json.loadObject(file);
        assertEquals("json-poc", loaded.getString("library"));
        assertEquals(1, loaded.getInt("version"));
    }

    @Test
    void saveAndLoadArray(@TempDir Path tmpDir) {
        JsonArray arr = Json.array().add("alpha").add("beta").add("gamma");
        Path file = tmpDir.resolve("arr.json");
        Json.save(arr, file);

        JsonArray loaded = Json.loadArray(file);
        assertEquals(3, loaded.size());
        assertEquals("beta", loaded.get(1).asString());
    }

    @Test
    void saveToOutputStream() {
        JsonObject obj = Json.object().put("key", "value");
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Json.save(obj, baos);
        String result = baos.toString(StandardCharsets.UTF_8);
        assertEquals("{\"key\":\"value\"}", result);
    }

    @Test
    void loadFromInputStream() {
        String json = "{\"msg\":\"hello\"}";
        InputStream in = new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8));
        JsonObject obj = Json.load(in).asObject();
        assertEquals("hello", obj.getString("msg"));
    }

    // ── JsonObject 조작 ───────────────────────────────────────────────

    @Test
    void objectHasAndRemove() {
        JsonObject obj = Json.object().put("a", 1).put("b", 2);
        assertTrue(obj.has("a"));
        obj.remove("a");
        assertFalse(obj.has("a"));
        assertEquals(1, obj.size());
    }

    @Test
    void objectKeys() {
        JsonObject obj = Json.object().put("x", 1).put("y", 2).put("z", 3);
        assertEquals(3, obj.keys().size());
        assertTrue(obj.keys().contains("y"));
    }

    // ── JsonArray 조작 ────────────────────────────────────────────────

    @Test
    void arraySetAndRemove() {
        JsonArray arr = Json.array().add(1).add(2).add(3);
        arr.set(1, Json.number(99));
        assertEquals(99, arr.get(1).asInt());
        arr.remove(0);
        assertEquals(2, arr.size());
        assertEquals(99, arr.get(0).asInt());
    }

    @Test
    void arrayIterable() {
        JsonArray arr = Json.array().add(10).add(20).add(30);
        int sum = 0;
        for (JsonValue v : arr) sum += v.asInt();
        assertEquals(60, sum);
    }

    // ── 타입 오류 ─────────────────────────────────────────────────────

    @Test
    void wrongTypeCastThrows() {
        JsonValue str = Json.string("hello");
        assertThrows(JsonException.class, str::asInt);
        assertThrows(JsonException.class, str::asBoolean);
        assertThrows(JsonException.class, str::asObject);
    }

    @Test
    void missingKeyThrows() {
        JsonObject obj = Json.object().put("a", 1);
        assertThrows(JsonException.class, () -> obj.getString("missing"));
    }
}
