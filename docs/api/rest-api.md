# pona REST API

[api-list.md](api-list.md)의 MVP 항목을 REST API로 설계한 문서입니다. "이후" 항목은 다루지 않습니다.

- 구매자 18개, 어드민 19개, 합계 37개
- **변경 필요**: 이미 구현된 코드를 고쳐야 하는 부분입니다. 표시가 없는 구현된 API는 현재 코드와 같습니다.

## 1. 공통 규칙

### 경로와 메서드

| 규칙 | 예 |
|---|---|
| 리소스는 복수형, 단어는 `-`로 연결 | `/products`, `/cart-items` |
| 로그인한 본인은 `me` | `/members/me` |
| 어드민 전용은 `/admin` prefix | `/admin/products` |
| `GET` 조회, `POST` 생성, `PUT` 보낸 내용으로 전체 교체, `PATCH` 일부 변경, `DELETE` 삭제 | `PUT /admin/categories/{categoryId}` |
| 생성·수정·삭제로 표현하기 어려운 동작은 `POST` + 동사 | `/auth/login`, `/orders/{orderNumber}/cancel` |

- 주문은 숫자 ID 대신 문자열 `orderNumber`로만 식별합니다. PG에도 같은 값을 보냅니다.
- gateway는 경로에 `%`, `;`, `\`, `//`가 있거나 경로 구간이 `.`, `..`이면 404로 거부합니다. 경로 변수에는 숫자, 영문, `-`만 씁니다. 검색어는 쿼리로 받습니다.

### 인증

| 구분 | 확인 방법 |
|---|---|
| 공개 | 확인하지 않음 |
| 회원 | `Authorization: Bearer {accessToken}`. 관리자도 사용 가능 |
| 관리자 | 회원과 같고 토큰의 역할이 `ADMIN`이어야 함 |
| refresh 토큰 | 요청 본문의 `refreshToken`. gateway에서는 공개 경로 |

### gateway 라우팅

gateway는 등록한 메서드와 경로만 전달하며 경로를 바꾸지 않습니다.

| 경로 | 서비스 |
|---|---|
| `/members`, `/members/me/**`, `/auth/*` | member |
| `/categories`, `/products/**`, `/admin/categories/**`, `/admin/products/**`, `/admin/skus/**`, `/admin/images` | product |
| `/cart-items/**`, `/orders/**`, `/admin/orders/**` | order |
| `/payments` | payment |

`**`는 표기를 줄인 것입니다. 실제로는 아래 API마다 메서드와 경로를 하나씩 등록합니다.

검사 순서는 모호한 경로 404, 인증 실패 401, 관리자 권한 없음 403, 등록되지 않은 경로 404입니다. 그래서 토큰 없이 등록되지 않은 경로를 부르면 401입니다.

변경 필요:

- 새 API의 라우트를 등록하고, order와 payment 서비스 주소를 설정에 추가합니다.
- `POST /auth/logout`, `GET /categories`를 공개 경로에 추가합니다.
- 토큰의 `role` 클레임을 읽어 `/admin/**`은 `ADMIN`이 아니면 403으로 거부합니다. `role`이 없는 기존 토큰은 `MEMBER`로 봅니다.
- 지금은 `X-Member-Id`만 전달합니다. `X-Member-Role`도 전달하고, 클라이언트가 보낸 값은 `X-Member-Id`처럼 제거합니다. `Connection` 헤더에 적힌 이름을 지울 때도 두 헤더는 남깁니다.
- 서비스는 `/admin/**` 요청에서 두 헤더를 다시 확인하고, 하나라도 없거나 역할이 `ADMIN`이 아니면 403으로 거부합니다. 이 헤더를 믿을 수 있도록 서비스는 지금처럼 클러스터 안에서만 열고(`ClusterIP`) 외부 요청은 gateway로만 받습니다.

### 성공 응답

HTTP 상태는 생성과 삭제를 포함해 모두 200입니다(현재 코드와 동일). 아래 API 표의 "응답"은 `data` 안의 필드입니다.

```json
{ "code": "200.1", "message": "ok", "data": { } }
```

- 돌려줄 값이 없으면 `data` 없이 `code`, `message`만 보냅니다(`NoDataResponse`). 표에는 "없음"으로 적습니다.
- 페이지가 없는 목록은 `data.items`에 담습니다.

### 에러 응답

```json
{ "code": "PRODUCT_NOT_FOUND", "message": "상품을 찾을 수 없습니다", "status": 404 }
```

공통 에러는 다음과 같고, API 표에는 그 API에만 있는 에러를 적습니다.

| 상태 | 코드 | 발생 | 현재 |
|---|---|---|---|
| 400 | `INVALID_INPUT` | 필수값 누락, 형식·범위 오류 | 있음 |
| 401 | `UNAUTHORIZED` | access 토큰이 없거나 유효하지 않음 | 있음(gateway) |
| 403 | `FORBIDDEN` | 관리자 권한 없음 | 추가 |
| 404 | `NOT_FOUND` | 모호하거나 등록되지 않은 경로 | 있음(gateway) |
| 502 | `BAD_GATEWAY` | 서비스에 연결할 수 없음. 서비스 사이 호출 실패에도 사용 | 있음(gateway) |
| 504 | `GATEWAY_TIMEOUT` | 서비스 응답이 10초를 넘김 | 있음(gateway) |

