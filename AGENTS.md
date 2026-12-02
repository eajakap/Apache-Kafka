# AGENTS Guide for Apache-Kafka

## Scope and repository layout
- This workspace contains three independent training projects under one git root:
  - `Apache-Kafka-For-Absolute-Beginners/` (Maven multi-module, Java 8)
  - `Apache-Kafka-Tutorials/` (Maven multi-module, Java 8, legacy Kafka/Avro/MySQL examples)
  - `Confluent-Kafka-with-Spring-Boot/` (multi-module Spring Boot 2.3.4, Java 11, mixed Maven + Gradle module builds)
- Do not assume a single root build command for all three projects.

## Build and run workflows

### Apache-Kafka-For-Absolute-Beginners
- Build from project root:
  - `mvn -f Apache-Kafka-For-Absolute-Beginners/pom.xml clean package`
- Start local Kafka stack:
  - `docker compose -f Apache-Kafka-For-Absolute-Beginners/docker-compose.yml up -d`
- Host bootstrap servers used by examples:
  - `localhost:9092,localhost:9093`
- Schema Registry endpoint:
  - `http://localhost:8081`

### Apache-Kafka-Tutorials
- Build all tutorial modules:
  - `mvn -f Apache-Kafka-Tutorials/pom.xml clean package`
- Start services (Kafka, ZooKeeper, Schema Registry, MySQL, topic init):
  - `docker compose -f Apache-Kafka-Tutorials/docker-compose.yml up -d --wait`
- Typical module run pattern:
  - `mvn -f Apache-Kafka-Tutorials/ProducerExamples/pom.xml exec:java "-Dexec.mainClass=SupplierProducer"`
  - `mvn -f Apache-Kafka-Tutorials/ProducerExamples/pom.xml exec:java "-Dexec.mainClass=SupplierConsumer"`
- Important runtime note:
  - `ConsumerExample` classes that load `SupplierConsumer.properties` must be run with working directory `Apache-Kafka-Tutorials/ConsumerExample`.

### Confluent-Kafka-with-Spring-Boot
- Maven parent exists at `Confluent-Kafka-with-Spring-Boot/pom.xml`, but some modules use Gradle files.
- Build commands should be module-specific:
  - Maven module example: `mvn -f Confluent-Kafka-with-Spring-Boot/01-HelloProducer/pom.xml test`
  - Gradle module example: `Confluent-Kafka-with-Spring-Boot/02-HelloConsumer/gradlew.bat test`

## Code and module conventions
- Many learning modules intentionally come in pairs such as `*-starter` and `*-completed` (for example `02-hello-producer-starter` vs `02-hello-producer-completed`).
- Prefer editing the `*-starter` variant unless a task explicitly targets a `*-completed` module.
- Java source convention is standard Maven layout (`src/main/java`); generated and build outputs live under `target/` and should not be hand-edited.
- In `Apache-Kafka-Tutorials`, some resources are intentionally kept at module root (for example `.avsc` and `.properties`) and included via parent `pom.xml` resource configuration.

## Infrastructure and integration points
- `Apache-Kafka-For-Absolute-Beginners/docker-compose.yml` runs 2 Kafka brokers (`kafka-1`, `kafka-2`) plus Schema Registry.
- `Apache-Kafka-Tutorials/docker-compose.yml` runs 1 broker (`kafka`) with separate internal (`kafka:29092`) and host (`localhost:9092`) listeners.
- `Apache-Kafka-Tutorials/docker-compose.yml` includes `kafka-init` for required topic creation and MySQL (`root`/`pandey`) with schema initialization from `ConsumerExample/tss.sql`.
- When adding examples that depend on pre-created topics in `Apache-Kafka-Tutorials`, align with the existing `kafka-init` topic-creation pattern.

## Dependency and compatibility constraints
- `Apache-Kafka-For-Absolute-Beginners` is pinned to Java 8 (`<java.version>8</java.version>`).
- `Apache-Kafka-Tutorials` uses legacy versions (`kafka.version=0.10.1.0`, `confluent.version=3.1.1`, `mysql.version=5.1.40`) for tutorial compatibility; do not upgrade implicitly.
- `Confluent-Kafka-with-Spring-Boot` uses Spring Boot `2.3.4.RELEASE` and Java 11.
- Use JDK 11 for `Confluent-Kafka-with-Spring-Boot`; if you need a newer runtime locally, prefer JDK 17 and avoid newer JDKs unless module builds are verified.

## Editing guardrails for agents
- Keep changes scoped to the target project/submodule; avoid cross-project refactors.
- Preserve tutorial intent and naming, especially for class names used in README run commands.
- If changing compose services, ensure referenced host/internal Kafka listeners still match the commands documented in each project README.
