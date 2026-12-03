# Imagem do itau-case-pix (construída pelo .github/workflows/nac-build.yml para o new-app-chaos).
# Compila com o Maven da imagem (sem o mvnw) e roda só o jar numa JRE.
# Contexto do build: a raiz deste repositório.
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests \
 && cp "$(ls target/*.jar | grep -v '\.original$' | head -1)" /app.jar

FROM eclipse-temurin:17-jre-alpine
RUN addgroup -S -g 10001 app && adduser -S -u 10001 app -G app
# Usuário numérico: o Kubernetes consegue provar que não é root (Pod Security "restricted").
USER 10001
COPY --from=build /app.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