변경 필요: product에는 요청 본문 검증 실패와 JSON 파싱 실패 처리가 없습니다. 본문을 받는 API를 추가할 때 member처럼 `INVALID_INPUT`으로 응답하게 합니다.

### 페이지네이션

기존 `GET /products`와 같습니다.

| 구분 | 필드 |
|---|---|
| 쿼리 | `page`(0부터, 기본 0), `size`(1~100, 기본 20) |
| 응답 | `items`, `page`, `size`, `totalElements`, `totalPages` |

- 유효한 `page`가 마지막 페이지를 넘으면 빈 `items`를 반환합니다. `page`나 `size`가 범위를 벗어나거나 `page × size`가 2,147,483,647을 넘으면 400입니다.
- 상품과 SKU 목록은 `id` 내림차순(최신 등록순), 주문 목록은 `orderedAt`, `id` 내림차순입니다.
- 표에서 "페이지"는 이 쿼리와 응답을 뜻합니다.

### 값 형식

| 값 | 형식 |
|---|---|
| ID | 정수(long) |
| 금액 | 원 단위 정수(long). 소수점과 통화 코드 없음 |
| 시각 | ISO 8601 UTC. 예: `2026-12-24T03:00:00Z`. 화면에서 한국 시간으로 변환 |
| 상태 | 대문자 문자열. 예: `ON_SALE` |
| 값 없음 | `null`. 표에서는 타입 뒤에 `?`로 표시. 요청에서는 생략 가능하다는 뜻 |

기존 `refreshToken`만 예외로, 갱신 응답에서는 `null` 대신 필드를 생략합니다.

### 수정 충돌 방지

상품, 옵션, SKU, 재고는 상품 하나의 `products.version`을 함께 씁니다.

1. A-06 또는 A-14에서 `version`을 받습니다.
2. 수정 요청 본문에 그 `version`을 보냅니다.
3. 현재 값과 다르면 409 `VERSION_CONFLICT`로 거부합니다. 같으면 수정하고 1 늘린 `version`을 응답합니다.

주문의 재고 확보와 복구는 `version`을 바꾸지 않습니다. 재고는 0 미만이 되지 않는 조건으로만 증감합니다.

### 중복 요청 방지

| 동작 | 기준 | 같은 요청이 다시 오면 |
|---|---|---|
| 주문 생성 | `Idempotency-Key` 헤더(UUID, 필수). 회원별로 고유하며 주문에 저장 | 새 주문을 만들지 않고 기존 주문을 현재 상태로 응답. 본문이 다르면 409 `IDEMPOTENCY_KEY_REUSED` |
| 결제 승인 | `orderNumber` + `paymentKey`. 주문 하나에 승인은 한 번 | 이미 승인됐으면 기존 결과를 응답. 결과를 모르면 같은 `paymentKey`로 PG 상태를 조회해 확정 |
| 취소·환불 | `orderNumber`. 환불은 주문당 한 건 | 이미 취소됐으면 현재 상태를 응답. 재고도 한 번만 복구. 환불 결과를 모르면 같은 환불 건을 PG에서 조회해 확정 |

## 2. 구매자 API

### 회원

| ID | 메서드·경로 | 인증 | 요청 | 응답 | 에러 |
|---|---|---|---|---|---|
| B-01 | `POST /members` | 공개 | `email` string 필수(255자 이하)<br>`password` string 필수(8자 이상, UTF-8 72바이트 이하)<br>`name` string 필수(1~50자) | 없음 | 409 `DUPLICATE_EMAIL` |
| B-02 | `POST /auth/login` | 공개 | `email` string 필수<br>`password` string 필수 | `accessToken` string<br>`tokenType` string(`Bearer`)<br>`expiresIn` long(초)<br>`refreshToken` string | 401 `INVALID_CREDENTIALS` |
| B-03 | `POST /auth/refresh` | refresh 토큰 | `refreshToken` string 필수 | `accessToken`, `tokenType`, `expiresIn` | 401 `INVALID_REFRESH_TOKEN` |
| B-04 | `POST /auth/logout` | refresh 토큰 | `refreshToken` string 필수 | 없음 | 401 `INVALID_REFRESH_TOKEN`(위조, 만료) |
| B-05 | `GET /members/me` | 회원 | 없음 | `id` long<br>`email` string<br>`name` string<br>`role` `MEMBER`\|`ADMIN`<br>`createdAt` 시각 | 404 `MEMBER_NOT_FOUND`(탈퇴) |
| B-06 | `POST /members/me/withdraw` | 회원 | `password` string 필수 | 없음 | 400 `PASSWORD_MISMATCH`<br>404 `MEMBER_NOT_FOUND` |

