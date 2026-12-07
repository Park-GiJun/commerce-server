# M4-00. 문서: 스택 결정과 계획

> 근거: [F001 §6 · §10](../../design/F001-core-commerce-loop.md). 선행: 없음.
> 끝나면: 콘솔의 스택 · 위치 · 계층이 ADR로 남고, 단계가 계획에 있다.

## 단계

- [x] 1. [ADR-0011](../../adr/0011-console-client-kmp-compose-html.md): 스택(KMP JS + Compose HTML), 위치(`client/` 독립 빌드), 계층(`contract` · `core` · `demo` · `web`), 디자인 시스템 사용, 기각한 대안 (Claude)
- [x] 2. `docs/adr/README.md` 목록에 0011 (Claude)
- [x] 3. [M4 계획](../M4-console.md): 목표 · DoD · 단계 00~07 (Claude)
- [x] 4. F001 §10의 M4 줄에 계획 링크 (Claude)
- [x] 5. `CLAUDE.md` "모노레포 구조"와 `README.md` "문서"에 `client/` 한 줄씩 (Claude)

## 확인 기준

- ADR-0011과 M4 계획이 서로를 가리키고, F001 §10에서 M4 계획으로 갈 수 있다.

## 기록

- 배포(콘솔 컨테이너, 공개 주소 구조)는 정하지 않았다. ADR-0011에 넣지 않고 M4 계획의 "먼저 정할 설계"에 단계 07의 선행으로 적었다.
