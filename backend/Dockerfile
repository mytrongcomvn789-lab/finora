# Image chạy backend ở production. Build jar trước (./gradlew bootJar), rồi: docker build -t finora-backend backend
FROM eclipse-temurin:21.0.13.1_2-jre-noble AS extract
WORKDIR /build
COPY build/libs/finora-backend-0.1.0-SNAPSHOT.jar app.jar
RUN java -Djarmode=tools -jar app.jar extract --layers --destination out

FROM eclipse-temurin:21.0.13.1_2-jre-noble
WORKDIR /app
# Thư viện ít đổi nằm ở lớp riêng, nên mỗi lần deploy chỉ tải phần code mới
COPY --from=extract /build/out/dependencies/ /build/out/spring-boot-loader/ /build/out/snapshot-dependencies/ ./
COPY --from=extract /build/out/application/ ./
USER 10001:10001
EXPOSE 8080
# Hết bộ nhớ thì thoát để Docker khởi động lại, thay vì chạy tiếp trong tình trạng hỏng
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-XX:+ExitOnOutOfMemoryError", "-jar", "app.jar"]
HEALTHCHECK --interval=10s --timeout=5s --start-period=90s --start-interval=2s --retries=6 \
    CMD curl -fsS -o /dev/null http://127.0.0.1:8080/api/v1/auth/csrf