- B-01:
  - 이메일은 앞뒤 공백을 없애고 소문자로 바꿔 저장합니다. 이름도 앞뒤 공백을 없애며, 글자나 숫자가 하나 이상 있어야 합니다.
  - 역할은 항상 `MEMBER`이고 요청으로 정할 수 없습니다.
  - **변경 필요**: 공백뿐인 비밀번호를 400으로 거부합니다. 지금은 가입되지만 로그인에서 400이 됩니다.
- B-02: 이메일이나 비밀번호가 비었거나 공백뿐이면 400입니다. 이메일 형식이 틀리거나 비밀번호가 72바이트를 넘으면 계정이 없을 때처럼 401입니다.
- B-02, B-03 **변경 필요**(요청·응답은 그대로):
  - access 토큰에 `role` 클레임을 넣습니다.
  - B-02는 refresh 토큰의 해시와 만료 시각을 세션으로 저장합니다. 같은 초에 두 번 로그인하면 지금은 같은 토큰이 나오므로 고유 값(`jti`)도 넣습니다.
  - B-03은 저장된 세션이 없거나 폐기됐으면 거부하고, 현재 역할을 다시 읽습니다. 배포 전에 발급한 refresh 토큰은 세션이 없어 다시 로그인해야 합니다.
- B-04: 이미 폐기한 토큰이면 200을 응답합니다.
- B-06: 401을 쓰면 클라이언트가 토큰 만료로 오해하므로 비밀번호 불일치는 400입니다. 본문이 필요해 `DELETE` 대신 `POST`를 씁니다. 계정, 모든 세션, 장바구니를 삭제하고 주문·결제 기록은 남깁니다.

### 카테고리, 상품

| ID | 메서드·경로 | 인증 | 요청 | 응답 | 에러 |
|---|---|---|---|---|---|
| B-14 | `GET /categories` | 공개 | 없음 | `items[]`: `id` long, `name` string, `sortOrder` int, `children[]`(같은 구조, 최대 3단계) | - |
| B-15 | `GET /products` | 공개 | 쿼리: `categoryId` long?, `keyword` string?(상품명 부분 일치), 페이지 | 페이지. `items[]`: `id` long, `categoryId` long, `name` string, `price` long, `imageUrl` string?, `soldOut` boolean | - |
| B-16 | `GET /products/{productId}` | 공개 | 없음 | `id`, `categoryId`, `name`, `description`<br>`imageUrls[]` string<br>`optionGroups[]`: `id`, `name`, `values[]`(`id`, `name`, `imageUrl`?, `colorCode`?)<br>`skus[]`: `id`, `price`, `soldOut`, `optionValueIds[]` | 404 `PRODUCT_NOT_FOUND` |

- B-14: 같은 상위 카테고리 안에서 `sortOrder`, `id` 오름차순입니다.
- B-15, B-16 노출 기준: 상품과 SKU가 모두 `ON_SALE`인 것만 보여줍니다. 재고가 0인 SKU는 `soldOut`이고, 보이는 SKU가 모두 `soldOut`이면 상품도 `soldOut`입니다.
- B-15 **변경 필요**:
  - `product_options` 대신 `product_skus`로 조회합니다. 판매 중 SKU가 없는 상품은 제외합니다.
  - `price`는 구매 가능한 SKU의 최저가입니다. 모두 품절이면 판매 중 SKU의 최저가입니다.
  - `categoryId`를 지정하면 하위 카테고리의 상품도 포함합니다. 없는 카테고리는 지금처럼 빈 목록입니다.
  - `imageUrl`, `soldOut`을 추가합니다. 정렬은 지금처럼 최신 등록순입니다.
- B-16 **변경 필요**:
  - 기존 `options[]`(`id`, `name`, `price`)를 없애고 `optionGroups[]`, `skus[]`로 바꿉니다. 기존 응답을 쓰는 클라이언트는 함께 고쳐야 합니다.
  - `imageUrls`를 추가합니다.
  - 판매 중 SKU와 그 SKU가 쓰는 옵션값만 보여줍니다. 판매 중 SKU가 없으면 404입니다.
  - 옵션이 없는 상품은 `optionGroups`가 비어 있고 `skus`는 `optionValueIds`가 빈 1개입니다.

### 장바구니

| ID | 메서드·경로 | 인증 | 요청 | 응답 | 에러 |
|---|---|---|---|---|---|
| B-17 | `GET /cart-items` | 회원 | 없음 | `items[]`: `skuId` long, `productId` long, `productName` string, `optionText` string?(예: `01호 / 50ml`), `imageUrl` string?, `price` long(현재 가격), `quantity` int, `availability` | - |
| B-18 | `POST /cart-items` | 회원 | `skuId` long 필수<br>`quantity` int 필수(1~99) | `skuId`, `quantity`(합산 결과) | 400 `INVALID_INPUT`(합산 99 초과)<br>409 `SKU_NOT_AVAILABLE` |
| B-19 | `PATCH /cart-items/{skuId}` | 회원 | `quantity` int 필수(1~99) | `skuId`, `quantity` | 404 `CART_ITEM_NOT_FOUND` |
| B-20 | `DELETE /cart-items` | 회원 | 쿼리: `skuIds` long 목록 필수(예: `?skuIds=1,2`) | 없음 | - |

