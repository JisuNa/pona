# pona REST API

[api-list.md](api-list.md)의 MVP 항목을 REST API로 설계한 문서입니다. "이후" 항목은 다루지 않습니다.

- 구매자 8개, 어드민 14개, 합계 22개
- **변경 필요**: 이미 구현된 코드를 고쳐야 하는 부분입니다. 표시가 없는 구현된 API는 현재 코드와 같습니다.

## 1. 공통 규칙

### 경로와 메서드

| 규칙 | 예 |
|---|---|
| 리소스는 복수형, 단어는 `-`로 연결 | `/products`, `/option-groups` |
| 로그인한 본인은 `me` | `/members/me` |
| 어드민 전용은 `/admin` prefix | `/admin/products` |
| `GET` 조회, `POST` 생성, `PUT` 보낸 내용으로 전체 교체, `PATCH` 일부 변경, `DELETE` 삭제 | `PUT /admin/categories/{categoryId}` |
| 생성·수정·삭제로 표현하기 어려운 동작은 `POST` + 동사 | `/auth/login`, `/members/me/withdraw` |

- gateway는 경로에 `%`, `;`, `\`, `//`가 있거나 경로 구간이 `.`, `..`이면 404로 거부합니다. 경로 변수에는 숫자만 씁니다. 검색어는 쿼리로 받습니다.

### 인증

| 구분 | 확인 방법 |
|---|---|
| 공개 | 확인하지 않음 |
| 회원 | `Authorization: Bearer {accessToken}` |
| 관리자 | 미결. `members`에 역할 컬럼이 없어 판별 방법이 정해지지 않음 |
| refresh 토큰 | 요청 본문의 `refreshToken`. gateway에서는 공개 경로 |

### gateway 라우팅

gateway는 등록한 메서드와 경로만 전달하며 경로를 바꾸지 않습니다.

| 경로 | 서비스 |
|---|---|
| `/members`, `/members/me/**`, `/auth/*` | member |
| `/categories`, `/products/**` | product |
| `/admin/categories/**`, `/admin/products/**`, `/admin/skus/**` | product. 관리자 판별 방법이 정해진 뒤 등록 |

`**`는 표기를 줄인 것입니다. 실제로는 아래 API마다 메서드와 경로를 하나씩 등록합니다.

검사 순서는 모호한 경로 404, 인증 실패 401, 등록되지 않은 경로 404입니다. 그래서 토큰 없이 등록되지 않은 경로를 부르면 401입니다.

변경 필요:

- 새 API의 라우트를 등록합니다.
- `GET /categories`를 공개 경로에 추가합니다.

어드민 API는 관리자 판별 방법이 정해질 때까지 gateway에 등록하지 않습니다. 등록하면 로그인한 모든 회원이 부를 수 있기 때문입니다.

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

| 상태 | 코드 | 발생 |
|---|---|---|
| 400 | `INVALID_INPUT` | 필수값 누락, 형식·범위 오류 |
| 401 | `UNAUTHORIZED` | access 토큰이 없거나 유효하지 않음(gateway) |
| 404 | `NOT_FOUND` | 모호하거나 등록되지 않은 경로(gateway) |
| 502 | `BAD_GATEWAY` | 서비스에 연결할 수 없음(gateway) |
| 504 | `GATEWAY_TIMEOUT` | 서비스 응답이 10초를 넘김(gateway) |

변경 필요: product에는 요청 본문 검증 실패와 JSON 파싱 실패 처리가 없습니다. 본문을 받는 API를 추가할 때 member처럼 `INVALID_INPUT`으로 응답하게 합니다.

### 페이지네이션

기존 `GET /products`와 같습니다.

| 구분 | 필드 |
|---|---|
| 쿼리 | `page`(0부터, 기본 0), `size`(1~100, 기본 20) |
| 응답 | `items`, `page`, `size`, `totalElements`, `totalPages` |

- 유효한 `page`가 마지막 페이지를 넘으면 빈 `items`를 반환합니다. `page`나 `size`가 범위를 벗어나거나 `page × size`가 2,147,483,647을 넘으면 400입니다.
- 상품과 SKU 목록은 `id` 내림차순(최신 등록순)입니다.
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

1. A-05 또는 A-12에서 `version`을 받습니다.
2. 수정 요청 본문에 그 `version`을 보냅니다.
3. 현재 값과 다르면 409 `VERSION_CONFLICT`로 거부합니다. 같으면 수정하고 1 늘린 `version`을 응답합니다.

## 2. 구매자 API

### 회원

