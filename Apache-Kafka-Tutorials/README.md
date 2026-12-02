# ApacheKafkaTutorials
Example Code for Kafka Tutorials @ Learning Journal  
Visit https://learningjournal.guru/ for Tutorials

## Build

The examples are organized as independent Maven modules because some tutorial
versions contain classes with the same names. Build all modules from the
repository root with:

```shell
mvn clean package
```

Each module's Java sources are in `src/main/java`. Avro schemas and the
consumer's working-directory configuration remain in their module roots.

The modules use Apache Kafka 0.10.1.0, with Avro and Confluent dependencies for
the Avro examples and MySQL Connector/J for the database-backed consumer.

## Run the services with Docker Compose

Install Docker Compose and a JDK (8 or newer) and Maven to run the Java
examples on the host. Start the services from the repository root:

```shell
docker compose up -d --wait
docker compose ps -a
mvn clean install
```

Wait for Kafka, Schema Registry and MySQL to be healthy and for `kafka-init` to
exit successfully. Kafka is available on `localhost:9092`, Schema Registry on
`localhost:8081`, and MySQL on `localhost:3306`. The existing examples also list
`localhost:9093` as a bootstrap address; the single Docker broker at 9092 is
enough. These ports are bound to the local machine only.

For example, run a producer and consumer in separate terminals:

```shell
mvn -f ProducerExamples/pom.xml exec:java "-Dexec.mainClass=SupplierConsumer"
mvn -f ProducerExamples/pom.xml exec:java "-Dexec.mainClass=SupplierProducer"
```

Start the consumer first and allow it to join its group before starting the
producer, because it reads new messages by default. `NewSupplierConsumer`
loads `SupplierConsumer.properties` from its working directory, so run it from
the `ConsumerExample` directory.

## Verify messages with Kafka UI

Kafka UI is not included in the Compose file. With the Compose services running,
start it as a separate container from the repository root:

```shell
docker run -d --name kafka-ui --network apachekafkatutorials_default -p 127.0.0.1:8080:8080 -e KAFKA_CLUSTERS_0_NAME=local -e KAFKA_CLUSTERS_0_BOOTSTRAPSERVERS=kafka:29092 -e KAFKA_CLUSTERS_0_SCHEMAREGISTRY=http://schema-registry:8081 provectuslabs/kafka-ui:v0.7.2
```

`apachekafkatutorials_default` is the default Compose network name for this
repository. If the Compose project name was customized, replace it with the
network shown by `docker network ls`. Kafka UI connects to the internal
`kafka:29092` listener, not `localhost:9092`.

Generate some string messages:

```shell
mvn -f ProducerExamples/pom.xml exec:java "-Dexec.mainClass=SimpleProducer"
```

Open [http://localhost:8080](http://localhost:8080), select the `local` cluster,
then **Topics** > **SimpleProducerTopic** > **Messages**. Choose the beginning
of the topic when browsing to see previously produced messages. Select the
appropriate key and value deserializers: string for `SimpleProducerTopic`, or
Avro for `AvroClicks` using the configured Schema Registry. `SupplierTopic`
uses a custom binary serializer, so its values are not plain text.

Stop and remove the separate UI container with `docker stop kafka-ui` followed
by `docker rm kafka-ui` before running `docker compose down`; Compose does not
manage the UI container.

## Other examples

To try the database-backed sensor example, run `SensorProducer` from `ProducerExamples`,
then `SensorConsumer` from `ConsumerExample` using the same Maven command
pattern. `SensorTopic` has ten partitions for the custom partitioner; the
consumer intentionally reads only the three speed-sensor partitions.

The Avro examples use the included Schema Registry; run each version from its
own Maven module to keep its generated `ClickRecord` class isolated.
`AvroConsumer-V1` generates `ClickRecord` from `ClickRecordV1.avsc` during
`mvn -pl AvroConsumer-V1 compile`; generated Java is written under that
module's `target/generated-sources/avro` directory. The
database uses the examples' existing `root`/`pandey` credentials and is intended
only for local tutorials, not production. The sensor example disables MySQL
TLS for its local connection to support the legacy driver. Its schema is
initialized from `ConsumerExample/tss.sql` only when the MySQL volume is first
created.

Stop the services with `docker compose down`. Kafka, ZooKeeper and MySQL data
persist in named volumes; `docker compose down -v` also deletes those volumes
and resets the tutorial data. The pinned service versions match the legacy
examples and are intended only for local testing.
