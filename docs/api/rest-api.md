# pona REST API

[api-list.md](api-list.md)의 MVP 항목 설계. 구매자 9개, 어드민 14개, 합계 23개.

**변경 필요**는 이미 구현된 코드를 고쳐야 하는 부분.

## 1. 공통 규칙

### 경로와 메서드

| 규칙 | 예 |
|---|---|
| 리소스는 복수형, 단어는 `-`로 연결 | `/products`, `/option-groups` |
| 로그인한 본인은 `me` | `/members/me` |
| 어드민 전용은 `/admin` prefix | `/admin/products` |
| `GET` 조회, `POST` 생성, `PUT` 보낸 내용으로 전체 교체, `PATCH` 일부 변경, `DELETE` 삭제 | `PUT /admin/categories/{categoryId}` |
| 생성·수정·삭제로 표현하기 어려운 동작은 `POST` + 동사 | `/auth/login`, `/members/me/withdraw` |

- 경로에 `%`, `;`, `\`, `//`가 있거나 경로 구간이 `.`, `..`이면 gateway가 404로 거부
- 경로 변수는 숫자 ID. 숫자가 아니면 서비스가 400 `INVALID_INPUT`

### 인증

| 구분 | 확인 방법 |
|---|---|
| 공개 | 확인하지 않음 |
| 회원 | `Authorization: Bearer {accessToken}` |
| 관리자 | 관리자 계정(`members`와 별도)으로 받은 토큰. 계정 테이블을 설계할 때 정함 |
| refresh 토큰 | 요청 본문의 `refreshToken`. gateway에서는 공개 |

### gateway 라우팅

등록한 메서드와 경로만 그대로 전달. `**`는 줄인 표기이며 실제로는 API마다 하나씩 등록.

| 경로 | 서비스 | 공개 경로 |
|---|---|---|
| `/members`, `/members/me/**`, `/auth/*` | member | `POST /members`, `POST /auth/login`, `POST /auth/refresh` |
| `/categories`, `/categories/{categoryId}/products`, `/brands`, `/brands/{brandId}/products`, `/products/search`, `/products/{productId}` | product | 모두(`GET`) |
| `/admin/categories/**`, `/admin/products/**`, `/admin/skus/**` | product | 없음. 관리자 계정을 설계할 때까지 등록하지 않음 |

검사 순서: 모호한 경로 404 → 인증 실패 401 → 등록되지 않은 경로 404. 토큰 없이 등록되지 않은 경로를 부르면 401.

**변경 필요**:

- 라우트 추가: `GET /members/me`, `POST /members/me/withdraw`
- 라우트와 공개 경로 추가: `GET /categories`, `GET /categories/{categoryId}/products`, `GET /products/search`
- 라우트와 공개 경로에서 제거: `GET /products`

### 성공 응답

HTTP 상태는 생성과 삭제를 포함해 모두 200. API 표의 "응답"은 `data` 안의 필드.

```json
{ "code": "200.1", "message": "ok", "data": { } }
```

- 응답이 "없음"이면 `data` 없이 `code`, `message`만 반환
- 페이지가 없는 목록은 `data.items`에 담음

### 에러 응답

```json
{ "code": "PRODUCT_NOT_FOUND", "message": "상품을 찾을 수 없습니다", "status": 404 }
```

공통 에러. API 표에는 그 API에만 있는 에러를 적음.

| 상태 | 코드 | 발생 |
|---|---|---|
| 400 | `INVALID_INPUT` | 필수값 누락, 형식·범위 오류, JSON이 아닌 `Content-Type` |
| 401 | `UNAUTHORIZED` | access 토큰이 없거나 유효하지 않음(gateway) |
| 404 | `NOT_FOUND` | 모호하거나 등록되지 않은 경로(gateway) |
| 502 | `BAD_GATEWAY` | 서비스에 연결할 수 없음(gateway) |
| 504 | `GATEWAY_TIMEOUT` | 서비스 응답이 10초를 넘김(gateway) |

**변경 필요**: product에서 필수 쿼리 누락, 요청 본문 검증 실패, JSON 파싱 실패도 400 `INVALID_INPUT`으로 응답.

### 페이지네이션

표의 "페이지"는 아래 쿼리와 응답을 뜻함.

