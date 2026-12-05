# 개발일지

원문: https://app.notion.com/p/40951a50408d80d59d03cc61d695f092

개발일지는 사람이 직접 작성한다. 프로젝트를 진행하며 이해한 기술과 비즈니스, 문제 해결과 고민을 자기 말로 남긴다. 프로젝트에서 합의한 결정은 [셀프 회의록](<../셀프 회의록, Sprint, Work Log/셀프 회의록/README.md>)에서 찾을 수 있다.

## 개요

- 중요하게 생각해야할 것
  - Decision: 어떤 선택을 했고, 대안은 무엇이었으며, 왜 선택했는가?
  - Troubleshooting: 어떤 문제가 있었고, 원인은 무엇이며, 어떻게 해결했는가?
  - Learning: 무엇을 새롭게 알게 되었고, 기존 지식과 어떻게 연결되는가?

- “기존 지식과 어떻게 연결되는가?”란 무엇인가?
  - ex) Redis의 분산락을 학습한 경우 → java synchronized랑 무엇이 다를까? DB 비관적 락과 비교하면 어떤 장단점이 있을까?

## 궁금증

- 거래내역은 account와 같은 애그리거트일까?
  - 고민 제대로 해보자. ‘경계’ 라는 주제다.
  - 다양한 관점에서 보자.
- charset과 collaction
  - --character-set-server=utf8mb4
  - --collation-server=utf8mb4\_0900\_ai\_ci
  - command
- 사용한 docker 명령어, 코드 공부

## 추가 메모

- 애플리케이션 계층에서 도메인 객체를 mock해야할까?
  - [Notion 원문](https://app.notion.com/p/a7951a50408d8307b18c01a74f8dc291?v=47251a50408d832aadba883c59108b92&p=42451a50408d837da36d016ee00b3c09&pm=s)
- JPA ID 이슈
  - id를 nullable로 넣기
  - id = 0으로 할당해놓기
- 나는 이 코드로 무엇을 검증하려하는가?
  - 계층별로 코드 놓고 이야기 딮하게 해보기

```kotlin
@Test
fun `계좌에 입출금을 할 수 있다`(){
    accountService.deposit(1L, ownerId, 1000.toBigInteger())
    val balance = accountService.getBalance(1L, ownerId)
    assertEquals(balance, 1000.toBigInteger())
}
요거 어떻게 테스트해? 이게 테스트하는게 mock해서 증가된 값을 넣으면 무슨 의미가 있지?
```

- every, returns, returnsmany같은 문법은 뭘까?
- implementaion, runtimeOnly, test\~\~ 공부
- Account 테이블을 해결할 수 없습니다.
  - DB 스키마 정의 sql을 읽고, @Table이 실제로 있는 데이터인지 검증
- JPA 엔티티의 val 속성은 진정한 의미의 불변이 아닐 수 있습니다. Jakarta Persistence 제공자가 리플렉션을 통해 속성을 변경합니다.
- field란 뭘까?
- JPA 레포지토리 구현방식 정리
  - Entity Manager, QueryDSL, Criteria API,
  - EntityManager, Criteria API, Specification, QueryDSL,
  - JPA, Spring Data JPA

[개발일지 데이터베이스](<개발일지(작업하며 기술적 고민, 잡다한 것 기록)/README.md>)에서 각 기록을 읽을 수 있다.
