# BCReborn

[English](README.md) | 日本語

BuildCraft 1.7.10 のパイプ・エンジン・建築機械・ロボットなどを Minecraft 1.20.1 / Forge 47.x 向けに再実装した非公式 Mod です。

---

## 概要

BCReborn は、往年の BuildCraft が持つ以下の機能群を現代の Forge 環境で再現することを目標としています。

- **パイプ** — アイテム・液体・エネルギーの搬送、ゲート、ワイヤー、ファサード
- **エンジン** — レッドストーン・スターリング・燃焼エンジンによる発電 (Forge Energy)
- **建築と採掘** — Quarry・Filler・Builder・Architect Table
- **工場** — Pump・Refinery・Tank・Auto Workbench など
- **シリコン** — レーザー、Assembly Table、Integration Table など
- **ロボット** — ボードで仕事が変わるロボットとステーション

---

## 動作環境

| 項目 | バージョン |
|------|-----------|
| Minecraft | 1.20.1 |
| Forge | 47.4.8 |
| Java | 17 |
| ライセンス | Minecraft Mod Public License (MMPL) 1.0.1 |

---

## モジュール構成

| Mod ID | 名称 | 内容 |
|--------|------|------|
| `bcreborncore` | BCReborn-Core | 共通 API・レジストリ・ユーティリティ、歯車・レンチ・マーカー・List |
| `bcreborntransport` | BCReborn-Transport | パイプ・ゲート・ワイヤー・ファサード・プラグ・レンズ |
| `bcrebornenergy` | BCReborn-Energy | エンジン・燃料・油田 |
| `bcrebornbuilders` | BCReborn-Builders | Quarry・Filler・Builder・Architect Table・設計図 |
| `bcrebornfactory` | BCReborn-Factory | Mining Well・Pump・Flood Gate・Tank・Refinery・Auto Workbench・Chute |
| `bcrebornsilicon` | BCReborn-Silicon | Laser、各種レーザーテーブル、Packager、チップセット |
| `bcrebornrobotics` | BCReborn-Robotics | ロボット・ボード・Requester・Zone Planner |

7 つのモジュールは 1 つの JAR に入っています。

---

## 主な実装済み機能

### パイプ

- **アイテムパイプ** 16 種、**液体パイプ** 11 種、**エネルギーパイプ** 9 種、構造パイプ
- **ゲート** — 条件と動作を組み合わせて機械やパイプを制御。Timer・Pulsar などの拡張
- **パイプワイヤー** — 4 色、ゲート間の信号伝達
- **ファサード・プラグ・レンズ / フィルター・Power Adapter・ロボットステーション**
- 16 色のガラスによる塗り分け

### エンジン

- **Redstone Engine** (木) — 燃料不要の低出力
- **Stirling Engine** (石) — かまどの燃料
- **Combustion Engine** (鉄) — 液体燃料と冷却液。過熱すると爆発する
- **Creative Engine** — レンチで出力を切り替える、クリエイティブ用

### 建築と採掘

- **Land Mark** — 範囲の指定
- **Quarry** — 枠を組んで範囲を掘る
- **Filler** — 9 種のパターンで充填・整地
- **Architect Table / Builder** — 建物を設計図に記録し、別の場所に建てる
- **Mining Well・Pump・Flood Gate** — 縦穴掘り、液体の汲み上げと放出

### シリコンとロボット

- **Assembly / Advanced Crafting / Integration / Charging / Programming / Stamping Table** — Laser のエネルギーで動く作業台
- **ロボット** — 採掘・伐採・農業・運搬・配達・戦闘・建築などのボード
- **Requester・Zone Planner** — 配達の要求と、ロボットの作業範囲の指定

---

## ビルド方法

### 前提条件

- JDK 17 (Gradle 自体も Java 17 か 21 で動かす。Java 25 では動きません)
- インターネット接続 (Gradle が依存関係を自動ダウンロード)

### ビルド手順

```powershell
# Windows PowerShell
./gradlew.bat build
```

成果物は `build/libs/` に生成されます。

### 開発環境セットアップ

```powershell
# IntelliJ IDEA の実行構成を生成
./gradlew.bat genIntellijRuns
```

### データ生成

```powershell
./gradlew.bat runData
```

生成されたリソースは `src/generated/resources/` に出力されます。変更と一緒にコミットしてください。

### GameTest 実行

```powershell
./gradlew.bat runGameTestServer
```

---

## パッケージ構成

```
com.peco2282.bcreborn
├── api/            — 公開 API (安定インターフェース)
├── common/         — 共通レジストリ・基底クラス・ユーティリティ
├── core/           — bcreborncore
├── transport/      — bcreborntransport
│   └── test/       — 全モジュールの GameTest
├── energy/         — bcrebornenergy
├── builders/       — bcrebornbuilders
├── factory/        — bcrebornfactory
├── silicon/        — bcrebornsilicon
└── robotics/       — bcrebornrobotics
```

---

## 開発状況

原作 BuildCraft 7.1.x の機能は、移植しないと決めたものを除いてすべて実装済みです。挙動は約 500 件の GameTest で、画面と描画は実際のクライアントで確かめています。

- [ROADMAP.md](ROADMAP.md) — 機能ごとの状態、原作との違い、残っている確認
- [docs/client-verification.md](docs/client-verification.md) — 実機で確かめるときの手順と合格の基準
- [docs/client-verification-results.md](docs/client-verification-results.md) — 実機で確かめた結果（英語）

---

## ライセンス

BC Reborn is a modernization and continuation of concepts and code
derived from BuildCraft.

Copyright (c) 2011-2017, SpaceToad and the BuildCraft Team
Copyright (c) 2025-2026 peco2282

Show details [LICENSE](LICENSE)
