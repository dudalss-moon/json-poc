# json-poc

외부 의존성 없이 순수 Java로 구현한 JSON 파싱 및 파일 저장 라이브러리입니다.

## 요구사항

- Java 17 이상
- Gradle 9.x (Wrapper 포함)

## 빌드 및 테스트

```bash
./gradlew build
./gradlew test
```

## 패키지 구조

```
com.jsonlib
├── Json            # 메인 퍼사드 — 모든 기능의 진입점
├── JsonValue       # 모든 JSON 타입의 추상 기반 클래스
├── JsonObject      # { } 객체
├── JsonArray       # [ ] 배열
├── JsonString      # 문자열
├── JsonNumber      # 숫자 (정수/실수 자동 판별)
├── JsonBoolean     # true / false
├── JsonNull        # null
├── JsonParser      # 문자열 → JsonValue 파서
├── JsonWriter      # 직렬화 + 파일 저장/읽기
└── JsonException   # RuntimeException 기반 에러
```

## 사용 예시

### 파싱

```java
// 문자열 파싱
JsonObject obj = Json.parseObject("{\"name\":\"Alice\",\"age\":30,\"active\":true}");
String name   = obj.getString("name");    // "Alice"
int    age    = obj.getInt("age");        // 30
boolean active = obj.getBoolean("active"); // true

// 배열 파싱
JsonArray arr = Json.parseArray("[1, 2, 3]");
int first = arr.get(0).asInt(); // 1

// 중첩 구조
JsonObject nested = Json.parseObject("{\"address\":{\"city\":\"Seoul\"}}");
String city = nested.getObject("address").getString("city"); // "Seoul"
```

### JSON 직접 생성

```java
JsonObject user = Json.object()
    .put("name", "홍길동")
    .put("age", 28)
    .put("score", 99.5)
    .put("active", true)
    .put("note", (String) null);          // null 값

JsonArray tags = Json.array()
    .add("java")
    .add("json")
    .add(42);

user.put("tags", tags);
```

### 직렬화

```java
String compact = Json.toJson(user);
// {"name":"홍길동","age":28,"score":99.5,"active":true,"note":null,"tags":["java","json",42]}

String pretty = Json.toPrettyJson(user);
// {
//   "name": "홍길동",
//   "age": 28,
//   ...
// }
```

### 파일 저장 / 읽기

```java
// 저장
Json.save(user, "user.json");           // compact
Json.savePretty(user, "user.json");     // pretty

// Path / File 객체도 지원
Json.savePretty(user, Path.of("data/user.json"));
Json.savePretty(user, new File("user.json"));

// 읽기
JsonValue value  = Json.load("user.json");
JsonObject obj   = Json.loadObject("user.json");
JsonArray  arr   = Json.loadArray("list.json");
```

### 스트림 I/O

```java
// OutputStream으로 저장
Json.save(user, outputStream);
Json.savePretty(user, outputStream);

// InputStream에서 읽기
JsonObject obj = Json.load(inputStream).asObject();
```

### JsonWriter 직접 사용 (인코딩 지정)

```java
JsonWriter writer = JsonWriter.pretty().withCharset("UTF-8");
writer.write(user, Path.of("user.json"));
String json = writer.toString(user);
```

## 타입 API

| 메서드 | 설명 |
|--------|------|
| `value.isObject()` / `asObject()` | JsonObject 여부 확인 및 변환 |
| `value.isArray()` / `asArray()` | JsonArray 여부 확인 및 변환 |
| `value.isString()` / `asString()` | 문자열 여부 확인 및 변환 |
| `value.isNumber()` / `asInt()` / `asLong()` / `asDouble()` | 숫자 변환 |
| `value.isBoolean()` / `asBoolean()` | 불리언 변환 |
| `value.isNull()` | null 여부 확인 |

잘못된 타입으로 변환 시 `JsonException`이 발생합니다.

## 에러 처리

모든 에러는 `JsonException` (비검사 예외)으로 통일됩니다.

```java
try {
    JsonObject obj = Json.parseObject(jsonString);
} catch (JsonException e) {
    System.err.println("파싱 실패: " + e.getMessage());
}
```

## 라이선스

MIT
