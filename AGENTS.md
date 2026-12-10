# AGENTS.md — Fabric Entity Visibility API

## 0. 목표와 적용 범위

이 지침은 저장소 전체에 적용한다. 이 프로젝트는 Minecraft 26.3을 대상으로 하는 독립적인 서버사이드 Fabric 모드이며, Bukkit의 `hideEntity`, `showEntity`, `canSee`에 대응하는 플레이어별 실제 엔티티 가시성 API를 제공한다. BetterModel에서 사용하는 ArmorStand 및 Interaction 엔티티가 대표적인 소비 사례이나 BetterModel에 의존하지 않는다.

핵심 목표는 바닐라 엔티티 트래킹을 유지하면서 여러 모드의 숨김 요청을 합성하고, 서버 최적화 모드가 변경한 트래킹 흐름과 호환되는 것이다. 코드량보다 계약의 정확성, 최소 침습성, 재현 가능한 검증을 우선한다.

범위에서 제외: 가상 엔티티, disguise, vanish 명령어, 권한 시스템, 물리 충돌 및 공격 권한 제어, 직접적인 스폰/제거 패킷 관리, 클라이언트 전용 기능, 범용 청크 관리 프레임워크.

## 1. 기술 스택과 의존성

- Minecraft **26.3**, Java toolchain 및 release **25**, Fabric Loader, Fabric Loom, Gradle Kotlin DSL을 사용한다.
- Mojang 이름을 사용하는 26.3 개발 환경을 기준으로 한다. 실제 Loom 및 Loader 버전, 플러그인 ID, 저장소, 매핑/비난독화 설정은 대상 버전의 공식 문서와 동작하는 예제로 확인한다. 이전 버전의 Loom 설정을 그대로 복사하지 않는다.
- Java 단일 모듈을 기본으로 한다. Kotlin 런타임이나 별도 API 아티팩트는 필요성이 입증되기 전 추가하지 않는다.
- 런타임 의존성은 최소화한다. Fabric API는 기존 기능을 대체하는 데 실질적으로 필요할 때 필요한 모듈만 사용한다. MixinExtras 사용 시 대상 Loader의 제공 범위와 배포 설정을 확인한다.
- Polymer Core, Polymer Virtual Entity, BetterModel, VMP, Moonrise, Lithium, C2ME, ServerCore를 필수 의존성으로 도입하지 않는다. 테스트용 또는 입증된 선택적 호환 연동만 허용한다.
- 서버사이드 전용으로 배포한다. 일반 바닐라 클라이언트 접속을 요구사항으로 삼으며 커스텀 네트워크 프로토콜을 요구하지 않는다. 통합 서버 지원 여부는 별도 검증 후 명시한다.
- 버전 및 의존성을 한곳에서 관리하고 재현 가능한 Gradle Wrapper를 제공한다. 검증되지 않은 릴리스 버전이나 Maven 좌표를 가정하지 않는다.

## 2. 공개 API 계약

공개 API는 `EntityVisibility.of(String modId)`로 얻는 요청 주체별 핸들과 `hide(ServerPlayer, Entity)`, `show(ServerPlayer, Entity)`, `isHidden(ServerPlayer, Entity)`, 정적 `canSee(ServerPlayer, Entity)`를 기본으로 한다. Mojang 이름과 실제 접근 가능한 타입을 확인한다.

