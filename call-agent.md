# Voice AI Assistant System Implementation Plan

## Overview
통화 AI 앱을 위한 음성 AI 어시스턴트 시스템 구현. APNs Push → CallKit → WebSocket(텍스트) 연결 → 실시간 대화 플로우.

**핵심 설계 원칙**: 음성 처리(STT/TTS)는 iOS 단말에서, 서버는 텍스트 기반 대화 에이전트만 담당.

---

## POC 최소 구성 요소

### iOS 앱 (단말)
- **Push 수신 + CallKit 인커밍콜 UI**
- **STT** (음성 → 텍스트, 단말 처리)
- **TTS** (텍스트 → 음성, 단말 처리)
- **WebSocket** (서버와 텍스트 교환)

### 서버
| 컴포넌트 | 역할 |
|---------|------|
| **Orchestrator** (메인 서버) | 콜 생성/상태관리/세션 토큰 발급, APNs로 "incoming call" 푸시 발송 |
| **Agent Server** (대화 에이전트) | 세션/대화 오케스트레이션, LLM 호출, 상태/정책 관리 (텍스트만 처리) |

> **참고**: 서버는 오디오를 처리하지 않음. WebRTC 불필요. WebSocket/HTTP 스트리밍으로 텍스트만 교환.

---

## Architecture
```
┌─────────────┐     ┌─────────────┐
│ Orchestrator│────>│ Agent Server│
│   (APNs)    │     │   (LLM)     │
└─────────────┘     └─────────────┘
       │                   │
       │                   │ WebSocket (텍스트)
       ▼                   ▼
┌─────────────────────────────────┐
│           iOS App               │
│  CallKit + STT(단말) + TTS(단말) │
└─────────────────────────────────┘
```

## Big Picture Flow
```mermaid
sequenceDiagram
    autonumber
    participant Orch as Orchestrator
    participant APNs as APNs
    participant iOS as iOS App (CallKit + STT/TTS)
    participant Agent as Agent Server (LLM)

    Orch->>APNs: 1) VoIP Push 발송
    APNs->>iOS: 2) Push 수신
    iOS->>iOS: 3) CallKit 인커밍콜 UI 표시
    iOS->>Agent: 4) WebSocket 연결
    iOS->>iOS: 5) 사용자 음성 → STT → 텍스트
    iOS->>Agent: 6) 텍스트 전송
    Agent->>Agent: 7) LLM 응답 생성
    Agent->>iOS: 8) 응답 텍스트 (스트리밍)
    iOS->>iOS: 9) TTS → 음성 재생
```

```
1) Orchestrator → APNs: VoIP Push 발송 (incoming call)
2) APNs → iOS App: Push 수신
3) iOS App: CallKit 인커밍콜 UI 표시
4) iOS App → Agent Server: WebSocket 연결
5) iOS App: 사용자 음성 → STT (단말에서 처리)
6) iOS App → Agent Server: 사용자 텍스트 전송
7) Agent Server: LLM 응답 생성
8) Agent Server → iOS App: 응답 텍스트 (스트리밍)
9) iOS App: TTS → 음성 재생 (단말에서 처리)
```

## 대화 플로우 (통화 중)
```mermaid
sequenceDiagram
    autonumber
    participant User as 사용자 (음성)
    participant iOS as iOS App
    participant STT as STT (단말)
    participant Agent as Agent Server
    participant TTS as TTS (단말)

    User->>iOS: 음성 입력
    iOS->>STT: speech → text
    STT-->>iOS: 텍스트
    iOS->>Agent: 텍스트 전송 (WebSocket)
    Agent->>Agent: LLM 응답 생성
    Agent-->>iOS: 응답 텍스트 (스트리밍)
    iOS->>TTS: text → speech
    TTS-->>iOS: 음성
    iOS->>User: 음성 출력
```

```
1) 사용자 음성 → iOS STT → 텍스트
2) 텍스트 → Agent Server (WebSocket)
3) Agent Server → LLM 응답 생성
4) 응답 텍스트 → iOS (스트리밍)
5) iOS TTS → 음성 재생
```