| ID | 메서드·경로 | 인증 | 요청 | 응답 | 에러 |
|---|---|---|---|---|---|
| B-01 | `POST /members` | 공개 | `email` string 필수(255자 이하)<br>`password` string 필수(8자 이상, UTF-8 72바이트 이하)<br>`name` string 필수(1~50자) | 없음 | 409 `DUPLICATE_EMAIL` |
| B-02 | `POST /auth/login` | 공개 | `email` string 필수<br>`password` string 필수 | `accessToken` string<br>`tokenType` string(`Bearer`)<br>`expiresIn` long(초)<br>`refreshToken` string | 401 `INVALID_CREDENTIALS` |
| B-03 | `POST /auth/refresh` | refresh 토큰 | `refreshToken` string 필수 | `accessToken`, `tokenType`, `expiresIn` | 401 `INVALID_REFRESH_TOKEN` |
| B-04 | `GET /members/me` | 회원 | 없음 | `id` long<br>`email` string<br>`name` string<br>`createdAt` 시각 | 404 `MEMBER_NOT_FOUND`(탈퇴) |
| B-05 | `POST /members/me/withdraw` | 회원 | `password` string 필수 | 없음 | 400 `PASSWORD_MISMATCH`<br>404 `MEMBER_NOT_FOUND` |

- B-01:
  - 이메일은 앞뒤 공백을 없애고 소문자로 바꿔 저장합니다. 이름도 앞뒤 공백을 없애며, 글자나 숫자가 하나 이상 있어야 합니다.
  - **변경 필요**: 공백뿐인 비밀번호를 400으로 거부합니다. 지금은 가입되지만 로그인에서 400이 됩니다.
- B-02: 이메일이나 비밀번호가 비었거나 공백뿐이면 400입니다. 이메일 형식이 틀리거나 비밀번호가 72바이트를 넘으면 계정이 없을 때처럼 401입니다.
- B-03 **변경 필요**(요청·응답은 그대로): 토큰의 회원이 `members`에 없으면 401 `INVALID_REFRESH_TOKEN`으로 거부합니다. 지금은 탈퇴한 회원도 갱신됩니다.
- B-05: 401을 쓰면 클라이언트가 토큰 만료로 오해하므로 비밀번호 불일치는 400입니다. 본문이 필요해 `DELETE` 대신 `POST`를 씁니다. `members` 행을 삭제하며, 이미 발급한 access 토큰은 만료까지 유효합니다.

### 카테고리, 상품

| ID | 메서드·경로 | 인증 | 요청 | 응답 | 에러 |
|---|---|---|---|---|---|
| B-08 | `GET /categories` | 공개 | 없음 | `items[]`: `id` long, `name` string, `sortOrder` int, `children[]`(같은 구조, 최대 3단계) | - |
| B-09 | `GET /products` | 공개 | 쿼리: `categoryId` long?, `keyword` string?(상품명 부분 일치), 페이지 | 페이지. `items[]`: `id` long, `categoryId` long, `name` string, `price` long, `soldOut` boolean | - |
| B-10 | `GET /products/{productId}` | 공개 | 없음 | `id`, `categoryId`, `name`, `description`<br>`optionGroups[]`: `id`, `name`, `values[]`(`id`, `name`, `imageUrl`?, `colorCode`?)<br>`skus[]`: `id`, `price`, `soldOut`, `optionValueIds[]` | 404 `PRODUCT_NOT_FOUND` |

- B-08: 같은 상위 카테고리 안에서 `sortOrder`, `id` 오름차순입니다.
- B-09, B-10 노출 기준: 상품과 SKU가 모두 `ON_SALE`인 것만 보여줍니다. 재고가 0인 SKU는 `soldOut`이고, 보이는 SKU가 모두 `soldOut`이면 상품도 `soldOut`입니다.
- B-09 **변경 필요**:
  - `product_options` 대신 `product_skus`로 조회합니다. 판매 중 SKU가 없는 상품은 제외합니다.
  - `price`는 구매 가능한 SKU의 최저가입니다. 모두 품절이면 판매 중 SKU의 최저가입니다.
  - `categoryId`를 지정하면 하위 카테고리의 상품도 포함합니다. 없는 카테고리는 지금처럼 빈 목록입니다.
  - `soldOut`을 추가합니다. 정렬은 지금처럼 최신 등록순입니다.
- B-10 **변경 필요**:
  - 기존 `options[]`(`id`, `name`, `price`)를 없애고 `optionGroups[]`, `skus[]`로 바꿉니다. 기존 응답을 쓰는 클라이언트는 함께 고쳐야 합니다.
  - 판매 중 SKU와 그 SKU가 쓰는 옵션값만 보여줍니다. 판매 중 SKU가 없으면 404입니다.
  - 옵션 종류는 `id` 오름차순, 옵션값은 `sortOrder` 오름차순입니다.
  - 옵션이 없는 상품은 `optionGroups`가 비어 있고 `skus`는 `optionValueIds`가 빈 1개입니다.

## 3. 어드민 API

모두 관리자 인증입니다. 로그인과 갱신은 B-02, B-03, 카테고리 조회는 B-08을 씁니다.

