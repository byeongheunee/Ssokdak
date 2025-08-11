# 1. Java 21
FROM eclipse-temurin:21-jdk as base

# JAR 복사 (Jenkins에서 만든 결과물 사용)
COPY build/libs/ssokdak-0.0.1-SNAPSHOT.jar app.jar

# 포트 오픈
EXPOSE 8080

# 애플리케이션 실행
ENTRYPOINT ["java", "-jar", "app.jar"]