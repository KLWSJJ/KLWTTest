# 테스트 코드 명세 작성 지침서

> 테스트 코드가 원본(Source of Truth)이다.
> 한글 @DisplayName 자체가 테스트 명세 역할을 한다.

---

## 언제 수정하나

- 새로운 service/controller 테스트를 추가했을 때
- 기존 테스트의 케이스가 변경/삭제될 때 (해당 테스트 코드를 수정)
- main 코드의 동작(예외, 상태 규칙 등)이 바뀌어 기존 테스트가 맞지 않을 때
- 테스트를 통과시키기 위해 `src/main/` 코드를 수정하지 않는다

---

## 작업 순서

### 계획 (test-planner)

1. `src/testagent/java/` 에 같은 클래스의 테스트가 이미 있는지 확인한다.
2. 대상 클래스와 의존 클래스(Repository, Entity, 예외/에러코드, DTO)를 읽는다
3. `docs/api/` 에 해당 API 명세가 있으면 기대 동작의 기준으로 삼는다
4. public 메서드마다 아래 "케이스 표 형식"으로 테스트 케이스를 작성한다. 불명확한 동작은 ❓로 표시해 질문한다.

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

- `src/testagent/java/com/kimleewontech/...` (main과 **같은 패키지**)
    - 예) `src/main/java/com/kimleewontech/product/AdminProductService.java`
      ->  `src/testagent/java/com/kimleewontech/product/AdminProductServiceTest.java`
- 실행: `./gradlew testagent --tests "*클래스명"`

### 테스트 종류

| 대상                  | 방식                                                               | 확인할 것                           |
|---------------------|------------------------------------------------------------------|---------------------------------|
| Service             | `@ExtendWith(MockitoExtension.class)` + `@InjectMocks` / `@Mock` | 비즈니스 로직, 예외, 상태 변경              |
| Controller          | `@WebMvcTest(XxxController.class)` + `@MockitoBean`              | 상태 코드, 응답 필드, 검증 실패(400), 인증/권한 |
| 외부 연동 (PortOne, S3) | Mock 처리                                                          | 실제 호출 X                         |

케이스 표 형식 (계뢱 단계)