## Technology Stack
| Component | Technology |
|-----------|------------|
| iOS Push | APNs (VoIP Push) |
| iOS UI | CallKit |
| iOS STT | Speech.framework (Apple) / Whisper on-device |
| iOS TTS | AVSpeechSynthesizer / OpenAI TTS API |
| 통신 | WebSocket / HTTP Streaming |
| LLM | OpenAI GPT / Ollama |
| 세션 관리 | Redis / In-memory |

---

## Phase 1: iOS 앱 (Swift)

### 1.1 주요 컴포넌트
```
iOS App/
├── Push/
│   └── PushKitHandler.swift      # VoIP Push 수신
├── CallKit/
│   ├── CallManager.swift         # CallKit 연동
│   └── ProviderDelegate.swift    # CXProvider delegate
├── Speech/
│   ├── SpeechRecognizer.swift    # STT (Speech.framework)
│   └── SpeechSynthesizer.swift   # TTS (AVSpeechSynthesizer)
├── Audio/
│   └── AudioSessionManager.swift # 오디오 세션 관리
└── Network/
    └── AgentWebSocket.swift      # Agent Server 연결
```

### 1.2 핵심 기능
- **PushKit**: VoIP Push 수신 → CallKit 트리거
- **CallKit**: 인커밍콜 UI (수신/거절), 통화 상태 관리
- **STT (단말)**: Speech.framework로 실시간 음성 인식
- **TTS (단말)**: AVSpeechSynthesizer로 텍스트 음성 변환
- **WebSocket**: Agent Server와 텍스트 교환

### 1.3 VoIP Push Payload 예시
```json
{
  "aps": {},
  "call_id": "uuid-1234",
  "caller_name": "AI Assistant",
  "session_token": "abc123"
}
```

### 1.4 iOS STT/TTS 구현 예시
```swift
// STT - Speech.framework
class SpeechRecognizer {
    private let speechRecognizer = SFSpeechRecognizer(locale: Locale(identifier: "ko-KR"))
    private var recognitionTask: SFSpeechRecognitionTask?

    func startListening(onResult: @escaping (String) -> Void) {
        let request = SFSpeechAudioBufferRecognitionRequest()
        recognitionTask = speechRecognizer?.recognitionTask(with: request) { result, _ in
            if let result = result {
                onResult(result.bestTranscription.formattedString)
            }
        }
    }
}

// TTS - AVSpeechSynthesizer
class SpeechSynthesizer {
    private let synthesizer = AVSpeechSynthesizer()

    func speak(_ text: String) {
        let utterance = AVSpeechUtterance(string: text)
        utterance.voice = AVSpeechSynthesisVoice(language: "ko-KR")
        synthesizer.speak(utterance)
    }
}
```

---

## Phase 2: Orchestrator (메인 서버)

### 2.1 역할
- 콜 생성 및 상태 관리
- 세션 토큰 발급
- APNs VoIP Push 발송

### 2.2 API Endpoints
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/calls` | 새 콜 생성 → VoIP Push 발송 |
| GET | `/api/calls/{callId}` | 콜 상태 조회 |
| POST | `/api/calls/{callId}/accept` | 콜 수락 (iOS에서 호출) |
| POST | `/api/calls/{callId}/reject` | 콜 거절 |
| POST | `/api/calls/{callId}/end` | 콜 종료 |

### 2.3 콜 상태 흐름
```
CREATED → PUSH_SENT → RINGING → ACCEPTED → CONNECTED → ENDED
                        ↓
                    REJECTED / MISSED
```

### 2.4 APNs 연동 (Kotlin/Spring)
```kotlin
@Service
class ApnsPushService(
    private val apnsClient: ApnsClient
) {
    suspend fun sendVoipPush(deviceToken: String, callId: String, callerName: String) {
        val payload = """
            {
                "aps": {},
                "call_id": "$callId",
                "caller_name": "$callerName",
                "session_token": "${generateToken(callId)}"
            }
        """.trimIndent()

        apnsClient.sendNotification(
            token = deviceToken,
            topic = "com.app.voip",  // VoIP topic
            payload = payload
        )
    }
}
```

---

## Phase 3: Agent Server (대화 에이전트)

### 3.1 역할
- 세션/대화 오케스트레이션
- LLM 호출 및 응답 생성
- 상태/정책 관리
- **텍스트만 처리 (오디오 X)**

### 3.2 WebSocket Endpoint
```
ws://server/agent?token={session_token}
```

### 3.3 메시지 타입
```typescript
// Client → Server (iOS → Agent)
{ type: "text", content: "사용자가 말한 텍스트" }
{ type: "start_session", call_id: "uuid-1234" }
{ type: "end_session" }

