plugins {
    `java-library`
}

dependencies {
    // Spring Boot BOM으로 라이브러리 버전을 맞춘다 (Boot 4 = Jackson 3)
    api(platform(org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES))
    api("tools.jackson.core:jackson-databind")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