| 구분 | 필드 |
|---|---|
| 쿼리 | `page`(0부터, 기본 0), `size`(1~100, 기본 20) |
| 응답 | `items`, `page`, `size`, `totalElements`, `totalPages` |

- 마지막 페이지를 넘으면 빈 `items`
- `page`나 `size`가 범위를 벗어나거나 `page × size`가 2,147,483,647을 넘으면 400
- 정렬을 따로 적지 않은 페이지 목록은 `id` 내림차순

### 값 형식

| 값 | 형식 |
|---|---|
| ID | 정수(long) |
| 금액 | 원 단위 정수(long). 소수점과 통화 코드 없음 |
| 시각 | ISO 8601 UTC. 예: `2026-12-24T03:00:00Z` |
| 상태 | 대문자 문자열. 예: `ON_SALE` |
| 값 없음 | `null`. 표에서는 `?`로 표시하며, 요청에서는 생략 가능 |

예외: B-03 응답은 `refreshToken` 필드를 생략.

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
  - 이메일은 앞뒤 공백을 없애고 소문자로 저장. 이름은 앞뒤 공백을 없애며 글자나 숫자가 하나 이상 있어야 함
  - **변경 필요**: 공백뿐인 비밀번호는 400
- B-02: 이메일이나 비밀번호가 비었거나 공백뿐이면 400. 이메일 형식이 틀리거나 비밀번호가 72바이트를 넘으면 401 `INVALID_CREDENTIALS`
- B-03 **변경 필요**: 토큰의 회원이 `members`에 없으면 401 `INVALID_REFRESH_TOKEN`
- B-04, B-05: 대상 회원은 gateway가 넣은 `X-Member-Id`로만 정함. 헤더가 없거나 숫자가 아니면 401 `UNAUTHORIZED`
- B-05:
  - `members` 행을 삭제. 이미 발급한 access 토큰은 만료(기본 30분, gateway 허용 오차 60초)까지 gateway를 통과
  - 비밀번호가 비었거나 공백뿐이면 400 `INVALID_INPUT`. UTF-8 72바이트를 넘으면 잘라서 비교하지 않고 400 `PASSWORD_MISMATCH`

### 카테고리, 브랜드, 상품

| ID | 메서드·경로 | 인증 | 요청 | 응답 | 에러 |
|---|---|---|---|---|---|
| B-08 | `GET /categories` | 공개 | 없음 | `items[]`: `id` long, `name` string, `sortOrder` int, `children[]`(같은 구조, 최대 3단계) | - |
| B-09 | `GET /products/search` | 공개 | 쿼리: `keyword` string 필수(1~255자), `sort`?, 페이지 | 페이지. `items[]`: `id` long, `categoryId` long, `brandId` long, `brandName` string, `name` string, `imageUrl` string?, `price` long, `soldOut` boolean | - |
| B-10 | `GET /categories/{categoryId}/products` | 공개 | 쿼리: `sort`?, 페이지 | B-09와 같음 | 404 `CATEGORY_NOT_FOUND` |
| B-11 | `GET /products/{productId}` | 공개 | 없음 | `id`, `categoryId`, `brandId`, `brandName`, `name`, `description`, `imageUrl`?<br>`optionGroups[]`: `id`, `name`, `values[]`(`id`, `name`, `imageUrl`?, `colorCode`?)<br>`skus[]`: `id`, `price`, `soldOut`, `optionValueIds[]` | 404 `PRODUCT_NOT_FOUND` |
| B-12 | `GET /brands` | 공개 | 없음 | `items[]`: `id` long, `name` string | - |
| B-13 | `GET /brands/{brandId}/products` | 공개 | 쿼리: `sort`?, 페이지 | B-09와 같음 | 404 `BRAND_NOT_FOUND` |

