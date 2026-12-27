# LuxeRetail Category Service

Manages product categories. OUSL Cloud Computing Case Study 4.

## Architecture

```
Client --:8082--> [category-service container :8080] --:5432--> [category-db: category_db]
                   controller -> service -> repository
GitHub Actions --> build/test --> SonarCloud --> Trivy --> ECR --> EC2
```

It is independent: its own code base, database, image and pipeline.
Inventory (8080) and Order (8081) are not changed.

## Technology stack
Java 17, Spring Boot 3.5.16, Maven, Spring Web, Data JPA, Validation, Actuator, PostgreSQL 16,
JUnit 5, Mockito, H2 (tests only), Docker, GitHub Actions, SonarCloud, Trivy, Amazon ECR, EC2.

**Version note:** 3.5.16 is the last open-source 3.x release (support ended 30 June 2026).
It is used because the case study requires 3.x. A production system should move to Spring Boot 4.

## Project structure
```
category-service/
|-- pom.xml, Dockerfile, compose.yaml, .env.example
|-- (workflow: ../.github/workflows/category-ec2.yml)
|-- deploy/deploy.sh
|-- docs/VIVA.md
`-- src/
    |-- main/java/com/luxeretail/category/
    |   |-- controller/ service/ repository/ entity/ dto/ exception/ config/
    |-- main/resources/application.yml
    `-- test/  (service unit tests, API integration tests, test config)
```

## Local setup
Option A, Docker only:
```bash
cp .env.example .env      # then set DB_PASSWORD
docker compose up -d --build
```
Option B, JDK 17 and Maven 3.9:
```bash
cp .env.example .env      # then set DB_PASSWORD
docker compose up -d category-db
set -a; . ./.env; set +a
mvn spring-boot:run       # listens on 8080
```
With Option B use port 8080 in the examples below (stop Inventory locally if it uses that port).

## Database configuration
| Variable | Example |
|---|---|
| DB_URL | jdbc:postgresql://category-db:5432/category_db |
| DB_USERNAME | category_app |
| DB_PASSWORD | set on each machine, never committed |

`ddl-auto: update` creates the `categories` table. It suits a demo; production should use Flyway.

## API
| Method | Path | Success | Errors |
|---|---|---|---|
| POST | /categories | 201 + Location | 400, 409 |
| GET | /categories | 200 | |
| GET | /categories/{id} | 200 | 400, 404 |
| PUT | /categories/{id} | 200 | 400, 404, 409 |
| DELETE | /categories/{id} | 204 | 400, 404 |

Rules: name is required, max 100 characters, unique ignoring case; description max 500.
PUT replaces both fields, so an omitted description is cleared.

Request (POST or PUT):
```json
{ "name": "Watches", "description": "Luxury wrist watches" }
```
Response (illustrative):
```json
{ "id": 1, "name": "Watches", "description": "Luxury wrist watches", "createdAt": "2026-01-01T10:00:00" }
```
Error (illustrative):
```json
{ "timestamp": "2026-01-01T10:00:00Z", "status": 409, "error": "Conflict",
  "message": "A category with this name already exists", "fieldErrors": {} }
```
`createdAt` is in UTC.

## Testing
```bash
mvn clean verify     # coverage report: target/site/jacoco/index.html
```
Tests use in-memory H2 in PostgreSQL mode, so no database is needed. H2 is not identical to
PostgreSQL, so also run the curl checks against the real database.

## Docker
```bash
docker build -t category-service:1.0.0 .
```
The image is multi-stage, runs as UID 10001 and has a health check.

## AWS deployment

### 1. Prepare EC2
Install Docker (Amazon Linux 2023 shown) and log in again afterwards:
```bash
sudo dnf install -y docker
sudo systemctl enable --now docker
sudo usermod -aG docker ec2-user
```
Skip this if Docker already runs your other services. Check free memory with `free -h`:
a small instance may not fit a third Java service plus PostgreSQL.

