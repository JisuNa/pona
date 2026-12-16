# pona

## 컨테이너 이미지 빌드

```sh
./gradlew :services:member-service:bootJar :services:product-service:bootJar
docker build -t pona/member-service:0.0.1-SNAPSHOT services/member-service
docker build -t pona/product-service:0.0.1-SNAPSHOT services/product-service
docker build -t pona/gateway:0.1.0 services/gateway
```

태그는 각 서비스의 `build.gradle.kts`, `Cargo.toml` 버전을 따릅니다.