- `availability`: `AVAILABLE`(구매 가능), `INSUFFICIENT_STOCK`(재고가 담은 수량보다 적음), `UNAVAILABLE`(판매 중지 또는 숨긴 상품)
- `SKU_NOT_AVAILABLE`은 SKU가 없거나 판매 중이 아닐 때입니다. 담을 때는 재고를 확인하지 않고 B-17에서 보여주고 B-21에서 막습니다.
- B-20은 장바구니에 없는 SKU를 무시합니다. 장바구니에서 주문했으면 결제가 끝난 뒤 클라이언트가 B-20으로 주문한 SKU를 지웁니다. 바로 구매에서는 호출하지 않습니다. 서버는 둘을 구분하지 않습니다.

### 주문

| ID | 메서드·경로 | 인증 | 요청 | 응답 | 에러 |
|---|---|---|---|---|---|
| B-21 | `POST /orders` | 회원 | 헤더: `Idempotency-Key` 필수<br>`items[]` 필수(1~100개, SKU 중복 불가): `skuId` long 필수, `quantity` int 필수(1~99)<br>`shippingAddress` 필수: `recipientName` string 필수, `phone` string 필수, `zipCode` string 필수, `address1` string 필수, `address2` string?, `deliveryMemo` string? | `orderNumber` string<br>`status`(새 주문은 `PENDING_PAYMENT`, 재요청이면 현재 상태)<br>`itemsAmount` long<br>`shippingFee` long<br>`totalAmount` long<br>`paymentDueAt` 시각 | 404 `MEMBER_NOT_FOUND`(탈퇴)<br>409 `SKU_NOT_AVAILABLE`<br>409 `INSUFFICIENT_STOCK`<br>409 `IDEMPOTENCY_KEY_REUSED`<br>409 `ORDER_CREATION_EXPIRED` |
| B-22 | `GET /orders` | 회원 | 쿼리: 페이지 | 페이지(최신순). `items[]`: `orderNumber`, `status`, `orderedAt`, `title` string(예: `쿠션 외 2건`), `imageUrl`?, `totalAmount` | - |
| B-23 | `GET /orders/{orderNumber}` | 회원 | 없음 | 아래 "주문 상세" | 404 `ORDER_NOT_FOUND` |
| B-24 | `POST /orders/{orderNumber}/cancel` | 회원 | `reason` string?(200자 이하) | `orderNumber`, `status`(`CANCELED`), `refund`? | 404 `ORDER_NOT_FOUND`<br>409 `ORDER_NOT_CANCELABLE`<br>409 `PAYMENT_IN_PROGRESS` |

- 남의 주문은 없는 주문과 똑같이 404로 응답합니다.
- B-21: 결제 기한은 30분입니다. 금액은 서버의 현재 가격으로 계산하고, 배송비는 정책을 정할 때까지 0입니다. 처리 순서는 아래 "주문 생성과 재고 확보"에 있습니다.
- B-24:
  - 결제 전이면 재고만 복구하고, 결제 후면 전액 환불합니다. 승인이 진행 중이면 409 `PAYMENT_IN_PROGRESS`입니다.
  - 환불이 끝나지 않아도 주문은 취소됩니다. PG가 거절해 실패가 확정된 때만 `refund.status`가 `FAILED`이고, 관리자가 A-20으로 다시 시도합니다.
  - 타임아웃처럼 결과를 모르면 `IN_PROGRESS`로 두고 payment가 같은 환불 건을 주기적으로 조회해 확정합니다. 요청이 PG에 닿지 않은 것으로 확인되면 같은 환불 건으로 다시 요청합니다.
  - order는 취소와 환불 필요 여부를 한 트랜잭션으로 저장하고, payment에 전달하지 못한 환불은 같은 주문번호로 다시 전달합니다. A-20도 같습니다. 취소 저장 직후 중단된 경우를 구현 테스트에 포함합니다.

#### 주문 생성과 재고 확보

1. order가 회원과 `Idempotency-Key`로 기존 주문을 찾습니다. 있으면 새로 만들지 않고 그 주문으로 응답하거나 3번부터 이어서 처리합니다. 단, 결제 기한이 지난 "생성 중" 주문은 이어서 처리하지 않고 409 `ORDER_CREATION_EXPIRED`로 응답합니다.
2. 없으면 product에서 상품과 SKU가 모두 `ON_SALE`인지 확인하고 가격을 받습니다. 주문번호와 함께 주문 당시 상품명, 옵션, 가격, 이미지, 배송지, 주문자 이름·이메일을 "생성 중"으로 저장합니다. 회원과 키는 유니크라서 동시에 요청해도 주문은 하나입니다.
3. product가 판매 상태를 다시 확인하고 모든 SKU의 재고 차감과 주문번호별 확보 기록을 한 트랜잭션으로 저장합니다. 하나라도 안 되면 아무것도 차감하지 않습니다. 이미 확보한 주문번호면 다시 차감하지 않고 성공으로 응답합니다.
4. 확보에 성공하면 아직 "생성 중"인 주문만 `PENDING_PAYMENT`로 바꿉니다. 판매 중지나 재고 부족이면 "생성 실패"로 끝내고, 같은 키의 재요청에도 같은 에러를 응답합니다. 다시 주문하려면 새 키를 씁니다.

