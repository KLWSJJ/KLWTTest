# 테스트 코드 명세 작성 지침서

> 테스트 코드가 원본(Source of Truth)이다.
> 한글 @DisplayName 자체가 테스트 명세 역할을 한다.

---

## 언제 수정하나

- 새로운 service/controller 테스트를 추가했을 때
- 기존 테스트의 케이스가 변경/삭제될 때 (해당 테스트 코드를 수정)
- main 코드의 동작(예외, 상태 규칙 등)이 바뀌어 기존 테스트가 맞지 않을 때

---

## 작업 순서

### 계획 (test-planner)

1. `src/testagent/java/` 에 같은 클래스의 테스트가 이미 있는지 확인한다. (있으면 새로 만들지 않고 추가/수정)
2. 대상 클래스와 의존 클래스(Repository, Entity, 예외/에러코드, DTO)를 읽는다
3. `docs/api/` 에 해당 API 명세가 있으면 기대 동작의 기준으로 삼는다. (코드와 다르면 ⚠️ 표시)
4. public 메서드마다 아래 "케이스 표 형식"으로 테스트 케이스를 작성한다. 불명확한 동작은 ❓ 결정 필요로 표시한다

### 검토 (사람)

5. 사람이 케이스 표를 검토하고 ❓ / ⚠️ 항목에 답한다

### 작성 (test-writer)

6. 승인된 케이스 표대로 아래 작성 규칙에 맞춰 테스트 코드를 작성한다.
7. `./gradlew testagent --tests "*클래스명"` 으로 실행하고, 실패하면 테스트 코드만 수정한다.
    - main 코드 버그로 보이면 해당 테스트에 `@Disabled("사유")` 를 붙이고 PR에 보고한다.
8. 다 쓴 뒤 작성 규칙을 하나씩 대조해 빠진 것이 없는지 확인한다.

---

## 작성 규칙

### 위치

- main과 **같은 패키지**에 둔다: `src/testagent/java/com/kimleewontech/...`
    - 예) `src/main/java/com/kimleewontech/product/AdminProductService.java`
      -> `src/testagent/java/com/kimleewontech/product/AdminProductServiceTest.java`
- 다른 패키지에 두지 않는다: `src/testagent/java/agent/...`
- 파일명은 `대상클래스명 + Test`:
    - 예시) `AdminProductServiceTest`
- 실행: `./gradlew testagent --tests "*클래스명"`

### 테스트 종류

- Service는 단위 테스트로 작성한다: `@ExtendWith(MockitoExtension.class)` + `@InjectMocks` / `@Mock`
    - 확인할 것: 비즈니스 로직, 예외, 상태 변경
- Controller는 슬라이스 테스트로 작성한다: `@WebMvcTest(XxxController.class)` + `@MockitoBean`
    - 확인할 것: 상태 코드, 응답 필드, 검증 실패(400), 인증/권한
- 외부 연동(PortOne, S3)은 Mock 처리하고 실제로 호출하지 않는다.

### 환경 주의사항

- Spring Boot 4.x 기준으로 작성한다.
- `@MockBean` X -> `@MockitoBean` 사용 (`org.springframework.test.context.bean.override.mockito`)
- `@WebMvcTest` import: `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest`
- 테스트 DB가 없다: `@SpringBootTest`, `@DataJpaTest` 사용 금지
- 시간은 UTC 기준으로 작성한다

### 네이밍

- `@DisplayName` 은 한글, "~하면 ~한다" 형식:
    - 예시) `재고가 부족하면 주문 생성에 실패한다`
- `@DisplayName("테스트1")`, `@DisplayName("성공")` 처럼 내용 없는 이름 X
- 메서드명은 `메서드명_조건_결과`: `createOrder_outOfStock_throwsException`

### 테스트 구조

- 모든 테스트에 `// given`, `// when`, `// then` 주석을 단다.
- BDDMockito를 사용한다: `when(...).thenReturn(...)` X -> `given(...).willReturn(...)` 사용
- 호출 검증: `verify(mock).method()` X → `then(mock).should().method()` 사용
- 예외는 타입과 에러 코드까지 검증한다:
  `assertThatThrownBy(...).isInstanceOf(...).extracting("errorCode").isEqualTo(...)`

### 필수 케이스

- public 메서드마다 아래 케이스를 모두 포함한다.
    1. 성공 케이스
    2. 예외(throw)마다 1개씩
    3. 경계값 (null, 0, 빈 리스트, 최대값)
    4. Controller: 인증 없음(401) / 권한 없음(403) — 해당되는 경우
- 금지된 방식(실제 DB, 실제 외부 호출)이 필요한 케이스는 계획하지 않는다.

### 케이스 표 형식

- 계획 단계에서는 아래 표 형식(# | DisplayName | Given | Then)을 그대로 따른다.
- 코드만으로 기대 동작을 알 수 없으면 Then 칸에 `❓ 결정 필요` 라고 적는다.
- 명세와 코드가 다르면 Then 칸에 `⚠️` 와 차이점을 적는다.
- 표 아래에 필요한 Mock 목록과 범위 밖 항목(어느 테스트 클래스에서 다룰지)을 적는다.

| # | DisplayName           | Given              | Then                                |
|---|-----------------------|--------------------|-------------------------------------|
| 1 | 상품 상태를 SOLDOUT으로 변경한다 | ON_SALE 상품 존재      | status = SOLDOUT                    |
| 2 | 존재하지 않는 상품이면 예외가 발생한다 | findById -> empty  | ProductException(PRODUCT_NOT_FOUND) |
| 3 | 같은 상태로 변경하면 ???       | ON_SALE -> ON_SALE | ❓ 결정 필요: 예외? 무시?                    |

### 금지 사항

- record, setter 사용 X → 엔티티는 빌더/정적 팩토리로 생성한다.
- `ReflectionTestUtils.setField` 는 DB/JPA가 채우는 값(id, createdAt, updatedAt)에만 사용한다
- assert 없는 테스트, mock 호출만 검증하고 결과를 확인하지 않는 테스트 X
- 승인된 계획에 없는 케이스를 임의로 추가하지 않는다.