- `hide`: 해당 요청 주체의 숨김 요청을 등록한다. 이미 등록되었다면 false, 새로 등록되었다면 true.
- `show`: 해당 요청 주체의 요청만 해제한다. 존재하지 않았다면 false, 해제했다면 true. 다른 주체의 요청은 변경하지 않는다.
- `isHidden`: 해당 주체의 요청 존재 여부를 반환한다.
- `canSee`: 모든 요청 주체의 숨김 상태를 종합한 API 정책상 허용 여부를 반환한다. 실제 클라이언트 스폰 여부, 바닐라 관전자 조건, 거리, 청크 수신 여부를 보장하지 않는다.
- 반환값은 요청 변경 여부이지 패킷 전송 성공 여부가 아니다. 재트래킹이 지연될 수 있음을 문서화한다.
- 첫 번째 유효한 숨김 요청과 마지막 숨김 요청 해제에서만 트래킹 갱신을 수행한다. 중간 요청 변경 또는 중복 호출은 패킷을 생성하지 않는다.
- 자기 자신에 대한 hide/show는 상태 변경 없는 false, canSee는 true를 기본 정책으로 한다.
- modId는 비어 있지 않은 안정적인 식별자이며 같은 ID를 사용하는 핸들은 같은 소유권을 공유한다. ID는 보안 인증 수단이 아니다. 불필요한 전역 핸들 캐시를 만들지 않는다.
- 모든 인자는 non-null이다. 지원하는 서버 스레드에서만 API를 호출하도록 계약을 정하고, 잘못된 스레드 호출은 명확한 예외로 거부한다. 자동 비동기 큐잉으로 반환값 의미를 바꾸지 않는다. 실제 스레드 검사 API를 검증한다.
- 제거된 엔티티, 연결 해제된 플레이어, 다른 서버 소속 객체에 대한 호출의 정책을 명확하게 정한다. 서로 다른 차원에 있는 유효한 객체에 대한 요청은 기록할 수 있으나 잘못된 월드의 트래커를 조작해서는 안 된다.
- 숨김은 보안 또는 상호작용 차단 API가 아니다. 서버 엔티티, 피해 처리, 충돌, 서버 탑승 관계는 그대로 유지한다. 플레이어 엔티티도 대상으로 지원하되 탭 목록/프로필/채팅 등의 숨김은 범위 밖이다.
- 공개 API에 내부 Mixin, 컬렉션, Accessor 타입을 노출하지 않는다. Javadoc은 영어로 작성하고 nullability, 스레드 제한, 반환값, 예외, 예제, 수명 정책을 명시한다.

## 3. 구조 및 상태 관리

기본 패키지 예시 (`io.github.toxicity188.entityvisibility`, 이름은 가칭):

```
api/EntityVisibility.java
impl/EntityVisibilityImpl.java
impl/VisibilityState.java
impl/TrackingAccess.java
mixin/ServerPlayerMixin.java
mixin/TrackedEntityMixin.java
```

필요하다면 상태를 노출하는 내부 인터페이스, 수명 관리 Mixin 또는 선택적 호환 코드를 추가한다. 이 목록을 채우기 위해 불필요한 클래스를 만들지 않는다. `VisibilityRegistry`, `VisibilityManager`, `TrackingBackend` 등은 실질적인 문제가 있을 때만 도입한다.

- 플레이어 측에 엔티티 UUID → 숨김 요청 주체 집합을 저장하는 방식을 우선 검토한다. 숨김 요청이 없는 플레이어에게는 Map을 할당하지 않으며 빈 항목과 빈 Map은 정리한다.
- UUID와 entity ID를 구분한다. 재사용 가능한 네트워크 entity ID를 장기 상태 키로 사용하지 않는다. 엔티티 및 연결 객체를 전역 strong reference로 장기 보관하지 않는다.
- 모든 상태 및 트래커 변경은 서버 스레드에 한정한다. 동시성 컬렉션으로 스레드 안전성을 가장하지 않는다.
- 트래킹 hot path의 추가 비용은 nullable 상태 확인과 O(1) 조회를 목표로 한다. 매 호출 스트림, 람다 할당, 복사, 동기화, 전역 순회, 불필요한 박싱을 피한다.
- 요청은 플레이어 접속 세션 동안 유지하는 것을 기본으로 한다. 차원 이동, 일반적인 청크 unload/reload, 플레이어 respawn으로 객체가 교체되는 경우의 상태 이전을 확인한다. 로그아웃 및 서버 종료 시 정리한다.
- 대상 엔티티의 영구 제거와 일시적인 unload/차원 이동을 구분한다. 영구 제거 시 모든 관련 요청 및 pending 상태를 정리한다. 전체 플레이어 순회가 hot path에 들어가지 않게 하고 필요할 때만 역방향 인덱스를 검토한다. 플레이어 대상 엔티티의 재접속/리스폰 수명 정책도 테스트한다.
- 숨김 상태의 생성, 변경, 제거 및 관찰 지점을 문서화한다. 세션에 종속된 상태를 NBT 등에 저장하지 않는다.

