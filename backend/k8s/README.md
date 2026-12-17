# 로컬 Kubernetes 배포 (Docker Desktop)

`docker-desktop` context 에 gateway, member-service, product-service 를 배포합니다. MySQL 은 클러스터 밖 `backend/docker-compose.yml` 의 것을 `host.docker.internal` 로 접속해 씁니다.

모든 명령은 `backend/` 에서 실행합니다.

## 1. MySQL

```sh
docker compose up -d --wait
```

compose MySQL 에는 product DB 와 `product_app` 계정이 없으므로 한 번 만듭니다.

```sh
set -a; . ./.env; set +a
docker compose exec -T mysql mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -e "
CREATE DATABASE IF NOT EXISTS product;
CREATE USER IF NOT EXISTS 'product_app'@'%' IDENTIFIED BY '$PRODUCT_MYSQL_PASSWORD';
GRANT ALL PRIVILEGES ON product.* TO 'product_app'@'%';"
```

## 2. Secret

JWT 키는 git 밖 임시 폴더에서 PKCS8 RSA 2048비트로 만들고, Secret 생성 후 지웁니다. Secret 은 git 에 올리지 않습니다.

```sh
set -a; . ./.env; set +a
keydir=$(mktemp -d)
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "$keydir/private.pem"
openssl pkey -in "$keydir/private.pem" -pubout -out "$keydir/public.pem"
kubectl --context docker-desktop create secret generic pona-secrets \
  --from-literal=MEMBER_MYSQL_PASSWORD="$MEMBER_MYSQL_PASSWORD" \
  --from-literal=PRODUCT_MYSQL_PASSWORD="$PRODUCT_MYSQL_PASSWORD" \
  --from-file=JWT_PRIVATE_KEY="$keydir/private.pem" \
  --from-file=JWT_PUBLIC_KEY="$keydir/public.pem"
rm -r "$keydir"
```

## 3. 배포

```sh
kubectl --context docker-desktop apply -f k8s/
kubectl --context docker-desktop get pods
```

이미지(`pona/member-service:0.0.1-SNAPSHOT`, `pona/product-service:0.0.1-SNAPSHOT`, `pona/gateway:0.1.0`)는 로컬에 빌드되어 있어야 합니다. gateway 는 `localhost:8000` 으로 노출됩니다.