- 502나 504를 받으면 클라이언트는 같은 키로 다시 요청합니다. 확보가 주문번호당 한 번이라 처리 중에 다시 와도 안전합니다.
- 생성 실패, 취소, 만료 때는 주문번호로 재고 확보를 해제합니다. 복구는 한 번만 하고, 해제한 주문번호로는 다시 확보할 수 없습니다. 해제 호출이 실패하면 order가 성공할 때까지 다시 시도합니다.
- 결제 기한까지 "생성 중"인 주문은 생성 실패로 바꾸고 해제합니다. 같은 키로 다시 요청하면 409 `ORDER_CREATION_EXPIRED`이며, 새 키로 주문해야 합니다. "생성 중"과 "생성 실패"는 내부 상태라서 조회 API에 나오지 않고, 결제와 취소에서는 없는 주문으로 봅니다.

#### 주문 상태

| 상태 | 뜻 | 다음 상태 |
|---|---|---|
| `PENDING_PAYMENT` | 결제 대기 | `PAID`, `CANCELED` |
| `PAID` | 결제 완료 | `PREPARING`, `CANCELED` |
| `PREPARING` | 상품 준비 | `SHIPPING`, `CANCELED` |
| `SHIPPING` | 배송 중 | `DELIVERED` |
| `DELIVERED` | 배송 완료 | 없음 |
| `CANCELED` | 취소(결제 기한 만료 포함) | 없음 |

- order는 결제 기한이 지났고, `PENDING_PAYMENT`이며, 승인이 진행 중이 아닌 주문만 주기적으로 취소하고 재고를 복구합니다. 승인이 진행 중인 주문은 결과가 확정될 때까지 건너뜁니다.
- 상태는 현재 상태를 조건으로 변경합니다. 출고와 취소가 겹치면 먼저 처리된 쪽만 성공합니다.

#### 주문 상세

B-23과 A-18이 함께 쓰는 응답입니다.

| 필드 | 내용 |
|---|---|
| `orderNumber`, `status`, `orderedAt`, `paymentDueAt` | 주문 기본 정보 |
| `items[]` | `skuId`, `productId`, `productName`, `optionText`?, `imageUrl`?, `price`, `quantity`. 모두 주문 당시 값 |
| `itemsAmount`, `shippingFee`, `totalAmount` | 금액 |
| `shippingAddress` | B-21 요청과 같은 구조 |
| `payment`? | `status`(`IN_PROGRESS`, `APPROVED`), `method` string?, `approvedAt`? |
| `delivery`? | `carrier` string, `trackingNumber` string, `shippedAt`, `deliveredAt`? |
| `cancellation`? | `type`(`MEMBER`, `ADMIN`, `EXPIRED`), `reason` string?, `canceledAt` |
| `refund`? | `status`(`IN_PROGRESS`, `COMPLETED`, `FAILED`), `amount` long, `completedAt`? |

### 결제

| ID | 메서드·경로 | 인증 | 요청 | 응답 | 에러 |
|---|---|---|---|---|---|
| B-26 | `POST /payments` | 회원 | `orderNumber` string 필수<br>`paymentKey` string 필수(결제창 인증 후 PG가 준 값)<br>`amount` long 필수 | `orderNumber`<br>`status`(`APPROVED`)<br>`method` string<br>`amount` long<br>`approvedAt` 시각 | 400 `PAYMENT_AMOUNT_MISMATCH`<br>402 `PAYMENT_DECLINED`<br>404 `ORDER_NOT_FOUND`<br>409 `ORDER_NOT_PAYABLE`<br>409 `PAYMENT_IN_PROGRESS`<br>502 `PG_ERROR` |

- PG가 정해지지 않아 `paymentKey`와 `method` 값은 임시입니다.
- `amount`는 저장된 `totalAmount`와 비교만 하고, PG에는 저장된 금액으로 승인을 요청합니다.
- `ORDER_NOT_PAYABLE`은 같은 `paymentKey`로 승인된 적이 없고, 취소·만료됐거나 다른 `paymentKey`로 이미 결제된 주문입니다. `PAYMENT_IN_PROGRESS`는 다른 `paymentKey`의 승인이 진행 중일 때입니다.
- `PAYMENT_DECLINED`면 주문은 결제 대기로 남고, 기한 안에 새 결제로 다시 시도할 수 있습니다.
- `PG_ERROR`, `BAD_GATEWAY`, `GATEWAY_TIMEOUT`은 승인 여부를 알 수 없는 상태입니다. 클라이언트는 같은 요청을 다시 보냅니다.

