# 첫 작업 계획

> 상태: 당시 학습 기록 — 최신 시장 정보로 간주하지 않음
>
> 원문 제목: 내일 당장 할일
> 원문: [Notion 페이지](https://app.notion.com/p/fb851a50408d82228b53816e00359d08?pvs=204)

## 기록된 작업 순서

1. 금융시장·자본시장·직접금융과 간접금융·발행시장과 유통시장의 기초를 읽는다.
2. 배운 내용을 간단히 정리한다. 예시 흐름: 기업이 주식이나 채권을 발행하고, 투자자가 매입한 뒤 유통시장에서 투자자 간 거래가 이루어진다.
3. Kotlin, Spring Boot, MySQL, Gradle 및 Kotest 또는 JUnit을 초기 후보로 둔다. Kafka, Redis, Docker Compose, MSA는 초기 범위에서 미룬다는 제안이다.
4. 초기 도메인 후보는 Stock(symbol, name), Account(accountId, cash), Position(accountId, symbol, quantity)이다.
5. 기본 객체 상태를 만드는 테스트부터 시작한다.

## 제안된 완료 체크리스트

- 기초 내용 읽기
- GitHub 저장소 생성
- Stock, Account, Position 정의
- 테스트 하나 통과
- 커밋 하나 생성 (예: feat: initialize brokerage domain)

초기 원칙 제안: 책에서 접하지 않은 증권 개념을 먼저 구현하지 않는다. 이 계획은 시작 제안이며, 이후 확정된 TICK 요구사항을 대체하지 않는다.
