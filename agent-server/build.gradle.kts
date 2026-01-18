// agent-server 모듈: WebSocket, LLM 대화 처리

dependencies {
    implementation(project(":common"))

    // Spring WebSocket
    implementation("org.springframework.boot:spring-boot-starter-websocket")

    // Spring AI - OpenAI
    implementation("org.springframework.ai:spring-ai-openai-spring-boot-starter")

    // Spring AI - Ollama (로컬 LLM)
    // implementation("org.springframework.ai:spring-ai-ollama-spring-boot-starter")

    // Coroutines (스트리밍 처리)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-reactor:1.8.1")
}
