// common 모듈: 공통 DTO, 유틸리티, 상수 정의

tasks.named<org.springframework.boot.gradle.tasks.bundling.BootJar>("bootJar") {
    enabled = false
}

tasks.named<Jar>("jar") {
    enabled = true
}

dependencies {
    // 공통 의존성만 추가
}