// Server → Client (Agent → iOS)
{ type: "text", content: "AI 응답 텍스트", streaming: true }
{ type: "text_end" }  // 스트리밍 종료
{ type: "session_started", session_id: "..." }
{ type: "error", message: "..." }
```

### 3.4 구현 (Kotlin/Spring WebSocket)
```kotlin
@Configuration
@EnableWebSocket
class WebSocketConfig : WebSocketConfigurer {
    override fun registerWebSocketHandlers(registry: WebSocketHandlerRegistry) {
        registry.addHandler(agentHandler(), "/agent")
            .setAllowedOrigins("*")
    }
}

@Component
class AgentHandler(
    private val llmService: LlmService,
    private val sessionService: SessionService
) : TextWebSocketHandler() {

    override fun handleTextMessage(session: WebSocketSession, message: TextMessage) {
        val msg = parseMessage(message.payload)

        when (msg.type) {
            "text" -> handleUserText(session, msg.content)
            "start_session" -> startSession(session, msg.callId)
            "end_session" -> endSession(session)
        }
    }

    private suspend fun handleUserText(session: WebSocketSession, userText: String) {
        // LLM 스트리밍 응답
        llmService.generateStream(userText).collect { chunk ->
            session.sendMessage(TextMessage("""{"type":"text","content":"$chunk","streaming":true}"""))
        }
        session.sendMessage(TextMessage("""{"type":"text_end"}"""))
    }
}
```

### 3.5 LLM Service (스트리밍)
```kotlin
@Service
class LlmService(
    private val openAiClient: OpenAiClient
) {
    fun generateStream(userMessage: String): Flow<String> = flow {
        openAiClient.chatCompletionStream(
            messages = listOf(
                ChatMessage(role = "system", content = "당신은 친절한 AI 어시스턴트입니다."),
                ChatMessage(role = "user", content = userMessage)
            )
        ).collect { chunk ->
            emit(chunk.choices.first().delta.content ?: "")
        }
    }
}
```

### 3.6 세션/대화 관리
```kotlin
@Service
class SessionService {
    private val sessions = ConcurrentHashMap<String, ConversationSession>()

    fun createSession(callId: String): ConversationSession {
        val session = ConversationSession(
            id = UUID.randomUUID().toString(),
            callId = callId,
            history = mutableListOf(),
            createdAt = Instant.now()
        )
        sessions[session.id] = session
        return session
    }

    fun addMessage(sessionId: String, role: String, content: String) {
        sessions[sessionId]?.history?.add(ChatMessage(role, content))
    }
}

data class ConversationSession(
    val id: String,
    val callId: String,
    val history: MutableList<ChatMessage>,
    val createdAt: Instant
)
```

---

## Environment Variables

```bash
# .env

# APNs
APNS_KEY_ID=...
APNS_TEAM_ID=...
APNS_KEY_PATH=./AuthKey.p8
APNS_BUNDLE_ID=com.app.voip

# OpenAI (LLM)
OPENAI_API_KEY=sk-...

# Server
AGENT_SERVER_URL=wss://server/agent
```

---

## Implementation Priority

1. ⭐ **Phase 1**: iOS 앱 기본 구조 (PushKit + CallKit + STT/TTS + WebSocket)
2. ⭐ **Phase 2**: Orchestrator (콜 생성 + APNs Push)
3. ⭐ **Phase 3**: Agent Server (WebSocket + LLM + 세션 관리)
4. 통합 테스트 및 최적화

---

## 장점 (새 구조)

| 항목 | 설명 |
|------|------|
| **단순화** | WebRTC 불필요, 서버 복잡도 감소 |
| **지연 시간** | 단말 STT/TTS로 네트워크 왕복 감소 |
| **비용 절감** | 서버 측 STT/TTS API 호출 불필요 |
| **오프라인** | 단말 STT/TTS는 네트워크 없이도 동작 가능 |
| **확장성** | 서버는 텍스트만 처리하므로 스케일링 용이 |