### 카테고리

| ID | 메서드·경로 | 요청 | 응답 | 에러 |
|---|---|---|---|---|
| A-01 | `POST /admin/categories` | `parentId` long?(없으면 최상위)<br>`name` string 필수(1~50자)<br>`sortOrder` int 필수(0 이상) | `id` long | 404 `CATEGORY_NOT_FOUND`(상위)<br>409 `INVALID_CATEGORY_PARENT`<br>409 `DUPLICATE_CATEGORY_NAME` |
| A-02 | `PUT /admin/categories/{categoryId}` | A-01과 같음 | `id` | A-01과 같음 |
| A-03 | `DELETE /admin/categories/{categoryId}` | 없음 | 없음 | 404 `CATEGORY_NOT_FOUND`<br>409 `CATEGORY_IN_USE`(하위 카테고리나 상품 있음) |

- `INVALID_CATEGORY_PARENT`: 상위가 자기 자신이나 자기 하위이거나, 상위에 상품이 있거나, 하위 트리까지 합쳐 3단계를 넘는 경우입니다. 이유는 `message`로 구분합니다.
- 이름은 같은 상위 카테고리 안에서만 중복될 수 없습니다.
- A-01~A-03과 상품의 카테고리 배정(A-06, A-07)은 카테고리 전체에 대한 잠금 하나를 잡고 검사와 저장을 함께 처리합니다. 외래 키만으로는 하위 카테고리 생성과 상품 배정이 겹치는 것을 막을 수 없습니다.

### 상품, 옵션, SKU

| ID | 메서드·경로 | 요청 | 응답 | 에러 |
|---|---|---|---|---|
| A-04 | `GET /admin/products` | 쿼리: `categoryId` long?(하위 포함), `status` `ON_SALE`\|`HIDDEN`?, `keyword` string?, 페이지 | 페이지. `items[]`: `id`, `categoryId`, `name`, `status`, `price` long?(판매 중 SKU 최저가), `stock` long(SKU 재고 합계) | - |
| A-05 | `GET /admin/products/{productId}` | 없음 | `id`, `version` long, `categoryId`, `name`, `description`, `status`<br>`optionGroups[]`: `id`, `name`, `values[]`(`id`, `name`, `imageUrl`?, `colorCode`?)<br>`skus[]`: `id`, `skuCode`, `price`, `status`, `stock` int, `optionValueIds[]` | 404 `PRODUCT_NOT_FOUND` |
| A-06 | `POST /admin/products` | 아래 "상품 등록 요청" | `id`, `version` | 404 `CATEGORY_NOT_FOUND`<br>409 `CATEGORY_NOT_LEAF`<br>409 `DUPLICATE_SKU_CODE` |
| A-07 | `PATCH /admin/products/{productId}` | `version` long 필수<br>`categoryId` long 필수<br>`name` string 필수(1~255자)<br>`description` string 필수 | `id`, `version` | 404 `PRODUCT_NOT_FOUND`<br>404 `CATEGORY_NOT_FOUND`<br>409 `CATEGORY_NOT_LEAF`<br>409 `VERSION_CONFLICT` |
| A-08 | `PUT /admin/products/{productId}/status` | `version` long 필수<br>`status` `ON_SALE`\|`HIDDEN` 필수 | `id`, `version` | 404 `PRODUCT_NOT_FOUND`<br>409 `VERSION_CONFLICT` |
| A-09 | `PUT /admin/products/{productId}/option-groups` | `version` long 필수<br>`optionGroups[]` 필수: `id` long 필수, `name` string 필수(1~50자), `values[]` 필수(`id` long?, `name` string 필수(1~255자), `imageUrl` string?, `colorCode` string?) | `version`<br>`optionGroups[]`(A-05와 같은 구조) | 404 `PRODUCT_NOT_FOUND`<br>409 `VERSION_CONFLICT` |
| A-10 추가 | `POST /admin/products/{productId}/skus` | `version` long 필수<br>`skuCode` string 필수(1~50자)<br>`price` long 필수(1 이상)<br>`stock` int 필수(0 이상)<br>`status` `ON_SALE`\|`STOPPED` 필수<br>`optionValueIds[]` long 필수 | `id`, `version` | 404 `PRODUCT_NOT_FOUND`<br>409 `DUPLICATE_SKU_CODE`<br>409 `DUPLICATE_SKU_OPTIONS`<br>409 `VERSION_CONFLICT` |
| A-10 수정 | `PATCH /admin/skus/{skuId}` | `version` long 필수<br>`skuCode` string 필수(1~50자)<br>`price` long 필수(1 이상) | `id`, `version` | 404 `SKU_NOT_FOUND`<br>409 `DUPLICATE_SKU_CODE`<br>409 `VERSION_CONFLICT` |
| A-11 | `PUT /admin/skus/{skuId}/status` | `version` long 필수<br>`status` `ON_SALE`\|`STOPPED` 필수 | `id`, `version` | 404 `SKU_NOT_FOUND`<br>409 `VERSION_CONFLICT` |

