# LuxeRetail Microservices Demo (Case Study 4)

Two small Spring Boot microservices used to show a DevSecOps pipeline and a containerised deployment.
The Order Service calls the Inventory Service over REST to reserve stock before confirming an order.

| Service | Folder | Container | Host port | Endpoints |
|---|---|---|---|---|
| Inventory Service | repo root | `luxe-inventory` | 8080 | `GET /inventory/{id}`, `POST /inventory/{id}/reserve`, `GET /actuator/health` |
| Order Service | `order-service/` | `luxe-order` | 8081 (container 8080) | `POST /orders`, `GET /orders/{id}` |

Sample SKUs (in memory): `sku-1001` (100 units), `sku-1002` (5 units)

## Repository layout

```
.github/workflows/
  ci-cd-aws-ec2.yml     # Inventory pipeline
  order-ec2.yml         # Order pipeline (runs only when order-service/** changes)
order-service/          # Order Service (own pom.xml and Dockerfile)
src/                    # Inventory Service
Dockerfile              # Inventory Service image
pom.xml                 # Inventory Service build
```

Each service has its own `pom.xml`, `Dockerfile`, port and pipeline, so they build, scan and deploy independently.

## How the services talk to each other

`POST /orders` on the Order Service calls `POST /inventory/{id}/reserve` on the Inventory Service
(`InventoryClient`). If the reservation succeeds the order is saved with status `CONFIRMED`.
The Inventory Service URL is injected through the `INVENTORY_URL` environment variable.

## Run locally

Inventory:

```
mvn verify
mvn spring-boot:run
curl localhost:8080/inventory/sku-1002
curl -X POST localhost:8080/inventory/sku-1002/reserve
```

Order (needs the Inventory Service running on 8080):

```
mvn -f order-service/pom.xml verify
INVENTORY_URL=http://localhost:8080 mvn -f order-service/pom.xml spring-boot:run
```

## Run in Docker

```
docker build -t inventory-service .
docker build -t luxe-order order-service
trivy image inventory-service        # take a screenshot of the report
```

## CI/CD pipeline

Both pipelines run on GitHub Actions. The Order pipeline triggers only when `order-service/**` or its
workflow file changes, and it deploys only from `main`.

| Stage | Tool | Gate |
|---|---|---|
| Build and unit tests | Maven (`mvn verify`) | Fails on build or test failure |
| Dependency scan | OWASP Dependency-Check | Fails on CVSS 7 or higher |
| Container build | Docker | Image tagged with the commit SHA |
| Image scan | Trivy | Fails on HIGH or CRITICAL (unfixed ignored) |
| Deploy | SSH to AWS EC2 | Runs only on `main` |
| Optional | SonarQube / SonarCloud | Quality gate (add `SONAR_TOKEN`, `SONAR_HOST_URL`) |

Repository secrets used: `EC2_HOST`, `EC2_USER`, `EC2_SSH_KEY`, `NVD_API_KEY`
(optional: `SONAR_TOKEN`, `SONAR_HOST_URL`).

## Deployed proof of concept (AWS EC2)

Both containers run on one EC2 instance, each on its own port. The Order container reaches the Inventory
container through `host.docker.internal`.

```
docker run -d --restart unless-stopped -m 400m -p 8081:8080 \
  --add-host=host.docker.internal:host-gateway \
  -e INVENTORY_URL=http://host.docker.internal:8080 \
  --name luxe-order luxe-order:latest
```

Security Group inbound rules: 22 (SSH), 8080 (Inventory), 8081 (Order).
Restrict the sources to your own IP after the demo.

### Verify the deployment

```
sudo docker ps

# 1. Stock before
curl -s http://localhost:8080/inventory/sku-1001
# 2. Create an order (Order Service -> Inventory Service)
curl -s -X POST http://localhost:8081/orders -H "Content-Type: application/json" \
  -d '{"productId":"sku-1001","quantity":1}'
# 3. Stock after (one unit lower)
curl -s http://localhost:8080/inventory/sku-1001
# 4. Read the order back
curl -s http://localhost:8081/orders/1
```

Observed result: stock went from `100` to `99`, and the order returned `201 Created` with status `CONFIRMED`,
which confirms the Order Service reserved stock through the Inventory Service.

### Sold-out test (atomic reserve)

`sku-1002` has 5 units. Six orders are sent in a row; the first five are expected to succeed and the sixth
to be rejected, so the last item can never be sold twice.

```
for i in 1 2 3 4 5 6; do
  curl -s -o /dev/null -w "order $i -> %{http_code}\n" -X POST http://localhost:8081/orders \
    -H "Content-Type: application/json" -d '{"productId":"sku-1002","quantity":1}'
done
curl -s http://localhost:8080/inventory/sku-1002
```

Run this once per container start; restarting `luxe-inventory` resets the stock.

## Show a security gate failing (great evidence)

Add an old vulnerable library to the `pom.xml` dependencies, push, and screenshot the failed run:

```
<dependency>
  <groupId>org.apache.logging.log4j</groupId>
  <artifactId>log4j-core</artifactId>
  <version>2.14.1</version>
</dependency>
```

Dependency-Check fails the build (Log4Shell, CVSS 10). Remove it and the pipeline turns green again.

## Target design on Azure (needs Azure for Students or any subscription)

The same Docker images deploy to Azure Container Apps, which adds auto-scaling and scale to zero.

```
az group create -n rg-luxe -l southeastasia
az acr create -n <uniqueacrname> -g rg-luxe --sku Basic
az containerapp env create -n luxe-env -g rg-luxe -l southeastasia
az containerapp create -n inventory-service -g rg-luxe --environment luxe-env \
  --image <uniqueacrname>.azurecr.io/inventory-service:<tag> --registry-server <uniqueacrname>.azurecr.io \
  --target-port 8080 --ingress external --min-replicas 0 --max-replicas 10 \
  --scale-rule-name http-rule --scale-rule-type http --scale-rule-http-concurrency 50
az containerapp revision set-mode -n inventory-service -g rg-luxe --mode multiple
```

Then add repo variables `DEPLOY=true`, `ACR_NAME`, `RESOURCE_GROUP` and repo secrets `AZURE_CLIENT_ID`,
`AZURE_TENANT_ID`, `AZURE_SUBSCRIPTION_ID` (set up OIDC federation for the GitHub repo in Microsoft Entra ID).
Repeat the `az containerapp create` step for `order-service` (use internal ingress for the Inventory Service in production).
Delete the resource group afterwards to avoid charges: `az group delete -n rg-luxe`.

## Known limitations

- Stock is held in memory for simplicity, so restarting the Inventory container resets it. The real design keeps hot
  counters in Azure Cache for Redis and the durable record in Cosmos DB.
- The proof of concept runs both services on a single EC2 instance, so it shows decomposition, containerisation and
  automated delivery, but not multi-region failover or auto-scaling. Those come from the Azure design above.
- The pipeline rebuilds the image on the EC2 host during deploy. A production pipeline would push the scanned image
  to a registry (ACR, ECR or GHCR) and deploy that exact image.