- B-08: 같은 상위 카테고리 안에서 `sortOrder`, `id` 오름차순
- B-09~B-11, B-13 노출 기준: 상품과 SKU가 모두 `ON_SALE`인 것만 노출하고, 판매 중 SKU가 없는 상품은 제외(B-11은 404). 재고가 0인 SKU는 `soldOut`이고, 노출하는 SKU가 모두 `soldOut`이면 상품도 `soldOut`
- B-09, B-10, B-13 `price`: 재고가 있는 판매 중 SKU의 최저가. 모두 품절이면 판매 중 SKU의 최저가
- B-09: `keyword`는 앞뒤 공백을 없앤 뒤 상품명 부분 일치로 검색. 누락, 공백뿐, 255자 초과는 400. `%`, `_`, `\`는 문자 그대로 검색
- B-10: 하위 카테고리의 상품도 포함. 카테고리는 있고 상품이 없으면 빈 `items`
- B-09, B-10, B-13: 표에 없는 쿼리(B-09의 `categoryId`, B-10의 `keyword` 등)는 무시
- B-09, B-10 **변경 필요**: 기존 `GET /products`(`categoryId`, `keyword`)를 제거하고 두 API로 대체. `product_options` 대신 `product_skus`로 조회하고 `soldOut`을 추가. 없는 카테고리는 200 빈 목록에서 404 `CATEGORY_NOT_FOUND`로 변경
- B-11 **변경 필요**: 기존 `options[]`(`id`, `name`, `price`)를 `optionGroups[]`, `skus[]`로 대체
  - 옵션값은 판매 중 SKU가 쓰는 것만 노출
  - 옵션 종류는 `id`, 옵션값은 `sort_order`, `id` 오름차순
  - 옵션이 없는 상품은 `optionGroups`가 비어 있고 `skus`는 `optionValueIds`가 빈 1개
- B-12: `name`, `id` 오름차순. 브랜드가 없으면 빈 `items`
- B-13: 브랜드는 있고 상품이 없으면 빈 `items`

#### 상품 목록 정렬

B-09, B-10, B-13의 `sort`. 생략하면 `LATEST`, 표에 없는 값은 400.

| 값 | 정렬 | 같은 값일 때 |
|---|---|---|
| `LATEST`(기본) | `id` 내림차순(최신 등록순) | - |
| `PRICE_ASC` | 응답의 `price` 오름차순 | `id` 내림차순 |
| `PRICE_DESC` | 응답의 `price` 내림차순 | `id` 내림차순 |

품절 상품을 따로 뒤로 보내지 않음. 페이지를 넘기는 사이 상품, 가격, 재고가 바뀌면 항목이 겹치거나 빠질 수 있음.

## 3. 어드민 API

모두 관리자 인증. 카테고리 조회는 B-08을 사용.

### 카테고리

| ID | 메서드·경로 | 요청 | 응답 | 에러 |
|---|---|---|---|---|
| A-01 | `POST /admin/categories` | `parentId` long?(없으면 최상위)<br>`name` string 필수(1~50자)<br>`sortOrder` int 필수(0 이상) | `id` long | 404 `CATEGORY_NOT_FOUND`(상위)<br>409 `INVALID_CATEGORY_PARENT`<br>409 `DUPLICATE_CATEGORY_NAME` |
| A-02 | `PUT /admin/categories/{categoryId}` | A-01과 같음 | `id` | 404 `CATEGORY_NOT_FOUND`(수정 대상 또는 상위)<br>409 `INVALID_CATEGORY_PARENT`<br>409 `DUPLICATE_CATEGORY_NAME` |
| A-03 | `DELETE /admin/categories/{categoryId}` | 없음 | 없음 | 404 `CATEGORY_NOT_FOUND`<br>409 `CATEGORY_IN_USE`(하위 카테고리나 상품 있음) |

- `INVALID_CATEGORY_PARENT`: 상위가 자기 자신이나 자기 하위이거나, 상위에 상품이 있거나, 하위 트리까지 합쳐 3단계를 넘는 경우. 이유는 `message`로 구분
- 이름은 앞뒤 공백을 없앤 뒤 검사하고 저장. 같은 상위 카테고리 안에서 중복 불가

### 상품, 옵션, SKU

| ID | 메서드·경로 | 요청 | 응답 | 에러 |
|---|---|---|---|---|
| A-04 | `GET /admin/products` | 쿼리: `categoryId` long?(하위 포함), `status` `ON_SALE`\|`HIDDEN`?, `keyword` string?, 페이지 | 페이지. `items[]`: `id`, `categoryId`, `name`, `status`, `price` long?(판매 중 SKU 최저가), `stock` long(SKU 재고 합계) | - |
| A-05 | `GET /admin/products/{productId}` | 없음 | `id`, `categoryId`, `brandId`, `name`, `description`, `imageUrl`?, `status`<br>`optionGroups[]`: `id`, `name`, `values[]`(`id`, `name`, `imageUrl`?, `colorCode`?)<br>`skus[]`: `id`, `skuCode`, `price`, `status`, `stock` int, `optionValueIds[]` | 404 `PRODUCT_NOT_FOUND` |
| A-06 | `POST /admin/products` | 아래 "상품 등록 요청" | `id` | 404 `CATEGORY_NOT_FOUND`<br>404 `BRAND_NOT_FOUND`<br>409 `CATEGORY_NOT_LEAF`<br>409 `DUPLICATE_SKU_CODE` |
| A-07 | `PATCH /admin/products/{productId}` | `categoryId` long 필수<br>`brandId` long 필수<br>`name` string 필수(1~255자)<br>`description` string 필수(UTF-8 65,535바이트 이하)<br>`imageUrl` string?(없으면 저장된 이미지 주소를 지움) | `id` | 404 `PRODUCT_NOT_FOUND`<br>404 `CATEGORY_NOT_FOUND`<br>404 `BRAND_NOT_FOUND`<br>409 `CATEGORY_NOT_LEAF` |
| A-08 | `PUT /admin/products/{productId}/status` | `status` `ON_SALE`\|`HIDDEN` 필수 | `id` | 404 `PRODUCT_NOT_FOUND` |
| A-09 | `PUT /admin/products/{productId}/option-groups` | `optionGroups[]` 필수: `id` long 필수, `name` string 필수(1~50자), `values[]` 필수(`id` long?, `name` string 필수(1~255자), `imageUrl` string?, `colorCode` string?) | `optionGroups[]`(A-05와 같은 구조) | 404 `PRODUCT_NOT_FOUND`<br>409 `OPTION_NAME_CONFLICT` |
| A-10 추가 | `POST /admin/products/{productId}/skus` | `skuCode` string 필수(1~50자)<br>`price` long 필수(1 이상)<br>`stock` int 필수(0 이상)<br>`status` `ON_SALE`\|`STOPPED` 필수<br>`optionValueIds[]` long 필수 | `id` | 404 `PRODUCT_NOT_FOUND`<br>409 `DUPLICATE_SKU_CODE`<br>409 `DUPLICATE_SKU_OPTIONS` |
| A-10 수정 | `PATCH /admin/skus/{skuId}` | `skuCode` string 필수(1~50자)<br>`price` long 필수(1 이상) | `id` | 404 `SKU_NOT_FOUND`<br>409 `DUPLICATE_SKU_CODE` |
| A-11 | `PUT /admin/skus/{skuId}/status` | `status` `ON_SALE`\|`STOPPED` 필수 | `id` | 404 `SKU_NOT_FOUND` |

- A-05: 옵션 종류는 `id`, 옵션값은 `sort_order`, `id` 오름차순. 판매 중지 SKU에만 쓰이거나 SKU가 없는 옵션값도 포함
- A-06, A-10 추가: 요청 전체를 한 트랜잭션으로 저장. 검증한 옵션값 ID 집합 하나로 `option_key`와 `product_sku_option_values`를 함께 만들고, 하나라도 실패하면 모두 롤백
- A-07, A-08, A-10 수정, A-11: 표의 필드에 해당하는 컬럼만 UPDATE
- A-09:
  - 옵션 종류와 기존 옵션값은 모두 정확히 한 번씩 보냄. 빠지거나, 옵션 종류 `id`끼리 또는 옵션값 `id`끼리 겹치거나, 그 상품의 옵션 종류나 그 종류의 옵션값이 아니면 400
  - 옵션 종류는 이름만 변경 가능. `id`가 없는 옵션값은 추가. 배열 순서가 `sort_order`
  - 삭제 미지원. 팔지 않을 조합은 A-11로 중지
  - 상품 안에서 종류 이름이, 종류 안에서 옵션값 이름이 겹치면 400. 저장 전에 최종 목록 기준으로 검사하며, `utf8mb4_0900_ai_ci`처럼 대소문자와 악센트를 구분하지 않음. A-06도 같음
  - 이름 맞바꾸기와 순환 변경 미지원. 바꾸거나 추가하는 이름이 같은 범위에 있는 다른 행의 저장 전 이름과 같으면(같은 비교 규칙) 400
  - 저장 중 유니크 제약에 걸리면(동시 요청) 모두 롤백하고 409 `OPTION_NAME_CONFLICT`
- A-10 추가: `optionValueIds`는 그 상품의 옵션 종류마다 하나씩이며 순서 무관. 아니면 400
- A-10 수정: 재고는 바꿀 수 없음. A-13을 사용
- A-06, A-10 추가: `option_key`는 옵션값 ID를 숫자 오름차순으로 정렬해 `-`로 이은 값. 옵션이 없으면 빈 문자열
- A-06, A-07, A-09: `imageUrl`은 `https://` 주소로 2048자 이하, `colorCode`는 `#RRGGBB`
- A-06, A-07, A-09: 상품 이름, 옵션 종류 이름, 옵션값 이름(`skus[].optionValues[]` 포함)은 앞뒤 공백을 없앤 뒤 검사하고 저장
- A-06, A-10: `skuCode`는 앞뒤 공백을 없애고 대문자로 바꾼 뒤 길이를 검사하고 저장. 전체 상품에서 고유