- A-07, A-10 수정: 표의 필드만 바꾸고 상태, 옵션, 재고는 그대로 둡니다. 표의 필드는 모두 보냅니다.
- A-09:
  - 옵션 종류와 기존 옵션값은 모두 보내야 하며, 빠지면 400입니다. 삭제는 지원하지 않으므로 팔지 않을 조합은 A-11로 중지합니다.
  - 옵션 종류는 이름만 바꿀 수 있습니다. `id`가 없는 옵션값은 새로 추가합니다. `id`가 그 상품의 옵션 종류나 그 종류의 옵션값이 아니면 400입니다. 배열 순서가 옵션값의 표시 순서(`sort_order`)입니다.
  - 상품 안에서 종류 이름이, 종류 안에서 옵션값 이름이 겹치면 400입니다. A-06도 같습니다.
- A-10: `optionValueIds`는 그 상품의 옵션 종류마다 하나씩이어야 하며, 아니면 400입니다. 보내는 순서는 상관없습니다. 재고는 A-13으로만 바꿉니다.
- A-06, A-10: 조합 중복은 `option_key`로 막습니다. 옵션값 ID를 숫자 오름차순으로 정렬해 `-`로 잇고, 옵션이 없으면 빈 문자열입니다.
- 옵션값의 `imageUrl`은 `https://` 주소, 2048자 이하이고 `colorCode`는 `#RRGGBB` 형식(7자)입니다. A-06과 A-09에 똑같이 적용합니다. 업로드 API가 없어 관리자가 주소를 직접 입력합니다.
- `skuCode`는 대문자로 저장하며 전체 상품에서 고유합니다.

#### 상품 등록 요청

| 필드 | 타입 | 필수 | 내용 |
|---|---|---|---|
| `categoryId` | long | 필수 | 하위 카테고리가 없는 카테고리만 가능 |
| `name` | string | 필수 | 1~255자 |
| `description` | string | 필수 | |
| `status` | `ON_SALE`\|`HIDDEN` | 필수 | |
| `optionGroups[]` | object | 필수 | 0~5개. 옵션이 없으면 빈 목록 |
| `optionGroups[].name` | string | 필수 | 1~50자 |
| `optionGroups[].values[]` | object | 필수 | 1개 이상. `name` 필수(1~255자), `imageUrl`?, `colorCode`?. 배열 순서가 표시 순서 |
| `skus[]` | object | 필수 | 1개 이상. 옵션이 없으면 정확히 1개(기본 SKU) |
| `skus[].skuCode`, `price`, `stock`, `status` | | 필수 | A-10 추가와 같음 |
| `skus[].optionValues[]` | string | 필수 | 아직 ID가 없으므로 옵션값 이름을 `optionGroups` 순서대로 하나씩. 조합 중복은 400 |

```json
{
  "categoryId": 12,
  "name": "커버 쿠션",
  "description": "...",
  "status": "HIDDEN",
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
| A-12 | `GET /admin/skus` | 쿼리: `productId` long?, `keyword` string?(상품명 또는 SKU 코드), 페이지 | 페이지. `items[]`: `skuId`, `skuCode`, `productId`, `productName`, `optionText`?(예: `01호 / 50ml`), `status`, `stock` int, `version` long(상품 버전) | - |
| A-13 | `POST /admin/skus/{skuId}/stock-adjustments` | `version` long 필수<br>`delta` int 필수(0 제외. 입고 `10`, 차감 `-3`) | `skuId`, `stock`(변경 후), `version` | 404 `SKU_NOT_FOUND`<br>409 `INSUFFICIENT_STOCK`(변경 후 0 미만)<br>409 `STOCK_LIMIT_EXCEEDED`(변경 후 2,147,483,647 초과)<br>409 `VERSION_CONFLICT` |

- 같은 상품의 SKU는 버전을 함께 씁니다. A-13에 성공하면 화면에 있는 같은 상품의 다른 SKU에도 새 `version`을 적용합니다.
- A-13은 버전 비교·증가와 재고 증감을 한 트랜잭션으로 처리합니다. 실패하면 둘 다 바뀌지 않습니다.
- 응답을 못 받아 같은 요청을 다시 보내면 `VERSION_CONFLICT`가 되므로 두 번 더해지지 않습니다. 다만 이 에러만으로는 내 요청이 반영됐는지, 다른 관리자가 먼저 고쳤는지 알 수 없습니다. 클라이언트는 새 버전으로 자동 재시도하지 않고, 재고를 다시 조회해 관리자가 확인하게 합니다.
