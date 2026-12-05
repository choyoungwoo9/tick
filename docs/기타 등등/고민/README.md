<!-- Source: https://app.notion.com/p/10551a50408d82e8a2260151e02ffb7b -->

# 고민

![Notion illustration](<첨부/초기 요구사항.png>)



![Notion illustration](<첨부/설계 개요.png>)







![Notion illustration](<첨부/구성 요소.png>)





- 카프카
  - [confluent cloud](https://www.confluent.io/ko-kr/confluent-cloud/)
  - Basic 클러스터
- 레디스
  - upstash 하루 10000건 평생무료, 요청 10만건당 0.1\$
  - redis cloud(30mb 제한)
  - aws elasticache 12개월 무료



- 공통
  - 모놀리식 구현 → 차차 분리(설계)
  - 모니터링
  - 무중단 배포
  - JVM GC, Tomcat 스레드, DB 커넥션 풀 등의 병목을 찾아 성능 개선하기

[주문·체결 시스템 (OMS + Matching Engine)](<주문과 체결 시스템.md>)

[실시간 시세 플랫폼](<실시간 시세 플랫폼.md>)



- 주문·체결 시스템(정합성·동시성)
  - 주문 처리, 매칭, 장애 복구, 대용량 트래픽
- 실시간 시세 플랫폼(네트워크·성능)
  - 시세 수신, WebSocket, 대량 구독자, 전송 최적화
- (공통) 운영·성능 엔지니어링(인프라·안정성)
  - 모니터링, JVM 튜닝, 부하 테스트, 무중단 배포