## 4. 트래킹 구현

Paper `ver/26.3`의 `CraftPlayer#hideEntity`, `showEntity`, `unregisterEntity`, `trackAndShowEntity` 및 ChunkMap 패치가 참고 모델이다. 해당 소스의 저작권과 라이선스를 준수하며 구현을 그대로 복제하지 않는다.

- `ChunkMap.TrackedEntity#updatePlayer(ServerPlayer)`에서 `Entity#broadcastToPlayer(ServerPlayer)`의 호출 결과에 API 가시성 조건을 AND하는 방식을 우선한다. `@ModifyExpressionValue` 등 다른 Mixin과 합성 가능한 주입을 검토한다.
- `Entity#broadcastToPlayer` 선언부만 패치하면 하위 클래스 override를 놓칠 수 있다. 실제 26.3 소스/바이트코드로 호출 지점과 descriptor를 확인한다.
- 기존 false 결과를 true로 바꾸지 않는다. 거리, 청크 상태, spectator, 타 모드 가시성 조건과 최적화된 후보 선정은 그대로 유지한다.
- 최초 숨김 요청은 현재 트래커를 찾아 `removePlayer`로 unpair한다. 마지막 요청 해제는 안전 조건을 확인하고 `updatePlayer`로 재평가한다. 중복 remove/update를 피한다.
- `seenBy`를 직접 수정하지 않고 `ServerEntity`의 pairing 로직을 우회하지 않는다. 직접 스폰/제거/메타데이터 패킷을 생성하지 않는다.
- 트래커 조회는 대상 엔티티의 현재 ServerLevel을 기준으로 하며, 플레이어의 월드와 동일한지, 엔티티 및 연결이 유효한지, 조회된 트래커가 현재 엔티티의 것인지 확인한다. 이전 tick의 트래커 참조를 캐시하지 않는다.
- 비공개 중첩 클래스 및 필드 접근에는 26.3에서 실제 지원하는 Access Widener/Class Tweaker 또는 좁은 Accessor/Invoker를 사용한다. 기존 transitive widening을 먼저 확인한다. 접근 해제 범위는 필요한 멤버에 한정하고 배포 JAR 메타데이터에 등록한다.
- `@Overwrite`, 넓은 Redirect, 순서 의존적 ordinal, 로컬 변수 구조 의존, Mixin priority 경쟁, 전역 tick/packet interception은 구체적 필요 없이는 사용하지 않는다. 핵심 주입이 실패한 경우 조용히 기능을 무력화하지 않는다.
- `show`는 강제 스폰이 아니다. 범위 밖이나 아직 수신하지 않은 청크의 대상은 표시하지 않으며 트래킹이 허용될 때 정상 pairing되어야 한다.
- 재트래킹 요청이 다른 모드의 내부 iteration 중 호출될 가능성을 검토한다. reentrancy 및 컬렉션 변경 중 예외를 테스트하고, 필요한 경우에만 안전한 시점에 갱신을 예약한다.

## 5. 최적화 모드 호환성

아래는 사전 소스 조사에 근거한 가설이며 호환성 인증이 아니다. 구현 시 지원 대상의 실제 배포 버전/커밋 및 설정 옵션을 고정하고 다시 조사한다.

### VMP (최우선)

`RelativityMC/VMP-fabric`, `ver/26.3.0`의 `NearbyEntityTracking`과 `optimize_nearby_entity_tracking_lookups` Mixin을 확인한다.