#### 승인 처리 순서

1. 첫 요청과 재요청 모두 로그인한 회원 ID와 `orderNumber`로 주문을 먼저 찾습니다. 없거나 남의 주문이면 404이며, 금액 비교와 기존 결제 결과 확인은 그다음입니다. 금액이 맞고 같은 `paymentKey`로 이미 승인됐으면 이후 주문이 취소됐더라도 기존 승인 결과를 200으로 응답합니다. 현재 취소·환불 상태는 B-23에서 확인합니다.
2. 새 승인이면 PG를 부르기 전에 order가 주문에 `paymentKey`와 승인 진행 중을 기록합니다. `PENDING_PAYMENT`이고 결제 기한 안이며 진행 중인 승인이 없을 때만 되는 조건부 변경입니다. 취소와 만료도 같은 주문 행을 조건부로 바꾸므로 먼저 처리된 쪽만 성공합니다.
3. PG의 승인 또는 조회 결과에서 주문번호, `paymentKey`, 금액이 저장값과 모두 같을 때만 `PAID`로 바꿉니다. 다르면 `PG_ERROR`로 응답하고 진행 중으로 둔 채 운영자가 확인합니다.
4. 거절이나 결제 키 만료처럼 승인되지 않은 것이 확정되면 진행 중을 풉니다. 결과를 모르면 그대로 두고, 같은 요청이 다시 오거나 payment의 주기 작업이 돌 때 같은 `paymentKey`로 PG를 조회해 확정합니다. 주문에 결과를 반영하지 못했을 때도 주기 작업이 다시 반영합니다.

## 3. 어드민 API

모두 관리자 인증입니다. 로그인·갱신·로그아웃은 B-02~B-04, 카테고리 조회는 B-14를 씁니다. 로그인한 계정이 관리자인지는 B-05의 `role`로 확인합니다.

### 카테고리

| ID | 메서드·경로 | 요청 | 응답 | 에러 |
|---|---|---|---|---|
| A-02 | `POST /admin/categories` | `parentId` long?(없으면 최상위)<br>`name` string 필수(1~50자)<br>`sortOrder` int 필수(0 이상) | `id` long | 404 `CATEGORY_NOT_FOUND`(상위)<br>409 `INVALID_CATEGORY_PARENT`<br>409 `DUPLICATE_CATEGORY_NAME` |
| A-03 | `PUT /admin/categories/{categoryId}` | A-02와 같음 | `id` | A-02와 같음 |
| A-04 | `DELETE /admin/categories/{categoryId}` | 없음 | 없음 | 404 `CATEGORY_NOT_FOUND`<br>409 `CATEGORY_IN_USE`(하위 카테고리나 상품 있음) |

- `INVALID_CATEGORY_PARENT`: 상위가 자기 자신이나 자기 하위이거나, 상위에 상품이 있거나, 하위 트리까지 합쳐 3단계를 넘는 경우입니다. 이유는 `message`로 구분합니다.
- 이름은 같은 상위 카테고리 안에서만 중복될 수 없습니다.
- A-02~A-04와 상품의 카테고리 배정(A-07, A-08)은 카테고리 전체에 대한 잠금 하나를 잡고 검사와 저장을 함께 처리합니다. 외래 키만으로는 하위 카테고리 생성과 상품 배정이 겹치는 것을 막을 수 없습니다.

### 상품, 옵션, SKU

