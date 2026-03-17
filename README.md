# ktor_chat_server

Ktor WebSocket과 바닐라 JavaScript로 만든 Slack-lite 스타일의 실시간 팀 채팅 데모입니다.

## 데모 소개

`ktor_chat_server`는 Kotlin 백엔드와 가벼운 브라우저 UI를 함께 보여주는 포트폴리오용 예제 프로젝트입니다. 서버는 활성 사용자 세션을 메모리에서 관리하고, WebSocket으로 들어온 메시지를 모든 참가자에게 브로드캐스트하며, 입장과 퇴장 이벤트도 시스템 메시지로 즉시 전파합니다.

## 스크린샷

### 1. 첫 진입 화면

아직 연결하지 않은 상태의 기본 UI입니다. 표시 이름 입력, 연결 버튼, 상태 표시, 메시지 영역, 입력창과 전송 버튼이 한 화면에 정리되어 있습니다.

![첫 진입 화면](./docs/screenshots/chat-home.png)

### 2. 실시간 대화 화면

두 명의 사용자가 접속한 뒤 입장 알림과 실제 메시지 브로드캐스트가 반영된 화면입니다. 본인 메시지와 시스템 메시지가 시각적으로 구분되고, 새 메시지가 오면 자동으로 아래로 스크롤됩니다.

![실시간 대화 화면](./docs/screenshots/chat-conversation.png)

## 아키텍처

```mermaid
flowchart LR
    BrowserA["브라우저 클라이언트 A"] -->|WebSocket 연결| Ktor["Ktor Netty 서버"]
    BrowserB["브라우저 클라이언트 B"] -->|WebSocket 연결| Ktor
    Ktor -->|세션 등록| Room["인메모리 ChatRoom"]
    Room -->|JSON 이벤트 브로드캐스트| BrowserA
    Room -->|JSON 이벤트 브로드캐스트| BrowserB
```

동작 흐름은 다음과 같습니다.

1. 브라우저가 Ktor가 제공하는 정적 HTML, CSS, JavaScript 파일을 로드합니다.
2. 사용자가 연결 버튼을 누르면 `/ws/chat` 엔드포인트로 WebSocket 연결을 맺고 사용자 이름을 전달합니다.
3. `ChatRoom`이 세션을 메모리에 등록하고, 중복 이름이 있으면 고유한 이름으로 보정한 뒤 세션 이벤트를 응답합니다.
4. 이후 들어오는 메시지는 정규화와 검증을 거쳐 현재 연결된 모든 세션에 JSON 형태로 브로드캐스트됩니다.
5. 연결이 종료되면 세션을 메모리에서 제거하고 퇴장 알림을 시스템 메시지로 전송합니다.

## 기술 스택

- Kotlin 2.2.20
- Ktor 3.4.1
- Gradle 8.14.3 Wrapper
- Netty
- kotlinx.serialization
- HTML, CSS, Vanilla JavaScript

## 주요 기능

- WebSocket 기반 실시간 채팅
- 전체 참여자 대상 메시지 브로드캐스트
- 입장과 퇴장 시스템 알림
- 인메모리 세션 관리
- 중복 사용자 이름 자동 보정
- 자동 스크롤이 포함된 Slack-lite UI
- 데스크톱과 모바일을 모두 고려한 반응형 레이아웃

## 실행 방법

### 사전 요구 사항

- JDK 21

### 실행 명령

```bash
./gradlew run
```

Windows에서는 아래 명령으로 실행할 수 있습니다.

```powershell
.\gradlew.bat run
```

기본 포트는 `8080`이며, 이미 사용 중이면 자동으로 `8081`로 폴백합니다. 특정 포트를 고정하고 싶다면 `PORT` 환경 변수를 지정하면 됩니다.

## 접속 방법

### 브라우저 접속

실행 후 출력되는 로컬 주소를 브라우저 두 개 탭으로 열고, 서로 다른 표시 이름으로 접속하면 실시간 브로드캐스트를 바로 확인할 수 있습니다. 일반적으로 [http://localhost:8080](http://localhost:8080) 또는 [http://localhost:8081](http://localhost:8081)에서 동작합니다.

### WebSocket 예시

```javascript
const port = "8080"; // 필요하면 8081 또는 지정한 PORT 값으로 변경
const socket = new WebSocket(`ws://localhost:${port}/ws/chat?username=Alice`);

socket.addEventListener("message", (event) => {
  console.log(JSON.parse(event.data));
});

socket.addEventListener("open", () => {
  socket.send(JSON.stringify({ message: "Hello from Alice" }));
});
```

## 향후 개선 아이디어

- 메시지 히스토리 저장을 위한 DB 또는 캐시 연동
- 채팅방 분리와 프라이빗 채널 지원
- 인증 및 사용자 권한 관리
- 스팸 방지를 위한 rate limiting과 moderation 기능
- Docker 및 배포 매니페스트 추가
