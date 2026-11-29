# Multi-stage Dockerfile: Build & Run HotelFlow in Browser via noVNC

# Stage 1: Build JavaFX Application Fat JAR
FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests

# Stage 2: Production Container with Xvfb, noVNC and OpenJDK
FROM eclipse-temurin:17-jre-jammy

ENV DEBIAN_FRONTEND=noninteractive
ENV PORT=8080

# Install X11 virtual display server, window manager, and noVNC web streaming
RUN apt-get update && apt-get install -y --no-install-recommends \
    xvfb \
    x11vnc \
    fluxbox \
    novnc \
    websockify \
    net-tools \
    libgtk-3-0 \
    libgl1-mesa-glx \
    libasound2 \
    fonts-dejavu-core \
    wget \
    unzip \
    && rm -rf /var/lib/apt/lists/*

# Set up OpenJFX Linux SDK for runtime
WORKDIR /app
RUN wget https://download2.gluonhq.com/openjfx/21.0.2/openjfx-21.0.2_linux-x64_bin-sdk.zip -O javafx.zip \
    && unzip javafx.zip \
    && mv javafx-sdk-21.0.2 javafx-sdk \
    && rm javafx.zip

# Link noVNC default index so visiting root / directly opens the desktop
RUN ln -s /usr/share/novnc/vnc.html /usr/share/novnc/index.html

# Copy application artifacts
COPY --from=build /app/target/hotelflow-*.jar /app/hotelflow.jar
COPY entrypoint.sh /app/entrypoint.sh
RUN sed -i 's/\r$//' /app/entrypoint.sh && chmod +x /app/entrypoint.sh

EXPOSE 8080

CMD ["/app/entrypoint.sh"]