- 청크 추적 조건을 true로 대체하는 Redirect가 존재한다. 모드 내부 후보 선정 경로의 전제를 무시하고 `updatePlayer`를 호출할 경우 조기 pairing 또는 내부 후보 인덱스 불일치가 발생할 수 있다.
- 장기 엔티티의 트래킹 갱신은 플레이어/엔티티 위치 변경에 의해 제한될 수 있다. 다음 틱에 알아서 복구된다고 가정하지 않는다. staging 경로와 area map 경로를 모두 검증한다.
- 강제 show 전에 실제 청크 수신/추적 조건을 확인한다. `ChunkMap#isChunkTracked`의 실제 26.3 계약을 확인하고, 필요하다면 VMP의 후보 선정 및 캐시 전제를 추가로 확인한다. 청크 검사 하나만으로 모든 전제가 만족된다고 단정하지 않는다.
- 청크가 아직 준비되지 않았으면 강제 pairing하지 않는다. 청크 준비 이후 정지 상태에서도 재평가가 보장되는지 테스트한다. 필요할 때만 bounded pending refresh 또는 좁은 호환 hook을 도입한다. pending은 요청 재등록, 연결 종료, 영구 제거, 차원 변경, 서버 종료 시 안전하게 취소/재평가한다. 매 tick 모든 플레이어×엔티티를 순회하지 않는다.
- 후보 인덱스에 없는 대상에 대한 임의의 updatePlayer 호출이 이후 unpair를 놓치게 하는지도 검증한다. 실제 문제가 확인되면 VMP가 제공하는 정상 경로 또는 최소 호환 hook을 사용한다.

### Moonrise

`Tuinity/Moonrise`, `mc/26.3`의 `TrackedEntityMixin`, `ChunkMapMixin`을 확인한다. 주변 후보 검색 및 purge에 바닐라 `updatePlayer`/`removePlayer`를 재사용하는 경로를 조사한다. 스레드 소유권, chunk readiness 및 트래커 교체를 확인한다. Paper 자체에 통합된 Moonrise와 Fabric 모드의 동작을 동일하다고 가정하지 않는다.

### Lithium / C2ME / ServerCore / Polymer

- Lithium: `mc26.3-0.26.5`의 tracker allocation Mixin에서 seenBy 구현 변경을 확인했다. 컬렉션의 구체 타입이나 iterator 구현을 가정하지 않는다.
- C2ME: `dev/26.3.0`의 chunk-system rewrite, scheduling 및 No-Tick View Distance 경로를 조사한다. 월드 접근과 트래킹 변경은 올바른 서버 스레드에서만 수행한다. 청크 로드 완료와 클라이언트 전송 여부를 구분한다.
- ServerCore: 동적 view/simulation distance 변경과 chunk tick 조건을 확인한다. 사전 조사한 main 브랜치는 정확한 26.3 릴리스와 다시 대조한다.
- Polymer Core: `0.18.8+26.3`의 synchronizer 및 pairing hook을 참고한다. 기존 패킷 전송 조건을 보존하고 Polymer API를 필수로 도입하지 않는다.
- VMP와 Moonrise 등 중복 최적화 모드는 자체적으로 지원되는 조합에서만 복합 테스트한다. 모드 간 기존 비호환을 본 프로젝트의 호환성 실패와 구분한다.

선택적 호환 코드는 해당 모드가 없을 때 클래스 로딩조차 발생하지 않아야 한다. 탐지/초기화 실패 시 모드명, 버전, 원인을 기록한다. 핵심 가시성 계약이 깨지는 조합을 지원한다고 표시하지 않는다. 검증된 제한 사항은 README에 명시한다.

## 6. 탑승 및 패킷 의미