#### 상품 등록 요청

| 필드 | 타입 | 필수 | 내용 |
|---|---|---|---|
| `categoryId` | long | 필수 | 하위 카테고리가 없는 카테고리만 가능 |
| `brandId` | long | 필수 | |
| `name` | string | 필수 | 1~255자 |
| `description` | string | 필수 | UTF-8 65,535바이트 이하 |
| `imageUrl` | string | 선택 | 상품 대표 이미지 주소 |
| `status` | `ON_SALE`\|`HIDDEN` | 필수 | |
| `optionGroups[]` | object | 필수 | 0~5개. 옵션이 없으면 빈 목록 |
| `optionGroups[].name` | string | 필수 | 1~50자 |
| `optionGroups[].values[]` | object | 필수 | 1개 이상. `name` 필수(1~255자), `imageUrl`?, `colorCode`?. 배열 순서가 표시 순서 |
| `skus[]` | object | 필수 | 1개 이상. 옵션이 없으면 정확히 1개(기본 SKU) |
| `skus[].skuCode`, `price`, `stock`, `status` | | 필수 | A-10 추가와 같음 |
| `skus[].optionValues[]` | string | 필수 | 옵션값 이름을 `optionGroups` 순서대로 하나씩. 그 종류의 `values[]`에 없는 이름이나 조합 중복은 400 |