| ID | 메서드·경로 | 요청 | 응답 | 에러 |
|---|---|---|---|---|
| A-05 | `GET /admin/products` | 쿼리: `categoryId` long?(하위 포함), `status` `ON_SALE`\|`HIDDEN`?, `keyword` string?, 페이지 | 페이지. `items[]`: `id`, `categoryId`, `name`, `status`, `price` long?(판매 중 SKU 최저가), `imageUrl`?, `stock` long(SKU 재고 합계) | - |
| A-06 | `GET /admin/products/{productId}` | 없음 | `id`, `version` long, `categoryId`, `name`, `description`, `status`<br>`images[]`: `key`, `url`<br>`optionGroups[]`: `id`, `name`, `values[]`(`id`, `name`, `imageUrl`?, `colorCode`?)<br>`skus[]`: `id`, `skuCode`, `price`, `status`, `stock` int, `optionValueIds[]` | 404 `PRODUCT_NOT_FOUND` |
| A-07 | `POST /admin/products` | 아래 "상품 등록 요청" | `id`, `version` | 404 `CATEGORY_NOT_FOUND`<br>409 `CATEGORY_NOT_LEAF`<br>409 `DUPLICATE_SKU_CODE` |
| A-08 | `PATCH /admin/products/{productId}` | `version` long 필수<br>`categoryId` long 필수<br>`name` string 필수(1~255자)<br>`description` string 필수<br>`imageKeys[]` string 필수(빈 목록 가능) | `id`, `version` | 404 `PRODUCT_NOT_FOUND`<br>404 `CATEGORY_NOT_FOUND`<br>409 `CATEGORY_NOT_LEAF`<br>409 `VERSION_CONFLICT` |
| A-09 | `PUT /admin/products/{productId}/status` | `version` long 필수<br>`status` `ON_SALE`\|`HIDDEN` 필수 | `id`, `version` | 404 `PRODUCT_NOT_FOUND`<br>409 `VERSION_CONFLICT` |
| A-10 | `PUT /admin/products/{productId}/option-groups` | `version` long 필수<br>`optionGroups[]` 필수: `id` long 필수, `name` string 필수(1~50자), `values[]` 필수(`id` long?, `name` string 필수(1~255자), `imageUrl` string?, `colorCode` string?) | `version`<br>`optionGroups[]`(A-06과 같은 구조) | 404 `PRODUCT_NOT_FOUND`<br>409 `VERSION_CONFLICT` |
| A-11 추가 | `POST /admin/products/{productId}/skus` | `version` long 필수<br>`skuCode` string 필수(1~50자)<br>`price` long 필수(1 이상)<br>`stock` int 필수(0 이상)<br>`status` `ON_SALE`\|`STOPPED` 필수<br>`optionValueIds[]` long 필수 | `id`, `version` | 404 `PRODUCT_NOT_FOUND`<br>409 `DUPLICATE_SKU_CODE`<br>409 `DUPLICATE_SKU_OPTIONS`<br>409 `VERSION_CONFLICT` |
| A-11 수정 | `PATCH /admin/skus/{skuId}` | `version` long 필수<br>`skuCode` string 필수(1~50자)<br>`price` long 필수(1 이상) | `id`, `version` | 404 `SKU_NOT_FOUND`<br>409 `DUPLICATE_SKU_CODE`<br>409 `VERSION_CONFLICT` |
| A-12 | `PUT /admin/skus/{skuId}/status` | `version` long 필수<br>`status` `ON_SALE`\|`STOPPED` 필수 | `id`, `version` | 404 `SKU_NOT_FOUND`<br>409 `VERSION_CONFLICT` |
| A-13 | `POST /admin/images` | `multipart/form-data`: `file` 필수(JPEG, PNG, WebP. 5MB 이하) | `key` string, `url` string | 413 `IMAGE_TOO_LARGE`<br>415 `UNSUPPORTED_IMAGE_TYPE` |

- A-08, A-11 수정: 표의 필드만 바꾸고 상태, 옵션, 재고는 그대로 둡니다. 표의 필드는 모두 보냅니다.
- A-08: `imageKeys`는 A-13이 돌려준 `key`를 보여줄 순서대로 보냅니다. 첫 장이 대표 이미지이고 목록에서 빠진 이미지는 연결이 끊깁니다.
- A-10:
  - 옵션 종류와 기존 옵션값은 모두 보내야 하며, 빠지면 400입니다. 삭제는 지원하지 않으므로 팔지 않을 조합은 A-12로 중지합니다.
  - 옵션 종류는 이름만 바꿀 수 있습니다. `id`가 없는 옵션값은 새로 추가합니다. `id`가 그 상품의 옵션 종류나 그 종류의 옵션값이 아니면 400입니다. 배열 순서가 옵션값의 표시 순서입니다.
  - 상품 안에서 종류 이름이, 종류 안에서 옵션값 이름이 겹치면 400입니다. A-07도 같습니다.
- A-11: `optionValueIds`는 그 상품의 옵션 종류마다 하나씩이어야 하며, 아니면 400입니다. 보내는 순서는 상관없습니다. 재고는 A-15로만 바꿉니다.
- A-07, A-11: 조합 중복은 `option_key`로 막습니다. 옵션값 ID를 숫자 오름차순으로 정렬해 `-`로 잇고, 옵션이 없으면 빈 문자열입니다.
- 옵션값의 `imageUrl`은 2048자 이하, `colorCode`는 `#RRGGBB` 형식(7자)입니다. A-07과 A-10에 똑같이 적용합니다.
- `skuCode`는 대문자로 저장하며 전체 상품에서 고유합니다.
- A-13: 파일 확장자가 아니라 내용으로 형식을 확인합니다. gateway 제한 시간 10초에는 업로드 시간도 포함됩니다. 옵션값에는 응답의 `url`을 씁니다. 우리 저장소 주소가 아닌 `imageUrl`은 400입니다.

#### 상품 등록 요청

| 필드 | 타입 | 필수 | 내용 |
|---|---|---|---|
| `categoryId` | long | 필수 | 하위 카테고리가 없는 카테고리만 가능 |
| `name` | string | 필수 | 1~255자 |
| `description` | string | 필수 | |
| `status` | `ON_SALE`\|`HIDDEN` | 필수 | |
| `imageKeys[]` | string | 필수 | A-08과 같음 |
| `optionGroups[]` | object | 필수 | 0~5개. 옵션이 없으면 빈 목록 |
| `optionGroups[].name` | string | 필수 | 1~50자 |
| `optionGroups[].values[]` | object | 필수 | 1개 이상. `name` 필수(1~255자), `imageUrl`?, `colorCode`?. 배열 순서가 표시 순서 |
| `skus[]` | object | 필수 | 1개 이상. 옵션이 없으면 정확히 1개(기본 SKU) |
| `skus[].skuCode`, `price`, `stock`, `status` | | 필수 | A-11 추가와 같음 |
| `skus[].optionValues[]` | string | 필수 | 아직 ID가 없으므로 옵션값 이름을 `optionGroups` 순서대로 하나씩. 조합 중복은 400 |

