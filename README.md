# vistack

## 로컬 클라이언트에서 토글하기

1. Java 25에서 `./gradlew runManualServer --console=plain`을 실행한다. 처음 실행하는 사용자는 Minecraft EULA에 동의한 경우 `run/manual-server/eula.txt`를 설정한다. 기본 테스트 서버는 루프백 `127.0.0.1:25566`에 바인딩한다.
2. 다른 터미널에서 `./gradlew runClient`를 실행하거나 Minecraft 26.3 바닐라 클라이언트를 연다. 접속한 뒤 서버 콘솔에서 `op @a[name=Player0,limit=1]`를 실행한다. 다른 접속 이름을 쓰면 그 이름으로 바꾼다.
3. 멀티플레이에서 위 주소로 접속한다. 게임 채팅에서 아래 명령을 실행한다. 같은 토글 명령을 반복하면 숨긴 대상도 다시 선택할 수 있다.

```mcfunction
/summon minecraft:armor_stand ~ ~ ~2 {Tags:["vistack_manual"],NoGravity:1b}
/vistack toggle @s @e[tag=vistack_manual,sort=nearest,limit=1]
```

두 플레이어가 접속하면 첫 인자에 한 명의 이름을 지정해 관찰 결과를 비교한다. `changed`는 테스트 모드 요청의 변경 여부, `canSee`는 모든 소유자의 합성 결과다. 정리는 `/kill @e[tag=vistack_manual]`로 한다. 명령은 수동 테스트 서버와 GameTest에만 등록된다.

자동 클라이언트 검증은 같은 수동 서버를 실행해 둔 상태에서 `./gradlew -PtestClient runClientGameTest`로 실행한다. 첫 접속은 서버 콘솔에서 접속 중인 Player0에게 위 명령으로 운영자 권한을 준다. 테스트 클라이언트가 서버에 접속해 ArmorStand를 소환하고, 토글 전후 동일 엔티티 ID의 소멸과 복귀를 클라이언트 월드에서 검사한다.

Minecraft 26.3 전용 Fabric 서버 라이브러리다. 서버 모드가 특정 플레이어에게 실제 엔티티를 숨길 때 사용한다. Java 25, Fabric Loader 0.20.1, Loom 1.19.7, Gradle Wrapper 9.9.3으로 검증했다. Mojang 이름을 그대로 사용한다. Fabric API는 서버 테스트에만 사용한다. 전용 서버의 바닐라 클라이언트를 대상으로 하며 통합 서버는 검증하지 않았다.

## 설치와 사용

서버의 `mods`에 `vistack-1.0.0.jar`를 설치한다. 기존 프로젝트 버전 1.0.0을 유지했다. 이름과 Maven 좌표는 가칭이다. 외부 저장소에 게시한 버전은 없다. 로컬 Maven 소비를 위해 라이브러리에서 `./gradlew publishToMavenLocal`을 실행하고 소비 모드의 Loom 빌드에 다음을 추가한다.

```kotlin
repositories { mavenLocal() }
dependencies {
    implementation("vistack:vistack:1.0.0")
}
```

소비 모드의 `fabric.mod.json`에 `"depends": {"entityvisibility": ">=1.0.0"}`를 기존 의존성과 병합한다. Jar-in-Jar로 함께 배포하려면 같은 좌표를 `include("vistack:vistack:1.0.0")`에도 추가한다. MIT 라이선스를 보존한다.

```java
var visibility = EntityVisibility.of("examplemod");
boolean added = visibility.hide(viewer, entity);
boolean owned = visibility.isHidden(viewer, entity);
boolean released = visibility.show(viewer, entity);
boolean allowed = EntityVisibility.canSee(viewer, entity);
```

`io.github.toxicity188.entityvisibility.api.EntityVisibility`를 import한다. 동일한 식별자는 소유권을 공유한다. 첫 요청에서 unpair하고 마지막 해제에서만 pairing을 재평가한다. 중복 호출은 false를 반환한다. 자기 자신은 항상 허용한다. `canSee`는 이 API의 정책만 반환한다. 서버의 거리·차원·청크 조건에 따라 표시가 지연될 수 있다. 충돌, 피해, 탭 목록 및 채팅은 기존 서버 처리를 따른다.

## BetterModel 형태의 소비 예제

```kotlin
private val VISIBILITY = EntityVisibility.of("bettermodel")

override fun hide(player: PlatformPlayer) {
    val viewer = player.unwarp().getPlayer()
    VISIBILITY.hide(viewer, interaction)
    VISIBILITY.hide(viewer, this)
}

override fun show(player: PlatformPlayer) {
    val viewer = player.unwarp().getPlayer()
    VISIBILITY.show(viewer, this)
    VISIBILITY.show(viewer, interaction)
}
```

예제의 `this`는 서버의 ArmorStand다. 소비자가 서버 스레드에서 호출한다. 이미 서버 스레드에 예약한 호출은 그대로 실행한다. 두 요청은 개별 연산이다. 서버 측 탑승 관계 보존을 테스트했다. 탑승자 화면과 클라이언트 탑승 복원은 별도 검증이 필요하다.