Security group: allow 8082 and 22 only from addresses that need them. **Never open 5432.**
The API has no authentication, so anyone who can reach 8082 can change or delete data.
GitHub-hosted runners have changing IPs, so SSH deployment needs port 22 reachable from them.
For a demo, open it temporarily with key-only login; a self-hosted runner or AWS SSM is safer.

### 2. Create PostgreSQL and category_db
```bash
docker network create luxeretail-net
read -rsp "Postgres admin password: " PGPASS; echo
POSTGRES_PASSWORD="$PGPASS" docker run -d --name category-db --network luxeretail-net \
  --restart unless-stopped -e POSTGRES_PASSWORD \
  -v category-data:/var/lib/postgresql/data postgres:16-alpine
unset PGPASS
sleep 10
docker exec -it category-db psql -U postgres
```
Inside psql:
```sql
CREATE ROLE category_app LOGIN;
\password category_app
CREATE DATABASE category_db OWNER category_app;
\q
```

### 3. Environment variables
```bash
cp /dev/null ~/category.env && chmod 600 ~/category.env
nano ~/category.env
```
```
DB_URL=jdbc:postgresql://category-db:5432/category_db
DB_USERNAME=category_app
DB_PASSWORD=<the password you chose>
```

### 4. Build and push to ECR (manual, from your machine)
```bash
export AWS_REGION=<region>
export ACCOUNT=$(aws sts get-caller-identity --query Account --output text)
export REGISTRY=$ACCOUNT.dkr.ecr.$AWS_REGION.amazonaws.com
aws ecr create-repository --repository-name category-service --region $AWS_REGION
aws ecr get-login-password --region $AWS_REGION | docker login --username AWS --password-stdin $REGISTRY
docker build --platform linux/amd64 -t $REGISTRY/category-service:1.0.0 .
docker push $REGISTRY/category-service:1.0.0
```
Create the repository before the first pipeline run. Use linux/arm64 on a Graviton instance
(and check that the base image supports it).

### 5. Run on EC2 (8082 -> 8080)
Give the instance an IAM role with `AmazonEC2ContainerRegistryReadOnly`, set REGISTRY and AWS_REGION, then:
```bash
aws ecr get-login-password --region $AWS_REGION | docker login --username AWS --password-stdin $REGISTRY
docker run -d --name category-service --network luxeretail-net --restart unless-stopped \
  --env-file ~/category.env -p 8082:8080 $REGISTRY/category-service:1.0.0
docker ps
docker logs category-service
```

### 6. Test with curl
```bash
BASE=http://<EC2_PUBLIC_IP>:8082
curl -i $BASE/actuator/health
curl -i -X POST $BASE/categories -H 'Content-Type: application/json' \
  -d '{"name":"Watches","description":"Luxury wrist watches"}'
curl -i $BASE/categories
curl -i $BASE/categories/1
curl -i -X PUT $BASE/categories/1 -H 'Content-Type: application/json' \
  -d '{"name":"Jewellery","description":"Rings and necklaces"}'
curl -i -X DELETE $BASE/categories/1
```

## CI/CD setup
Pull requests run build, tests, SonarCloud and Trivy. Pushes to `main` also push and deploy.
The service lives in `category-service/`; its workflow is `.github/workflows/category-ec2.yml`
at the repository root and runs only when those paths change.

| Type | Name |
|---|---|
| Secret | AWS_ACCESS_KEY_ID, AWS_SECRET_ACCESS_KEY |
| Secret | AWS_SESSION_TOKEN (temporary credentials only, e.g. AWS Academy) |
| Secret | SONAR_TOKEN |
| Secret | EC2_HOST, EC2_USER, EC2_SSH_KEY |
| Secret | EC2_KNOWN_HOSTS (output of `ssh-keyscan <host>`; verify the fingerprint) |
| Variable | AWS_REGION, SONAR_ORGANIZATION, CATEGORY_SONAR_PROJECT_KEY |

In SonarCloud, create the project and turn **Automatic Analysis off**.
Steps 1 to 3 above must be done once before the first deployment.

If Trivy fails, read the reported package and fixed version. Upgrade it (in pom.xml or the base image).
Because Spring Boot 3.5 no longer gets free patches, a new finding may need a version property override.