```json
{
  "categoryId": 12,
  "name": "커버 쿠션",
  "description": "...",
  "status": "HIDDEN",
  "imageKeys": ["products/a1.webp"],
  "optionGroups": [
    { "name": "색상", "values": [{ "name": "01호", "colorCode": "#F1D3B8" }, { "name": "02호" }] }
  ],
  "skus": [
    { "skuCode": "CUSHION-01", "price": 18000, "stock": 100, "status": "ON_SALE", "optionValues": ["01호"] },
    { "skuCode": "CUSHION-02", "price": 18000, "stock": 50, "status": "ON_SALE", "optionValues": ["02호"] }
  ]
}
```

옵션 종류를 5개로 제한한 것은 `product_skus.option_key`(104자)에 최대 20자리 ID가 5개까지 들어가기 때문입니다.

### 재고

| ID | 메서드·경로 | 요청 | 응답 | 에러 |
|---|---|---|---|---|
| A-14 | `GET /admin/skus` | 쿼리: `productId` long?, `keyword` string?(상품명 또는 SKU 코드), 페이지 | 페이지. `items[]`: `skuId`, `skuCode`, `productId`, `productName`, `optionText`?, `status`, `stock` int, `version` long(상품 버전) | - |
| A-15 | `POST /admin/skus/{skuId}/adjust-stock` | `version` long 필수<br>`delta` int 필수(0 제외. 입고 `10`, 차감 `-3`) | `skuId`, `stock`(변경 후), `version` | 404 `SKU_NOT_FOUND`<br>409 `INSUFFICIENT_STOCK`(변경 후 0 미만)<br>409 `VERSION_CONFLICT` |

- 같은 상품의 SKU는 버전을 함께 씁니다. A-15에 성공하면 화면에 있는 같은 상품의 다른 SKU에도 새 `version`을 적용합니다.
- A-15는 버전 비교·증가와 재고 증감을 한 트랜잭션으로 처리합니다. 실패하면 둘 다 바뀌지 않습니다.
- 응답을 못 받아 같은 요청을 다시 보내면 `VERSION_CONFLICT`가 되므로 두 번 더해지지 않습니다. 다만 이 에러만으로는 내 요청이 반영됐는지, 다른 관리자가 먼저 고쳤는지 알 수 없습니다. 클라이언트는 새 버전으로 자동 재시도하지 않고, 재고를 다시 조회해 관리자가 확인하게 합니다.

### 주문

| ID | 메서드·경로 | 요청 | 응답 | 에러 |
|---|---|---|---|---|
| A-17 | `GET /admin/orders` | 쿼리: `from` 시각?(이상), `to` 시각?(미만), `status`?, `orderer` string?(이름 또는 이메일 부분 일치), 페이지 | 페이지(최신순). `items[]`: `orderNumber`, `status`, `orderedAt`, `ordererName`, `title`, `totalAmount`, `refundStatus`? | - |
| A-18 | `GET /admin/orders/{orderNumber}` | 없음 | "주문 상세" + `orderer`: `memberId`, `name`, `email` | 404 `ORDER_NOT_FOUND` |
| A-19 | `PUT /admin/orders/{orderNumber}/status` | `status` `PREPARING`\|`SHIPPING`\|`DELIVERED` 필수<br>`carrier` string, `trackingNumber` string: `SHIPPING`이면 필수 | `orderNumber`, `status`, `delivery`? | 404 `ORDER_NOT_FOUND`<br>409 `INVALID_ORDER_STATUS` |
| A-20 | `POST /admin/orders/{orderNumber}/cancel` | `reason` string 필수(200자 이하) | `orderNumber`, `status`, `refund`? | 404 `ORDER_NOT_FOUND`<br>409 `ORDER_NOT_CANCELABLE`<br>409 `PAYMENT_IN_PROGRESS` |

- A-19: 주문 상태 표의 순서대로 한 단계씩만 바꿉니다. 현재와 같은 상태를 보내면 200을 응답하며, `SHIPPING`이면 운송장 정보를 새 값으로 정정합니다.
- A-20: 취소 조건은 B-24와 같습니다. 이미 취소됐고 `refund.status`가 `FAILED`인 주문에 다시 호출하면 환불만 재시도합니다. `FAILED`에서 `IN_PROGRESS`로 조건부로 바꾼 요청만 PG를 부릅니다. `IN_PROGRESS`나 `COMPLETED`면 PG에 다시 요청하지 않고 현재 상태를 응답합니다.