## 계약과 수명

- 모든 인자는 non-null이다. 빈 소유자 ID와 공백 ID는 `IllegalArgumentException`을 발생시킨다.
- 조회를 포함한 플레이어 연산은 서버 스레드에서 실행한다. 다른 스레드는 `IllegalStateException`, 제거된 대상·종료된 연결·다른 서버 객체는 `IllegalArgumentException`을 발생시킨다.
- 플레이어 세션마다 UUID별 요청 주체 집합을 유지한다. 첫 요청에서 Map을 만들고 마지막 항목 삭제 시 해제한다. 핸들은 전역으로 보관하지 않는다.
- 같은 서버의 다른 차원에 있는 대상도 등록할 수 있다. 현재 월드가 같을 때만 트래커를 조작한다. 뷰어 리스폰 시 요청을 이전한다. 대상의 임시 unload와 차원 이동 시 요청을 유지한다.
- 영구 제거된 일반 엔티티와 로그아웃한 대상 플레이어의 UUID를 접속 중인 뷰어 상태에서 제거한다. 플레이어 대상의 사망·리스폰에는 UUID 소유권을 유지한다. 로그아웃·서버 종료 후 상태를 저장하지 않는다.

## 트래킹과 접근 범위

26.3 서버 바이트코드에서 `ChunkMap$TrackedEntity.updatePlayer(ServerPlayer): void`가 `Entity.broadcastToPlayer(ServerPlayer): boolean`을 호출한 뒤 청크 조건을 검사하고 `ServerEntity.addPairing`을 호출하는 경로를 확인했다. `removePlayer(ServerPlayer): void`는 기존 pairing을 해제한다. Loader가 제공하는 MixinExtras 0.5.5의 `@ModifyExpressionValue`로 기존 boolean과 UUID 정책을 AND한다. 정상 트래킹에서는 집합 전체를 순회하지 않는다.

`ChunkMap.entityMap`과 `TrackedEntity.entity`에 accessor를, 비공개 중첩 클래스의 `removePlayer`와 `updatePlayer`에 invoker를 사용한다. 별도 접근 확장 파일은 없다. 현재 대상의 월드에서 네트워크 ID로 트래커를 찾은 뒤 실제 엔티티 인스턴스도 비교한다. `seenBy`와 패킷에는 직접 쓰지 않는다.

마지막 show는 `isChunkTracked(ServerPlayer, int, int)`를 통과할 때 재평가한다. 전송 대기 청크라면 뷰어의 해당 ChunkPos에 대상 UUID를 기록한다. `PlayerChunkSender.sendChunk` 반환 시 해당 청크 요청만 꺼내 현재 대상과 정책을 다시 확인한다. 재숨김, 청크 drop, 영구 제거, 뷰어 월드 변경 및 리스폰에서 관련 대기를 정리한다. 매 틱 전체 요청을 순회하지 않는다.

## 검증

```shell
./gradlew build test check javadoc
./gradlew runGameTest
./gradlew runGameTest -PcompatDirectory=build/compat/vmp
git diff --check
```

마지막 GameTest 명령의 디렉터리에 시험할 모드와 필요한 의존 JAR을 둔다. 기본 GameTest는 Fabric API 0.169.0+26.3을 사용한다. 테스트는 내장 연결을 가진 서버 플레이어로 `ChunkMap.forEachEntityTrackedBy`를 관찰한다. 준비된 청크 조건 일부는 테스트에서 설정하며 전송 대기는 실제 서버 청크 송신기로 처리한다. 클라이언트 렌더링이나 네트워크 ACK 왕복은 측정하지 않는다.

| 환경 | 실행 버전·설정 | 서버 관찰 |
|---|---|---|
| Fabric | Loader 0.20.1 | 정지 상태 pairing, 거리 이탈, 소유권 및 뷰어 리스폰 통과 |
| VMP | 0.2.0+beta.7.238+26.3 | 최적화 활성. staging 활성·비활성에서 회귀 사례 통과 |
| Lithium | mc26.3-0.26.6-fabric | 동일 트래킹 사례 통과 |
| VMP + Lithium | 위 버전 조합 | 동일 트래킹 사례 통과 |
| C2ME | 0.4.2-alpha.0.126+26.3 | c2me-notickvd 로딩 확인. 실제 청크 준비를 기다린 테스트 통과. 확장 거리 경계 별도 미검증 |
| ServerCore | 1.5.21+26.3 | 기본 설정과 dynamic 활성 설정 통과. 실제 부하로 거리 변경을 유발하는 사례는 미검증 |
| Polymer | bundled 0.18.8+26.3 | 일반 엔티티 사례 통과. 가상 엔티티는 범위 밖 |
| Moonrise | Fabric 1.2.3+67ddf0d | 4개 중 3개 통과. 최초 실제 청크 전송 전 show와 이후 pairing 통과. 바닐라 송신기에 pending을 설정한 뒤 223틱의 unpair 단언 실패 |
| BetterModel | 로컬 Fabric 3.9.0, fabric-language-kotlin 1.14.4+kotlin.2.5.0, 위 Polymer 번들 | 동시 로딩 및 일반 엔티티 GameTest 통과. HitBoxEntityImpl의 hide/show가 TODO 상태여서 실제 소비 경로 미검증 |