- 바닐라 pairing은 스폰, 메타데이터, 속성, 장비 및 탑승 관계 동기화를 담당한다. 실제 26.3 구현을 확인한다.
- API는 단일 엔티티를 다루며 Passenger 또는 Vehicle 전체에 숨김을 자동 전파하지 않는다.
- BetterModel 사례에서는 숨김 시 Interaction → ArmorStand, 표시 시 ArmorStand → Interaction 순서를 권장한다. 실제 Bukkit 구현과 비교해 동작을 확인하며 이 순서로 모든 클라이언트 상태가 복원된다고 가정하지 않는다.
- 대상 플레이어가 해당 차량의 탑승자인 경우와 제3자가 관찰하는 경우를 별도로 테스트한다. 서버 탑승 관계를 임의로 변경하거나 별도 Passenger 패킷 전송을 추가하지 않는다. 불가피한 보완이 입증되면 그 범위와 계약을 문서화한다.

## 7. 코드 품질 및 검증

- 기존 코드와 실제 호출 경로를 먼저 읽고 최소 변경을 선택한다. 내부 클래스는 상속 의도가 없다면 final, 불필요한 가시성은 제한한다. 값 묶음에는 record, 생성 의도에는 of, 명확한 지역 타입에는 var를 고려한다.
- nullability annotation은 실제 계약에 맞게 사용한다. `@Contract` 및 불변성 선언은 구현으로 보장할 때만 적용한다.
- 실패를 조용히 삼키지 않는다. 오류에는 실패한 작업과 관련 모드/상태를 남긴다. 정상 hot path에 로그를 넣지 않는다.
- 단위 테스트: 요청 소유권, 중복 호출, 첫/마지막 요청 전이, 자기 자신, 수명 및 잘못된 스레드/인자 계약.
- 서버 통합 테스트: 두 플레이어 독립 가시성, 실제 seenBy/pairing 상태, 범위 이탈/재진입, 정지 상태 hide/show, 미전송 청크, 차원 이동, 리스폰, 로그아웃, 영구 제거 및 ID 재사용, unload/reload, 탑승, 다른 모드의 가시성 조건, 대량 호출.
- 실제 바닐라 클라이언트 상태는 서버 측 seenBy나 패킷 관찰과 구분해 검증한다. 테스트 클라이언트가 없으면 클라이언트 동작을 검증했다고 주장하지 않는다.
- 호환성 매트릭스: Vanilla Fabric, VMP (staging 포함), Moonrise, Lithium, C2ME (No-Tick VD 포함), ServerCore, Polymer Core, 지원되는 복합 환경, BetterModel 실제 사용 사례. 각 환경의 정확한 버전과 설정을 기록한다.
- Gradle build/test/check 및 가능한 서버 실행 테스트, Javadoc, git diff --check를 실행한다. 실제 task 이름을 확인한다. 실패나 환경 제약은 명시하고 미실행 항목을 통과로 표시하지 않는다.

## 8. 문서 및 배포

README에 목적, Java/Minecraft/Loader 지원 범위, Maven 또는 Gradle 사용 예시, Fabric 런타임 의존성 및 Jar-in-Jar 연동, API 계약, 스레드 및 수명 정책, 가시성과 실제 tracking의 차이, 탑승 제한, 호환성 표와 검증 근거를 제공한다. MIT 라이선스를 기본 제안으로 하며 기존 라이선스가 있다면 유지한다.

Maven Central 및 Modrinth 배포가 가능한 구조를 준비하되 사용자 승인 없이 실제 게시, 릴리스, 원격 저장소 생성 또는 자격 증명 설정을 하지 않는다. 아티팩트 이름과 mod ID 충돌 여부를 확인하며 최종 확정되지 않은 이름은 가칭으로 명시한다.

## 9. 작업 결과 보고

변경 구조, 제어 흐름, 공개 계약, 적용된 Mixin 지점, 호환성 판단 근거와 출처(버전/커밋), 실제 테스트 명령 및 결과, 미검증 사항, 남은 위험을 한국어로 정리한다. 추론과 검증된 사실을 구분한다. 관련 없는 리팩터링을 하지 않는다.
