# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 프로젝트 개요

Voice AI Assistant System (ringring-call-agent) - 실시간 음성 통화 AI 앱. APNs Push → CallKit → WebSocket(텍스트) 연결로 AI 대화 구현.

**핵심 설계 원칙**: 음성 처리(STT/TTS)는 iOS 단말에서, 서버는 텍스트 기반 대화 에이전트만 담당.

## 아키텍처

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

**컴포넌트:**

| 컴포넌트 | 기술 | 역할 |
|---------|------|------|
| **Orchestrator** | Kotlin/Spring | 콜 생성/상태관리, APNs VoIP Push 발송 |
| **Agent Server** | Kotlin/Spring WebSocket | 세션/대화 오케스트레이션, LLM 호출 (텍스트만) |
| **iOS App** | Swift | PushKit, CallKit UI, STT/TTS (단말), WebSocket |

**데이터 플로우:**
```
1) Orchestrator → APNs → iOS (CallKit UI 표시)
2) iOS: 사용자 음성 → STT (단말) → 텍스트
3) iOS → Agent Server: 텍스트 전송 (WebSocket)
4) Agent Server: LLM 응답 생성
5) Agent Server → iOS: 응답 텍스트 (스트리밍)
6) iOS: TTS (단말) → 음성 재생
```

## 기술 스택

| 구분 | 기술 |
|------|------|
| iOS Push | APNs (VoIP Push) |
| iOS UI | CallKit |
| iOS STT | Speech.framework / Whisper on-device |
| iOS TTS | AVSpeechSynthesizer |
| 통신 | WebSocket / HTTP Streaming |
| LLM | OpenAI GPT / Ollama |

## 빌드 & 개발

**Backend (Kotlin/Spring):**
```bash
./gradlew build
./gradlew bootRun
./gradlew test
```

**iOS App:**
```bash
# Xcode 필요
xcodebuild -scheme RingRing -sdk iphonesimulator
```

## 환경 변수

```bash
# APNs
APNS_KEY_ID, APNS_TEAM_ID, APNS_KEY_PATH, APNS_BUNDLE_ID

# OpenAI (LLM)
OPENAI_API_KEY

# Server
AGENT_SERVER_URL
```

## 주요 파일

- `call-agent.md` - 전체 구현 명세 및 아키텍처 상세