VMP 소스에는 200틱 staging에서 area map으로 옮기는 경로, 위치가 바뀌었을 때의 갱신, 청크 검사를 true로 대체하는 Redirect가 있다. 초기 구현은 220틱에 미전송 청크에서 마지막 요청을 해제하면 송신 후 240틱에도 정지 대상이 unpaired 상태였다. Fabric 기준 환경에서도 재현했다. 청크 송신 직후 해당 요청만 재평가하는 공통 보완 후 두 환경 모두 통과했다. 이어서 뷰어가 512블록 이동했을 때도 서버에서 unpair를 관찰했다. 모든 후보 인덱스 상태에 대한 보장은 아니다. [VMP 조사 소스](https://github.com/RelativityMC/VMP-fabric/tree/60888c93f4ccf593f1172b4ba71fa1a3b1cfa9ee)

VMP와 Lithium을 함께 설치한 서버에서는 마지막 show 직후 청크 전송 대기 중에 트래커를 다시 호출하면 220틱에 조기 pairing도 재현됐다. 추적 조건에서 대기 중인 청크와 UUID를 함께 확인하도록 보완했다. 보완 후 전송 전 unpair, 전송 후 pair 단언을 모두 통과했다. 이때 공개 `canSee`는 소유권 정책에 따라 true를 반환한다.

Paper의 소유자별 숨김, 대상 월드 트래커 조회와 remove/update 경로를 참고했다. Moonrise 소스에서 VIEW_DISTANCE 후보별 updatePlayer와 이탈한 플레이어의 removePlayer를 확인했다. 배포 JAR의 ChunkMapMixin은 isChunkTracked를 RegionizedPlayerChunkLoader.isChunkSent에 위임한다. 테스트의 바닐라 송신기 pending 조작만으로는 Moonrise 로더를 미전송 상태로 만들 수 없다. 실제 Moonrise 청크 송신 전후의 재평가는 미검증이다. [Paper 소스](https://github.com/PaperMC/Paper/tree/b27c01f70d506c88d9d8d8add031e8bb8f87e693) · [Moonrise 조사 소스](https://github.com/Tuinity/Moonrise/tree/a7ac2af6d924a9e51d4f71b92dba632a41c9dfde)

조사 커밋과 시험한 배포 버전은 별개다. Polymer의 synchronizer와 tracker에 대한 Mixin을 확인했다. 각 모드의 모든 옵션이나 내부 자료구조까지 시험한 것은 아니다. [Lithium](https://github.com/CaffeineMC/lithium/tree/d5931b5e42d687d3da555a7c6e8e64f1c0ae007e) · [C2ME](https://github.com/RelativityMC/C2ME-fabric/tree/82d99eb595d56ad8a03aee0dd29a38ee746f7e2e) · [ServerCore](https://github.com/Wesley1808/ServerCore/tree/2598bf01aa2db67ccf44623e74069aa371881c16) · [Polymer](https://github.com/Patbox/polymer/tree/95f53dfc20fceece4be38c5a141251b48f5428a4) · [BetterModel](https://github.com/toxicity188/BetterModel/tree/6f9588fb810df1bf8b481eb31031174a6321442b)

단위 테스트는 48개 뷰어 상태와 512개 대상 UUID 조합, 소유권 중복, 전송 대기 취소를 포함한다. 서버에서는 탑승자 본인과 제3자의 탑승 관계, 뷰어와 대상 플레이어의 리스폰, 대상 로그아웃, 영구 제거와 unload 뒤 동일 UUID 재등록, 다른 차원의 대상, 잘못된 스레드, 하위 클래스의 broadcastToPlayer 거부, 트래킹 순회 콜백을 시험했다.

실서비스 검증에는 바닐라 클라이언트 두 대를 연결해 탑승자·제3자 화면, 차원 이동, 재접속, 미전송 청크 경계를 각각 관찰해야 한다. 별도 서버 객체 간 호출, 실제 재시작·디스크 청크 재로딩, 동일 숫자 entity ID 재사용, 개별 모드의 패킷 송신 콜백 재진입, 부하에서의 할당량은 별도로 측정하지 않았다.

빌드는 binary, sources, Javadoc JAR을 생성한다. 로컬 Maven publication을 구성했다. Maven Central 서명·원격 업로드와 Modrinth 게시 작업은 구성하지 않았다. mod ID와 좌표의 사용 가능 여부는 공개 배포 전에 각 서비스에서 다시 확인해야 한다.