```json
{
  "categoryId": 12,
  "brandId": 3,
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

### 재고

| ID | 메서드·경로 | 요청 | 응답 | 에러 |
|---|---|---|---|---|
| A-12 | `GET /admin/skus` | 쿼리: `productId` long?, `keyword` string?(상품명 또는 SKU 코드), 페이지 | 페이지. `items[]`: `skuId`, `skuCode`, `productId`, `productName`, `optionText`?(예: `01호 / 50ml`), `status`, `stock` int | - |
| A-13 | `POST /admin/skus/{skuId}/stock-adjustments` | `delta` int 필수(0 제외. 입고 `10`, 차감 `-3`) | `skuId`, `stock`(변경 후) | 404 `SKU_NOT_FOUND`<br>409 `INSUFFICIENT_STOCK`(변경 후 0 미만)<br>409 `STOCK_LIMIT_EXCEEDED`(변경 후 2,147,483,647 초과) |

- A-13은 한 트랜잭션에서 조건부 UPDATE 한 문장으로 반영: `SET stock = stock + :delta WHERE id = :id AND stock >= -:delta AND stock <= 2147483647 - :delta`
  - 바뀐 행이 1이면 같은 트랜잭션에서 `stock`을 읽어 응답
  - 바뀐 행이 0이면 SKU가 없을 때 404, 있으면 `delta`가 음수일 때 409 `INSUFFICIENT_STOCK`, 양수일 때 409 `STOCK_LIMIT_EXCEEDED`
  - 같은 요청을 다시 보내면 두 번 반영됨. 클라이언트는 자동 재시도하지 않고, 응답을 못 받으면 재고를 다시 조회해 관리자가 확인
