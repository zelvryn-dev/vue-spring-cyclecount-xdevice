FROM eclipse-temurin:21-jdk-alpine

RUN apk add --no-cache maven curl bash

WORKDIR /app

# Pre-bake Maven repository (.m2) including surefire/test plugins for 100% offline builds
COPY workspace/backend/pom.xml /app/pom.xml
RUN mvn -B dependency:go-offline

COPY workspace/backend/src /app/src
RUN mvn -B test && mvn -B -o package -DskipTests \
    && find /app/src /app/pom.xml -type f | sort | xargs sha256sum | sha256sum | awk '{print $1}' > /app/.built_src_hash

COPY docker/backend-entrypoint.sh /usr/local/bin/backend-entrypoint.sh
RUN chmod +x /usr/local/bin/backend-entrypoint.sh

EXPOSE 8080

ENTRYPOINT ["/usr/local/bin/backend-entrypoint.sh"]
