# pona

## 컨테이너 이미지 빌드

```sh
cd backend
./gradlew :member-service:bootJar :product-service:bootJar
docker build -t pona/member-service:0.0.1-SNAPSHOT member-service
docker build -t pona/product-service:0.0.1-SNAPSHOT product-service
docker build -t pona/gateway:0.1.0 gateway
```

태그는 각 서비스의 `build.gradle.kts`, `Cargo.toml` 버전을 따릅니다.
