# BCReborn — 実装ロードマップ (Original BuildCraft 準拠)

> 最終更新: 2026-11-24
> 対象バージョン: Minecraft 1.20.1 / Forge 47.x

---

## 🎯 開発方針: 「オリジナルの BuildCraft へ」
BuildCraft 1.7.10 および 7.99 (1.12.2) の体験を現代の Minecraft 1.20.1 で再現することを最優先します。
単なる機能追加ではなく、**「パイプを流れるアイテムのワクワク感」「エンジンのピストン運動」「クァーリーが大地を削る高揚感」**を重視します。

---

## 凡例
| 記号 | 意味 |
|----|-------------|
| ✅ | 実装済み・動作確認済み |
| 🔧 | 部分実装・作業中    |
| ⬜ | 未着手 |

---

## 🛠 最優先タスク (Immediate Priority)
2026-11-27 時点。原作 7.1 にある機能はほぼ実装済みで、GameTest（サーバー側）で検証している。残りは次の 2 系統。

1.  **実装**（上から順に進める）
    1.  前回の実機確認で見つかった不具合（8-1）: 満水の液体パイプの描画が白い塊状に途切れる（`FluidPipeRenderer`）は、その後の実機確認では再現していない。Integration Table の × は原作どおりと確認済み。
    2.  ~~原作にあって未実装のもの（6-2）~~: 2026-11-27 にパイプのツールチップ、`/buildcraft` コマンド、Pump の対象ディメンション設定、Gate Copier の設定 `gateCopier` を実装。
    3.  ~~回帰テストの残り（8-2「残り」）~~: 2026-11-27 に 4 件を追加。連続運転のテストで、ロボットが同じステーションへ 2 回目以降行けない不具合（`AIRobotGotoStation`）を見つけて修正。
    4.  ~~実機で触って決める調整: エンジンの爆発・オーバーヒートのバランス~~: 2026-12-07 に原作 TileEngineBase / TileEngineIron / TileEngineCreative と照合して合わせた（2 章）。Creative Engine の出力モードも実装。
    5.  **原作との網羅チェック（8-3）で見つかった抜け**: ~~Flood Gate~~（2026-11-27 実装）、設計図のスキーマの登録、レシピ（OR ゲート・プラグ・ファサードなど）、油の液体ブロックの性質、エネルギーのトリガー、自動作業台の容器、Packager・Advanced Crafting Table の隣接インベントリ、設計図の液体、読まれていない設定項目。クライアント側の作業の前にこれを片付ける。
2.  **実機での確認**: 画面と描画は GameTest では検証できない。8 章のチェックリストは 2026-12-31 までに確認した。残りは 12-2。

---

## 1. パイプシステム (Transport)
アイテム、液体、エネルギーの物流を司る BC の心臓部。

### 1-1. アイテムパイプ (Item Pipes)
| 項目 | 状態 | 備考 |
|----------------------|----|-------------------------------------------|
| 基本輸送ロジック | ✅ | TravelingItem, MovementHelper, SpeedHelper |
| Wood / Emerald | 🔧 | PipeItemsWood / PipeItemsEmerald 準拠の抽出: エンジンがパイプのバッテリー（2560 RF、80 RF/t）を充電し、8 tick 以降はスタック全部を払えるとき、16 tick 以降は 10 RF あれば引き出す。1 個 10 RF で払える分だけ 1 スタックから取り、引き出すたびにバッテリーは空になる。Emerald のホワイト / ブラックリストは同じ方式、ラウンドロビンは現在のフィルターを 1 個ずつ取って次へ。Emerald も設置時に引き出す面を選ぶ。Emzuli も同じ周期で動く。WoodExtractionGameTests で検証。向き・モードの切替操作は原作と異なる（7-2） |
| Stone / Cobblestone | ✅ | 基本輸送・摩擦の違い |
| Iron | ✅ | PipeLogicIron 準拠: レンチ（アーム/中央）・レッドストーンで出力切替、全方向接続・出力1方向。オリジナル同様 GUI なし。出力アームは標準、それ以外は solid テクスチャで描画（EXTRACTION_SIDE に見た目としてミラー）。ゲートの「出力方向」アクションにも対応 |
| Golden | ✅ | 加速ロジック |
| Diamond | ✅ | ルーティング・フィルター GUI（54 ゴーストスロット、保存対応）実装済み。GameTest で検証済み、GUI の表示も実機で確認済み |
| Obsidian | ✅ | 地面のアイテムを吸引するロジック実装済み |
| Void | ✅ | アイテムを消去するロジック実装済み |
| Lapis | ✅ | PipeItemsLapis 準拠: 中央に来たアイテムをパイプの色で塗る（色はスタックの NBT ではなく移動中のアイテムに持たせ、次のパイプへ引き継ぐ）。レンチで次の色・スニーク＋レンチで前の色・染料でその色、ゲートの色アクション。色ごとのテクスチャ（PIPE_COLOR のモデルデータで切替、実機で確認済み） |
| Daizuli | ✅ | PipeItemsDaizuli 準拠: Iron と同じ出力1方向（レンチで切替、レッドストーンでは切り替わらない）。パイプと同じ色のアイテムは出力側へ、それ以外は出力側以外へ。スニーク＋レンチ・染料で色を変更、ゲートの色・方向アクション。GameTest 検証済み。出力面以外は solid 表示、色ごとのテクスチャ（Lapis と同じ仕組み、実機で確認済み） |
| Emzuli | ✅ | PipeItemsEmzuli 準拠: Wood 系の抽出パイプ。4つのフィルタースロットがゲートの抽出プリセット（赤・青・緑・黄）に対応し、有効なプリセットのスロットに一致するアイテムだけを抽出、スロットごとの色で塗る（Daizuli で振り分け）。GUI でフィルターと塗る色を設定（左/右/中クリック）、保存と同期。プリセットが無いと抽出しない（原作通り）。GameTest 検証済み、GUI も実機で確認済み |
| 渋滞・逆流システム | ✅ | PipeTransportItems 準拠: 受け取れる面（アイテムパイプか、少しでも入るインベントリ）だけを行き先にし、行き先がなければ中央でアイテムを落とす（折り返すのは原作通り Iron・Daizuli・Clay のみ）。満杯で戻されたアイテムはそのパイプで行き先を選び直す。32 スタック以上で同じアイテムをまとめ、64 スタックか 1024 個を超えるとパイプが破裂（爆発の演出のみ、パイプと中身をドロップ）。GameTest 検証済み |

### 1-2. 液体・エネルギーパイプ (Fluid & Energy Pipes)
| 項目 | 状態 | 備考 |
|----------------------|----|-------------------------------------------|
| 液体パイプ基盤 | ✅ | FluidTransportModule, 各種 Behaviour |
| エネルギーパイプ基盤 | ✅ | EnergyTransportModule (Forge Energy 互換) |
| パイプ内レンダリング | ✅ | PipeTransportFluidsRenderer 準拠: 水平部分は下から水位が上がり、垂直部分は量に応じて太くなる柱。量はクライアントで補間して滑らかに増減。流れは液体の flowing テクスチャを各アームの進行方向（入力側は中心へ、出力側は外へ）に沿って貼る。タンクは同じ tick で満たされて空になることが多いので、その tick に通過した量も同期して多い方を表示。バイオームの水色・溶岩の発光に対応。同期するデータは GameTest（PlugLensGameTests）で検証済み、見た目は実機で確認済み |

### 1-3. 拡張機能 (Gates & Logistics)
| 項目 | 状態 | 備考 |
|----------------------|----|-------------------------------------------|
| パイプワイヤー (4色) | ✅ | 原作準拠: 4色のワイヤーアイテム（Assembly Table で作成）、右クリックで設置・スニークで撤去、パイプ破壊でドロップ、ゲートからの信号は強度255から1本ごとに-1、ワイヤー系トリガー/アクション。GameTest 検証済み。ワイヤーの描画（色ごとの角、接続方向へ延伸、信号ありで発光）も実装、実機で確認済み |
| ゲート (Gate) | ✅ | パラメータ（アイテム・方向・ワイヤー・地図など）の保存と読み込みを修正（以前は読み込みで失敗するか、同じ種類のパラメータが 1 つのインスタンスを共有していた）。条件評価・アクション解決、提供元（Default/Pipe Trigger・Action Provider）、パイプへのアクション通知（Iron の方向）、レッドストーン出力、機械制御（Off/On/Loop）、Valve（面ごとの入出力、保存）、Lapis の色、Iron 電力パイプの制限（M2〜M128）を実装。GameTest 検証済み。Emzuli（抽出プリセット）・Daizuli（色/方向）のアクションも実装。GUI も実機で確認済み。拡張は Pulsar・Timer・Fader・Light Sensor が動く（7-1）。ゲート本体は Assembly Table でチップセット＋ワイヤー（素材の `maxWireColor` 本）から AND ゲートを作る（エネルギーと素材ごとのワイヤーの本数は原作 TransportSiliconRecipes と一致、2026-12-07 に照合） |
| 外装 (Facade) | ✅ | FacadeItem と基本的な描画ロジック実装済み。位相ファサード（FacadePluggable 準拠）: 全状態をパイプ側に持ち、ワイヤーの信号で表示する状態を切り替える（有効なワイヤーの状態、なければ既定の状態）。透明状態は何も描かない。穴あき／穴なしの切替で接続も開閉。GameTest 検証済み、切替の見た目は実機で確認済み。基本レシピ: Assembly Table で構造パイプ 3 個＋ブロック → 6 個（8000 RF、ファサードにできるブロックごとにコードで生成） |
| 構造パイプ | ✅ | PipeStructureCobblestone 準拠: 何も運ばず、構造パイプ同士だけ接続。ワイヤーは隣のどのパイプとも（接続していなくても）つながる。プラガブルを付けられる。レシピ: 丸石・砂利・丸石 → 8 個。GameTest 検証済み |
| プラグ (Plug/Lens) | ✅ | PlugPluggable / LensPluggable / LensFilterHandler 準拠。プラグ: 付けた面の接続を閉じる（隣のパイプ・インベントリ・ワイヤーとも）。レンズ: 通過するアイテムをその色で塗る（入るとき・出るとき）。フィルター: その色のアイテムだけ通し、一致するアイテムはフィルター側を優先。隣のパイプの向かい合う面のフィルター、レンズ＋フィルターの組み合わせも原作通り。16 色＋透明（透明レンズは色を消す、透明フィルターは無色だけ通す）。Assembly Table のレシピ（10000 RF）。右クリックで設置、スニーク＋素手で回収。GameTest（PlugLensGameTests）検証済み、描画とアイテムの見た目は実機で確認済み |

---

## 2. エネルギーシステム (Energy / MJ)
※ 内部的には Forge Energy (FE) を使用しつつ、MJ のような挙動 (蓄積・爆発) を再現。

### 2-1. エンジン (Engines)
| 項目 | 状態 | 備考 |
|----------------------|----|-------------------------------------------|
| Wood Engine | ✅ | 低出力、ピストン連動 |
| Stone Engine | ✅ | 燃料燃焼、冷却ロジック |
| Iron Engine | ✅ | 液体燃料（石油・精製燃料）、冷却液（水、氷・氷塊）。冷却液は未登録だったため追加。2026-12-07 に原作 TileEngineIron と照合: 熱はバイオームの気温で増減（暑いと速く熱くなり冷えにくい）、冷却は使い残しを次に回すバッファ方式（以前は毎回最大 40 mB を捨てていた）、レッドストーンを切ると 10 tick の冷却待ち、オーバーヒートで冷却液が蒸発する（以前は燃焼も止めて冷却待ちを付けていた）、爆発の強さは 3（以前は 4）。MigrationRegressionGameTests で確認 |
| Creative Engine | ✅ | 原作 TileEngineCreative 準拠（2026-12-07）: レッドストーンが入っているときだけ出力モードの量（M2〜M128、20〜1280 RF/t、初期値 M2）を毎 tick 出し、蓄えは 1 tick 分。レンチでモードを切り替え（中身は空になる、偽プレイヤー以外にはチャットで知らせる）、保存される。常に青段階で熱を持たない。以前は信号なしでも常に 80 RF/t を出し、熱 800 で毎 tick オーバーヒートしていた。MigrationRegressionGameTests で確認。充電を測る 2 件のテストは以前の速さ（M8）に設定 |
| ピストンアニメーション | ✅ | TileEngineBase 準拠: クライアントが同期された段階・稼働フラグから自前でアニメーション（サーバーが位置を上書きしない）、速度はクライアント 0.02〜0.16／サーバーは熱に比例。動きと速さは実機で確認済み（Creative Engine の 1 往復: 20 RF/t で 2.6 秒、1280 RF/t で 0.45 秒） |
| オーバーヒート | ✅ | 原作 TileEngineBase 準拠（2026-12-07）: 一度オーバーヒートしたエンジンは熱が下がっても止まったまま（毎 tick 50 RF 失う）で、プレイヤーがレンチを使うと熱に応じた段階に戻る（偽プレイヤーでは戻らない、このとき向きは変わらない）。オーバーヒートでピストンが止まり、爆発する設定なら爆発する。爆発しない設定で余分にエネルギーを減らしていたのを原作どおりやめた。以前は熱が下がると自動で戻っていた。MigrationRegressionGameTests で確認 |
| エンジン GUI | ✅ | Stone: テクスチャの炎ゲージ、Iron: 燃料/冷却液タンク（液体テクスチャ＋目盛り、ツールチップ）、両方にエネルギー台帳（出力・蓄積・熱）。メニュー同期・Shift クリックを修正。実機で確認済み |

---

## 3. 採掘と建築 (Builders)
BC を象徴する大型マシン。

### 3-1. ランドマーク (Landmarks)
| 項目 | 状態 | 備考 |
|----------------------|----|-------------------------------------------|
| ランドマーク配置 | ✅ | TileMarker 準拠: 右クリックで軸ごとに連結（同ブロックのみ・範囲64）、赤レーザー枠、レッドストーンで未連結軸に青い信号ビーム。GameTest 検証済み、描画も実機で確認済み（途中参加のプレイヤーからの見え方は未確認） |
| 範囲計算ロジック | ✅ | Utils.getNearbyAreaProvider（isValidFromLocation）で Quarry/Filler/Architect が枠に接して受け取り、ランドマークを回収 |

### 3-2. マシン (Machines)
| 項目 | 状態 | 備考 |
|----------------------|----|-------------------------------------------|
| Quarry (クァーリー) | 🔧 | TileQuarry 準拠: フレーム建設（障害物は採掘、岩盤・機械は待機）→ 列単位の掘削、Off/On/Loop、雨天減速、ヘッド周辺のアイテム回収、フレーム破損時の再建設、レンチで再起動、破壊時フレーム撤去。チャンクローディング（quarryDoChunkLoading: Quarry のチャンクと範囲の全チャンクを強制読み込み、破壊で解除、ワールド読み込み時に存在しない Quarry の分を破棄、25 チャンク相当を超える範囲は既定範囲に戻す）。GameTest 検証済み |
| Mining Well | ✅ | TileMiningWell 準拠: 真下を掘り進めて Plain Pipe を伸ばす、掘ったものは隣のインベントリ → パイプ → ドロップの順、岩盤などで停止、Off/On、撤去するとパイプも消える。Plain Pipe は何もドロップしない。GameTest（MiningWellGameTests）検証済み、LED 表示は実機で確認済み |
| Filler (フィラー) | ✅ | TileFiller 準拠: 全9パターン（パラメータ付き）、パターンを ID で保存、done の永続化、excavate、Off/On/Loop、500RF で稼働。テンプレート建設の土台（AbstractBuilder のエネルギー/建材アイテム、SchematicMask 設置、soft 判定、負の Y 座標）を修正し実際に充填できるようになった。GUI: パターン切替、パラメータ欄（クリックで切替、使わない欄は暗転、ツールチップ）、excavate ボタン、パターン名表示（GuiFiller 準拠）。建材アイテムの飛行: 打ち出し時に近くのクライアントへ送り、後から読み込んだクライアントは飛行中の分を要求（launchItem / uploadBuildersInAction 準拠）、クライアントで弧を描いて描画。GameTest 検証済み、GUI と飛行の描画は実機で確認済み（途中参加のプレイヤーからの見え方は未確認） |
| Builder (ビルダー) | ✅ | TileBuilder 準拠: スロット 0 の設計図 / テンプレートを本体と子設計図に分けて順に建築（RecursiveBlueprintBuilder）、範囲の枠表示、完成したら設計図を空きスロットへ移す（なければドロップ）、Off/On、クリエイティブではエネルギー不要、必要素材の一覧を GUI へ送る、建設途中の状態を保存。設計図は必要な素材をそのまま、テンプレートは任意のブロックを使う。GameTest 検証済み、GUI も実機で確認済み。経路マーカー（IPathProvider）: Builder の隣の経路マーカーを回収し、経路に沿って設計図を重ならない間隔で繰り返し建築（PathIterator 準拠、途中経過も保存）。GameTest 検証済み。経路のレーザー表示（原作 createLasersForPath / RenderBuilder: マーカーの中心を結ぶ縞模様のレーザー）を 2026-12-07 に実装、BuilderGameTests で確認、描画も実機で確認済み |
| Architect Table | ✅ | 範囲内を設計図・テンプレートとして記録（原作 TileArchitect / RecursiveBlueprintReader 準拠）。白紙の設計図を入れると出力スロットに記録済みの設計図が出る。Construction Marker でのリンクによる子設計図にも対応。GameTest（ArchitectGameTests）で Builder での再建築まで確認済み。GUI（名前入力・読み取り設定）は実機で確認済み |

---

## 4. シリコンとロボット (Silicon & Robotics)
高度な自動化、エンドゲームコンテンツ。

| 項目 | 状態 | 備考 |
|----------------------|----|-------------------------------------------|
| Assembly Table | ✅ | TileAssemblyTable 準拠: GUI でレシピを計画（クリックで選択/解除）し、計画したものだけをレーザーエネルギーで順番に製造。計画は保存・同期。GameTest 検証済み、GUI も実機で確認済み |
| Integration Table | ✅ | 原作の動的レシピ（IIntegrationRecipe）を移植: ゲートへの拡張追加（Pulsar / Timer / Fader / Light Sensor）と Redstone Chipset によるロジック切替（GateExpansionRecipe）、位相ファサード（AdvancedFacadeRecipe、プラグで透明状態を追加）、ロボットへのボード取り付け（RobotIntegrationRecipe）。拡張スロットは有効なレシピに合うものだけ受け付ける。データパックのレシピも併用可。GameTest（IntegrationTableGameTests）検証済み。GUI に出力プレビュー（触れないスロット、エネルギーが溜まる前から表示）と、使えない拡張スロットの×表示を追加（GameTest でプレビューを確認、GUI は実機で確認済み） |
| Charging Table | ✅ | TileChargingTable 準拠: レーザーのエネルギーをスロットのアイテムへ充電、充電するものがなければ毎 tick 10 ずつ減る、エネルギーを持てるアイテムだけ受け付ける。ロボットのアイテムは Forge のエネルギー Capability を公開（原作 IEnergyContainerItem 相当、ボードなしは充電不可）。GameTest（ChargingTableGameTests）検証済み、GUI は実機で確認済み |
| ロボット (Robots) | 🔧 | 基本動作を原作（EntityRobot / RobotRegistry / AIRobotMain）と照合: ステーションへの配置とリンク、ボードの実行、保存と読み込み、エネルギー切れでの停止、撤去時のステーション解放。登録簿の解放処理（メインステーションを保持、死亡時のみ全解放、アンロード時は保持）を原作に合わせた。ステーション（DockingStationPipe）を移植: ゲートのアクションの参照、パイプへのアイテム投入、木パイプ経由の搬出元インベントリ、液体の入出力、電力パイプの判定、アイテム要求。荷積み・荷下ろし（AIRobotLoad / AIRobotUnload）は「アイテムを提供」「アイテムを受け取る」アクションに従う。Carrier がステーション間でアイテムを運ぶことを GameTest（RobotGameTests）で確認。充電: 電力パイプに付けたステーションが、ドッキング中のロボットへ給電する（RobotStationPluggable.receiveEnergy 準拠）。安全量を下回ったロボットは電力ステーションに留まって充電する。GameTest で確認。ボード: Fluid Carrier（タンクの中身を見て積む・下ろす、GameTest で確認）、Pump（タンクの判定とフィルタ）、Planter（種の判定と植えられる場所の判定）、Delivery（アイテム要求を探して届ける）を原作どおりに実装。ロボットのタンク（1 個、バケツ 4 杯分）を正しく公開。ブロックを探すボードは空実装だった探索（AIRobotSearchBlock）を原作通りに実装して動くようになった: Miner（ステーションからつるはしを取得して採掘、道具の消耗、ドロップ）、Lumberjack、Shovelman、Leave Cutter、Harvester（AIRobotHarvest）、Farmer（くわで耕す。以前はブロックを壊していた）、Planter、Pump、Picker（拾ったアイテムを自分のインベントリへ）、Delivery（Requester の要求を届ける）。作業範囲（ActionRobotWorkInArea＋地図アイテム）の内側だけで働く。以上を GameTest（RobotBoardGameTests）で実行して確認。Butcher（動物を倒す）、Knight（敵だけを倒す）、Stripes（持っているブロックを設置）、Builder（建設マーカーの設計図を、ステーションから素材を取って建築）も実行して確認。Bomber は TNT の投下部分だけ確認（飛行から爆発までは他のテストを壊すため未実行）。専用サーバーでロボットが攻撃すると例外になる不具合、Builder ボードがサバイバルで素材を取りに行かない不具合（クリエイティブ判定が逆）を修正。剣で攻撃したときの耐久消費が攻撃者に null（`lastHurtByPlayer`）を渡して NullPointerException になっていたのを修正（Butcher / Knight のテストは攻撃自体は通るので失敗していなかった）。`/kill` などで死んだロボットが荷物・道具・装備品を落とさず消していたのを修正（`dropEquipment`）。経路探索の途中で保存されたロボットが読み込み時に NullPointerException になるのを修正（`AIRobotGotoBlock`） |

---

## 5. レンダリング・演出 (Visuals)
| 項目 | 状態 | 備考 |
|----------------------|----|-------------------------------------------|
| パイプ動的モデル | ✅ | multipart blockstate（中央 + 6 方向アーム）で接続に応じて変化。実装済み、実機で確認済み |
| アイテム輸送描画 | ✅ | ItemPipeRenderer: progress 補間、0.7 倍、最大 10 個（オリジナル準拠）。実装済み、実機で確認済み。塗られたアイテムは色の箱（item_box）に入れて描画（実機で確認済み） |
| レーザー描画 | ✅ | ランドマークの枠・信号ビーム、レーザーの光線は描画処理あり。実機で確認済み |

---

## 6. 未実装 (原作にあって存在しないもの)
2026-11-17 にソースを再調査した結果。当時は原作のソースが手元になく、BuildCraft 7.1 系の記憶との比較だった。2026-11-27 以降は 7.1.x のソースと照合している。

### 6-1. Transport
| 項目 | 状態 | 備考 |
|----------------------|----|-------------------------------------------|
| 動力パイプ Sandstone / Emerald | ✅ | 原作 PipePowerSandstone / PipePowerEmerald: 容量は丸石の 4 倍（320 RF/t）と 32 倍（2560 RF/t）。Sandstone はパイプとだけ接続（機械・エンジンの隣を通しても触れない）、Emerald は木の動力パイプと同じくエンジンから吸い出す（`WoodenEnergyPipeBehaviour` を共用、上限は素材の転送量）。PowerPipeGameTests で検証、置いたときの見た目も実機で確認済み |
| 流体・動力パイプのレシピ | ✅ | アイテムパイプ＋Pipe Sealant（緑の染料から作る、ID `pipe_waterproof`）→ 液体パイプ、アイテムパイプ＋レッドストーン → 動力パイプ（不定形）。原作どおり、液体・動力パイプ単体でアイテムパイプに戻せる。RecipeGameTests で検証 |
| ゲート本体のレシピ | ✅ | Assembly Table: チップセット＋ワイヤー（赤→青→緑→黄の順に `maxWireColor` 本）→ AND ゲート、10 万〜120 万 RF。エネルギーの値は原作 TransportSiliconRecipes と一致（10 万・20 万・40 万・60 万・80 万・120 万 RF × gateCostMultiplier、2026-12-07 に照合）。RecipeGameTests で検証 |
| ファサードの基本レシピ | ✅ | 原作 ItemFacade.addFacade: Assembly Table で構造パイプ 3 個＋ブロック → 6 個、8000 RF。`FacadeAssemblyRecipes` がリロードのたびにファサードにできるブロックごとに作る（`AssemblyRecipeManager.addDynamicSource`、同じ ID はデータパック優先）。RecipeGameTests で検証 |
| Gate Copier | ✅ | 原作 ItemGateCopier 準拠: 右クリックでゲートの条件・動作・素材・論理をコピー、Shift＋右クリックで貼り付け。ゲート以外をコピーすると消去。スロットやパラメーターが少ないゲート、論理の違うゲートには警告を出して入る分だけ貼る。コピー済みはアイコンが変わる。レシピはレンチ＋レッドストーンチップセット（不定形）。設定 `gateCopier`（原作にはない）を false にすると使えなくなる。TransportExtrasGameTests で検証、アイコンは実機で確認済み |
| Filtered Buffer | ✅ | 原作 TileFilteredBuffer / BlockFilteredBuffer / ContainerFilteredBuffer 準拠: 9 スロットそれぞれが上のフィルターと同じアイテムだけを入れる（耐久値のあるものは損耗度を問わない）、どの面からも全スロット、フィルターはスロットが空のときだけ変えられる。Shift か パイプを持っているときは GUI を開かない。コンパレーターはフィルターのあるスロットだけ数える。壊すと中身を落とす。レシピは板材・ダイヤモンドパイプ・チェスト・ピストン。TransportExtrasGameTests で検証、GUI は実機で確認済み |
| Power Adapter | ✅ | 原作 PowerAdapterPluggable 準拠のプラガブル: 付けた面をふさぎ、そこから 1 回 40 RF までをパイプ自身のバッテリー（木・ストライプなど）へ渡す（自分では貯めない）。隣の動力パイプはアダプターに機械のように接続する（プラガブルの付け外しで隣のパイプの接続も更新）。レシピは構造パイプ 6・金インゴット・石の歯車・レッドストーン → 4 個。TransportExtrasGameTests で検証、描画は実機で確認済み |

### 6-2. Core / Energy / その他
| 項目 | 状態 | 備考 |
|----------------------|----|-------------------------------------------|
| List / Debugger のレシピ | ✅ | 原作 CoreSiliconRecipes: Assembly Table で緑の染料＋レッドストーン＋紙 8 枚 → List、20000 RF。Debugger は原作にもレシピがなく、クリエイティブ専用のまま。RecipeGameTests で検証 |
| 水の湧き水の生成 | ✅ | 原作 SpringPopulate 準拠のワールド生成 Feature（`WaterSpringFeature`、約 40 チャンクに 1 つ）: 最下層 5 段の岩盤を探して湧き水ブロックを置き、その上の岩を最初の空気まで水にする。オーバーワールドのみ。設定 `generateWaterSprings` で無効化（湧き水ブロックの給水も止まる）。WorldgenGameTests で検証 |
| 油田の生成 | ✅ | 原作 OilPopulate.generateOil を Feature 化（`OilWellFeature`、チャンクごとに 1 回）: 大型 0.04%・中型 0.1%（砂地・タイガは 3 倍）、地表の油溜まり 2%（砂地・タイガのみ）、地下 20〜29 の球状鉱床と噴出柱、大型の 1/4 は岩盤に油の湧き水。チャンクの読み込みイベントで書き換える方式とバニラ湖での油の池は廃止。Feature は周囲 1 チャンクまでしか変更できないため、大型油田の周りの油溜まりは半径を縮める（原作は 25〜44）。Desert / Ocean Oil Field バイオーム（下記）では油田の確率がさらに 30 倍（原作 excessiveBiomes）。WorldgenGameTests で確率と登録を検証、生成は 576 チャンクの試験生成で確認 |
| Desert / Ocean Oil Field バイオーム | ✅ | 原作 GenLayerAddOilDesert / GenLayerAddOilOcean 準拠: 気候ではなく、バニラの砂漠・海の一部を、ワールドシードでずらした Simplex ノイズが強い場所（砂漠: 0.001 倍・0.7 超、海: 0.0005 倍・0.9 超）だけ塗り替える。Forge 1.20.1 にはオーバーワールドへバイオームを足す API がない（`BiomeManager.addAdditionalOverworldBiomes` は生成につながっていない）ため、`MultiNoiseBiomeSourceMixin` で `getNoiseBiome` の結果を置き換え、`collectPossibleBiomes` に加える。中身はバニラの砂漠・海の写し。他のワールド生成 MOD と同時に使ったときの優先は保証しない。WorldgenGameTests で実際のオーバーワールドの置き換えを検証、両方のバイオームが出ることは実機で確認済み |
| コンパレーター出力 | ✅ | 原作で出力のあったブロックだけ: Tank（積んだ列全体の液体量 × 15 ÷ 容量、列のすべてのタンクが同じ値、注入・排出・破壊で更新）、Hopper（全スロット）、Requester（要求のあるスロット）、Filtered Buffer（フィルターのあるスロット）。インベントリは原作 BlockBuildCraft の式（`ComparatorHelper`）。ComparatorGameTests で検証 |
| Tablet | — | 原作 7.1 でも `DEVELOPER_MODE`（false）のときしか登録されないアイテムのため実装しない。API（`api/tablet`）は残す |
| 実績 (Advancement) | ✅ | 原作 7.1 の実績 20 個を進捗に（歯車 5・レンチ・エンジン 3・自動作業台・採掘井戸・精製機・組立台・レーザー・採掘機・設計台・建築機・設計図・テンプレート・電子ライブラリ）。原作どおりそのアイテムをクラフトしたときに達成（独自トリガー `bcreborncore:crafted_item`、拾っただけでは達成しない）、親子関係も原作どおり、名前は原作の英語と日本語訳。AdvancementGameTests で検証 |
| Breaker ロボット | — | 原作 7.1 のボード一覧（robotics/boards）に存在しないため実装しない |
| エンジン用ゲート条件 | ✅ | 原作 EnergyStatementProvider / TriggerEngineHeat / TriggerFuelBelowThreshold / TriggerCoolantBelowThreshold: エンジンの隣のゲートに熱段階 5 種（青・緑・黄・赤・過熱）、燃焼エンジンなら燃料・冷却液が 25% / 50% 未満。以前はクラスがなく出てこなかった。GameTest で確認 |
| パイプの塗装（ガラス色） | ✅ | 原作 TileGenericPipe.glassColor / PipeColoringRecipe / BlockGenericPipe.recolourBlock 準拠（2026-11-24）: 同じ種類のパイプ 8 本＋染料 → 8 本の色付きパイプ（色付きでも塗り直せる）、同じ種類のパイプ＋水バケツ → 色落とし（バケツは空で戻る）。色の違うパイプ同士はつながらない（片方が無色ならつながる）。ペイントブラシで塗る、無色のブラシで落とす（プラグ・ファサードでふさいだ面からは塗れない）。色は Lapis / Daizuli の色（`pipeColor`）とは別の値 `GlassColor`。アイテムでは `BlockEntityTag.GlassColor`（原作はダメージ値）で、壊すとルートテーブルの copy_nbt で色付きのまま落ち、置くと色を引き継いで接続を計算し直す。ピックブロックも色付き。描画は原作の `pipe_stained_overlay` を色で染めて全面に重ねる（`StainedPipeModel`）、ツールチップに色。以前はペイントブラシがブロックではなくブロックエンティティの `IColoredBlock` を探していたため、パイプには何も起きなかった。StainedPipeGameTests で検証、見た目は実機で確認済み。材料の数（染料 1 個にパイプ 8 本）と水バケツでの色落とし（本数は任意）は原作 PipeColoringRecipe と一致、2026-12-07 に照合 |
| エンジンの設計図対応 | ✅ | 原作 SchematicEngine 準拠（2026-11-24、`SchematicEngine`）: 木・石・鉄のエンジンは向きだけを記録し、停止状態で置く。原作は tile NBT から進捗・エネルギー・熱・タンクを消していたが、本実装の向きはブロックステートの `FACING` なので、ブロックエンティティのデータは持ち込まない（燃料も複製されない）。必要素材はエンジン 1 個。クリエイティブエンジンはクリエイティブ専用のまま。`EngineBlock` に `rotate` / `mirror` を追加し、設計図の回転で横向きのエンジンも回る（上下向きはそのまま）。以前はブロックエンティティを持つため自動登録でクリエイティブ専用になり、サバイバルの Builder では建てられなかった。BuilderGameTests（`builderBuildsEngineWithItsOrientation` / `engineSchematicRotatesAndKeepsCreativeOnly`）で検証 |
| パイプのツールチップ | ✅ | 原作 PipeToolTipManager 準拠（2026-11-27、`PipeToolTips`）: `tip.<原作のクラス名>` の説明（原作の英語と日本語訳）、動力パイプは `%d RF/t`・液体パイプは `%d mB/t`（表示設定 hidePowerValues / hideFluidValues で隠す）、Shift 中は `tip.shift.<クラス名>`。OriginalExtrasGameTests で行の組み立てを検証、表示は実機で確認済み |
| `/buildcraft` コマンド | ✅ | 原作 RootCommand("buildcraft") 準拠（別名 `/bc`）: `version`（MOD と Minecraft の版）、`op` / `deop`（サーバー管理者のみ、機械やロボットが使う `[BuildCraft]` のプレイヤーに OP 権限を付ける / 外す）。原作の `changelog` は Web から取得するため実装しない。OriginalExtrasGameTests で検証 |
| Pump の対象ディメンション設定 | ✅ | 原作 PumpDimensionList 準拠（`pumpDimensionControl`、既定 `+/*/*,+/-1/lava`）: `+/` 許可・`-/` 禁止、`*` は何でも、後の項目が優先、どれにも当たらなければ禁止。ディメンションは ID か原作の番号（-1 / 0 / 1）、液体は ID か原作の名前。書式が誤っていれば既定値で動きエラーを記録（原作は起動に失敗）。OriginalExtrasGameTests で検証 |

## 7. スタブ・原作と異なる実装 (未対応)
10 章の「意図的な差異」とは別で、原作に合わせる余地があるもの。

### 7-1. クラスはあるが中身がスタブ
| 項目 | 状態 | 備考 |
|----------------------|----|-------------------------------------------|
| ゲート拡張 Timer / Fader / Light Sensor | ✅ | 原作 GateExpansionTimer / RedstoneFader / LightSensor 準拠: Timer は 5 / 10 / 15 秒ごとに 5 tick 有効になるトリガー 3 種、Fader は「入力がちょうど N」のトリガーと「N を出力」のアクション（N = 1〜15。以前は 0〜14 で作られていた）、Light Sensor はゲート前方のブロック光で明 / 暗のトリガー。GameTest（GateExpansionGameTests）で確認 |
| Stamping Table | ✅ | 原作 TileStampingTable 準拠: 入力 1 個を 1 個だけのクラフトレシピに通す（原木 → 板材など）、Package は中の 3×3 をそのままレシピに、レシピがなければそのまま出力へ。容器の残り（空き瓶など）はスロット 2〜4、あふれたら隣のインベントリか上に落とす。1 個 400 RF、Package は中のスタック数 × 400 RF。メニューにエネルギーの同期を追加（進捗バーが出なかった）。GameTest で確認 |
| Zone Planner | ✅ | TileZonePlan / ContainerZonePlan / GuiZonePlan 準拠で実装: 地図データ（MapManager）をサーバー起動時に開始して `<world>/buildcraft/zonemap` に保存、地図画像の計算、ブロック前面のプレビュー、地図アイテムへの範囲書き込み（KIND_ZONE、名前付き）と取り込み、画面の操作（色の選択、左ドラッグで塗る・Shift で消す、右ドラッグで移動、ホイールで拡大縮小、名前欄）。以前は GUI が開かず（`createMenu` が null）、MapManager も起動していなかった。GameTest（MachineGuiGameTests）で書き込み・取り込み・地図計算を確認、画面は実機で確認済み |
| Blueprint Library | ✅ | TileBlueprintLibrary 準拠で実装: スロット 0 の設計図・テンプレート・本をプレイヤーのライブラリ（ゲームフォルダの `blueprints`）へ保存、選んだ項目をスロット 2 のアイテムへ書き込み（分割アップロード）、一覧の選択・削除はクライアント側。進捗はサーバーで進める（以前はクライアントだけで進み、何も起きなかった）。本の型ハンドラーの名前と読み込みの不具合も修正。GameTest で保存・読み込み・本の往復を確認、画面とクライアントとのやり取りは実機で確認済み |
| Requester | ✅ | GuiRequester 準拠: 左の 20 枠をクリックすると手に持ったアイテム（個数ごと）が要求になる、空の手で解除。以前は要求を設定する手段がなかった。GameTest で確認、画面は実機で確認済み |
| List | 🔧 | 1.20 ではアイテムが 1 種類のため、旧形式のデータを持つリストだけ旧 GUI、それ以外は新 GUI を開く（以前は常に旧 GUI）。名前が空のときに表示名が消える不具合を修正。旧 GUI も使えるように直した（2026-12-31） |
| ストライプパイプ | ✅ | 原作 PipeItemsStripes 準拠: 開いた端から落ちるアイテムを登録済みのストライプハンドラ（原作の優先度順）に通し、ハンドラが使わなければそのまま落とす（`ItemPipeBehaviour.onDropItem`）。アイテムパイプが届くとパイプが 1 ブロック伸び（`PipeExtensionListener`: ストライプパイプを中身ごと前へ移し、元の位置に届いたパイプを置く）、Void パイプなら 1 ブロック縮んで外したパイプを送り返す。他の種類のパイプは前に置く。動力（16000 RF、640 RF/t）があれば前のブロックを 10 RF で壊し、ドロップをパイプへ戻す（岩盤・液体は壊さない、トロッコはハンドラが壊す）。ゲートの「パイプの向き」で作業面を選べる。StripesGameTests で検証 |
| Pump | ✅ | 管は空気中を 1 ブロック 10 RF で下り、液面で止まってその層を汲み上げる（残っていた TODO は液面では何もしない分岐で、汲み上げは直後の処理が担当）。PumpRegressionGameTests で液面まで下りることを検証 |

### 7-2. 原作と異なる挙動
2026-11-18 に木パイプ系の向き、Emerald パイプの GUI、Bomber を原作に合わせた。意図的な差異は 10 章。

| 項目 | 状態 | 備考 |
|----------------------|----|-------------------------------------------|
| 木 / Emerald の液体パイプの抽出にエネルギーが要らない | ✅ | 原作 PipeFluidsWood / PipeFluidsEmerald と照合して修正（`FluidExtractionBattery`）: 受けた RF 1 につき 50 mB を引き出せる量として貯め（上限 1000 mB、エンジンには 20 RF の電池に見える）、毎 tick 素材の流量まで引き出して、引き出せたかどうかに関わらず流量分を減らす。引き出した液体はその面からパイプに入れるので、その面は入力扱いになる。Emerald はフィルターの液体だけ。GateGuiFluidGameTests で確認 |

---

## 🚀 ROADMAP: 今後のリリース計画

### Phase 1: 輸送と UI の完成 (Transport & UI)
*   [x] Diamond Pipe フィルター GUI / Iron Pipe 出力切替の実装（設定の保存と同期）
*   [x] Diamond Pipe GUI の実機確認
*   [x] Iron Pipe 出力方向の描画（出力以外の面を solid 表示）
*   [x] パイプ内アイテムレンダリングの実装 (ワクワク感の向上)
*   [x] パイプの動的接続モデル (見た目の改善)
*   [x] Phase 1 描画系の実機確認（アイテム移動・接続形状・Iron 出力面）

### Phase 2: 採掘と建築の始動 (Heavy Machines & Logic)
*   [x] ランドマーク (Landmark) とレーザー表示の実装（実機で確認済み）
*   [x] クァーリー (Quarry) の動作開始 (フレーム設置、掘削、アイテム排出、チャンクローディング)
*   [x] フィラー (Filler) の基本パターン動作とパラメータ / excavate の GUI（実機で確認済み）

### Phase 3: ゲートと論理制御 (Logistics & Silicon)
*   [x] ゲート (Gate) の基本システム (Trigger/Action)：解決・パイプへの通知・レッドストーン出力・機械制御・ワイヤー・Valve・Lapis 色・電力制限
*   [x] ゲート GUI の実機確認
*   [x] Emzuli / Daizuli の原作準拠化とゲートアクション（抽出プリセット・色・方向）
*   [x] 基本的なチップ製造 (Assembly Table)（GUI も実機で確認済み）

### Phase 4: 高度な自動化と仕上げ (Advanced Features & Polish)
*   [x] ロボット (Robotics) システム（全ボードを GameTest で確認。Bomber の飛行〜爆発のみ未実行）
*   [x] 外装 (Facade) の位相ファサード（ワイヤーで切替、透明状態）
*   [x] エンジンの爆発・オーバーヒートのバランス調整（2026-12-07、原作と照合。Creative Engine の出力モードも実装）
*   [x] プラグ / レンズ (Plug / Lens)（実機で確認済み）
*   [x] 液体パイプ内の液体描画（実機で確認済み）

### Phase 5: 原作との差分の解消 (6 章・7 章)
*   [x] 流体・動力パイプ、ゲート、ファサードのレシピ（Pipe Sealant を含む）
*   [x] 動力パイプ Sandstone / Emerald、List のレシピ、液体・動力パイプからアイテムパイプへの逆変換
*   [x] ゲート拡張 Timer / Fader / Light Sensor の接続
*   [x] Stamping Table
*   [x] Zone Planner の地図、Blueprint Library の一覧と同期、Requester の要求設定（実機で確認済み）
*   [x] 木パイプの搬出を原作の方式へ（2026-11-18、WoodExtractionGameTests）
*   [x] ストライプパイプを原作の方式へ（ハンドラ、パイプの延長と縮小、動力での破壊）
*   [x] 湧き水・油田の生成（Oil Desert / Oil Ocean バイオームは除く）
*   [x] Gate Copier / Filtered Buffer / Power Adapter

### Phase 6: 残りの差分 (6-2・7-1・7-2 の残り)
*   [x] Pump の液面処理（7-1）
*   [x] 木パイプ系の向き（原作 PipeLogicWood: 有効な面を保ち、無効になったら次へ、レンチは狙ったアームの面へ、中央なら次の有効な面へ。液体の木・Emerald パイプも）、Emerald パイプの GUI（素手で開く、フィルターは 1 組、モードはボタン）（7-2）
*   [x] Bomber の TNT 投下（7-2: 原作と照合済み。ロボットを TNT の持ち主にし、点火音を鳴らす）
*   [x] コンパレーター出力（タンクなど、6-2）
*   [x] Oil Desert / Oil Ocean バイオーム（6-2、依存を増やさず Mixin で）
*   [x] 実績（原作の 20 個）。Tablet は原作でも開発者モード専用のため実装しない（6-2）

---

## 8. 実機確認チェックリスト
GameTest（`runGameTestServer`）はサーバー側の挙動だけを検証する。以下は `runClient` で目視確認する項目の一覧で、2026-12-31 までに確認した（結果は `docs/client-verification-results.md`）。まだ見ていないものは 12-2 にまとめた。

### A. 前回見つかった不具合の修正確認
| 対象 | 確認すること |
|---|---|
| 液体パイプ → Tank | 液体がパイプに留まらず受け側の Tank へ移る |
| Filtered Buffer のブロック | 欠損テクスチャにならない（生成物をコミットした 2026-11-24 以降のチェックアウトで） |
| Filler / Builder / Architect | インベントリの見出し（`container.inventory`）が翻訳される |
| Requester | タイトルが要求枠と重ならない（原作どおり描かない） |
| Emzuli Pipe GUI | 設定が再ログイン後も残る |

### B. 作り直した・新しい画面
| 対象 | 確認すること |
|---|---|
| ゲート GUI | 素材ごとの背景と配置、条件・動作のアイコン、左右クリック・ホイール・Shift クリック、パラメータ枠（アイテム・方向など）、稼働ランプ、条件・動作の名前の翻訳 |
| Emerald Pipe GUI | 素手の右クリックで開く（パイプを持っていると開かない）、フィルター 9 枠、ホワイトリスト / ブラックリスト / ラウンドロビンのボタン（選択中が押された見た目、ツールチップ）、レンチで向きが変わってもフィルターが残る |
| Emerald 液体パイプ GUI | 素手の右クリックで開く、フィルター枠 |
| Filtered Buffer | フィルター 9 枠と保管 9 枠、物の入ったスロットのフィルターは変えられない |
| Integration Table | 出力プレビュー（101,36 のスロット）、使えない拡張スロットの×表示 |
| Assembly Table | 右の 3×4 レシピ欄、クリックで計画・解除、計画中 / 製造中 / 材料不足の枠、エネルギーバー |
| Filler | 各パターンで実際に充填・整地される、パラメータ欄のアイコンとクリック、パターン名 |
| Builder | 範囲の枠、必要素材の一覧、設計図を入れると建築が始まり完成で設計図が戻る |
| Zone Planner | 地図が表示される、色を選んで左ドラッグで塗る・Shift＋ドラッグで消す、右ドラッグで移動・ホイールで拡大縮小、名前欄、地図アイテムの書き込みと進捗バー、ブロック前面のプレビュー |
| Blueprint Library | 一覧に `blueprints` フォルダの中身が出る、設計図を入れると一覧に増える、選んでから白紙を入れると書き込まれる、削除ボタン |
| Requester | 左の要求枠に持っているアイテムと個数が表示される、ツールチップ |
| エンジン GUI | Stone の炎ゲージ、Iron の燃料 / 冷却液タンク、右側のエネルギー台帳 |

### C. 描画
| 対象 | 確認すること |
|---|---|
| パイプ | 接続形状、パイプ内を移動するアイテム、塗られたアイテムが色の箱に入って流れる |
| 色付きパイプ | 染めたガラスが色で重なる（Lapis / Daizuli・木の抽出面でも）、Lapis / Daizuli が色ごとのテクスチャ、レンチ・染料で変えるとすぐ描き直される、ちらつかない、ツールチップの色 |
| 木パイプ系の抽出面 | 抽出面のアームが solid テクスチャ、レンチで切り替えるとすぐ変わる |
| 液体パイプ | 水位が滑らかに上下する、垂直は柱、流れのテクスチャが進行方向へ動く、満水で途切れない、面の欠け・重なりがない、溶岩が暗所で光る |
| プラグ / レンズ / Power Adapter | プラグの板、付けた面のアームが消える。レンズ / フィルターの枠と色付きガラス、アイテムの色付きアイコン。アダプターの板と台、動力パイプのアームがアダプターへ伸びる |
| 位相ファサード | ワイヤーの信号で表示ブロックが切り替わる、透明状態で消える |
| パイプワイヤー | 信号ありで発光 |
| ランドマーク | 赤い枠、レッドストーンで未連結軸の青いビーム、後から入ったプレイヤーにも見える |
| Quarry | フレーム建設、ヘッドとアームの動き |
| 建材アイテム | Filler / Builder から置き場所へ弧を描いて飛ぶ、途中で入ったプレイヤーにも見える |
| エンジン | ピストンが飛ばずに動く |
| Builder の経路 | 経路マーカーを回収した Builder から、マーカーの中心を結ぶ縞模様のレーザーが見える、遠くからでも消えない |
| オーバーヒートしたエンジン | 熱が下がっても止まったまま、レンチを使うと動き出す（向きは変わらない） |
| Creative Engine | レンチで出力が 20→40→…→1280 RF/t と変わりチャットに出る、モードが上がるとピストンが速くなる、レッドストーンを切ると止まる |

### D. アイテム・その他
| 対象 | 確認すること |
|---|---|
| Gate Copier | コピー済みでアイコンが変わる、チャットのメッセージ |
| パイプのツールチップ | 説明・RF/t・mB/t の行、Shift で追加の行、日本語表示 |
| 進捗（原作の実績） | 進捗画面のタブと 20 個の配置、クラフトで達成されトーストが出る、名前と説明の翻訳 |
| 油田バイオーム | Desert / Ocean Oil Field が出る（新しいチャンク）、空・水・草の色、F3 のバイオーム名（翻訳） |

---

### 8-1. 実機確認の結果 (2026-11-21)
確認済み: Diamond Pipe の GUI と挙動、Iron Pipe の出力面、パイプワイヤーの形と色ごとの角、液体パイプの基本形（水平は下に溜まる、垂直は柱）、Emzuli Pipe GUI（再ログイン後の保持は 2026-12-08 に確認）、Assembly Table の静的な GUI、Filler GUI のパターン切替と excavate。

| 不具合 | 状態 | 備考 |
|---|---|---|
| ゲート GUI が条件・アクションを文字ボタンの順送りで選ぶ | ✅ | 原作 7.1 の GuiGateInterface / ContainerGateInterface に合わせて作り直し: 素材ごとのアイコンスロット配置（原作の座標）、左クリック / ホイール上で次、右クリック / ホイール下で前、Shift クリックで解除、パラメータ枠は手に持ったアイテムでクリック、行ごとの稼働ランプ、素材ごとの背景と高さ。候補は開いたときにサーバーで作り（パラメータ枠が足りない文は除く、ID 順）画面を開くデータで送る。条件・動作のアイコンはアトラスに載っておらず読み込みも呼ばれていなかった（`assets/minecraft/atlases/blocks.json` と `StatementManager.registerIcons`）。GateGuiFluidGameTests で候補・クリック・パラメータ・稼働状態を確認、画面は実機で確認済み（7.2 以降の一覧から選ぶ方式ではない） |
| Emzuli のゲートアクションが `Mat error: <色> Extraction Preset` と表示される | ✅ | `StringUtils.localize` が `I18n.get` を引数なしで呼び、`%s` を含む訳文が "Format error" になっていた。訳文をそのまま返すように修正（ゲートの条件・アクション 12 種の名前が同じ原因）。色の名前も存在しない `color.*` からバニラの `color.minecraft.*` に変更。実機で再確認済み |
| パイプにワイヤーを付けても、ゲートのアクション候補にその色のワイヤー信号が出ない | ✅ | 原作どおりの仕様と確認: ゲートの素材が扱えるワイヤーの色数まで（レッドストーン: 赤のみ、鉄: 赤・青、金: 赤・青・緑、ダイヤ / エメラルド: 4 色、クォーツ: 3 色）。GameTest で確認。旧 GUI は候補を文字で順送りしていたため見つけにくかった |
| 液体がパイプ内に 1000 mB で留まり、受け側の Tank へ移らない | ✅ | 木・Emerald の液体パイプが、引き出したタンクへ液体を押し戻していた（原作 PipeFluidsWood.outputOpen は引き出す面を出口にしない）ため修正。満杯のパイプが隣のタンクへ空になること、木の液体パイプからタンクへ移ることを GameTest で確認。実機で再確認済み |
| 満水の液体パイプの描画が白い塊状に途切れる | ✅ | 再現せず: 2026-12-08 と 2026-12-13 に、水・溶岩・原油、直線・角・垂直、複数の素材の満水のパイプを見たが、途切れや白い塊は出なかった（原因は未特定のまま。再発したらスクリーンショットと条件を残す） |
| Filtered Buffer のブロックが欠損テクスチャ | ✅ | 原因（2026-11-24）: `src/generated/` は `.gitignore` で除外されていて、blockstate・モデル・ルートテーブル・レシピはどれもコミットされていない。チェックアウトごとに `runData` を実行する必要があり、Filtered Buffer より前に `runData` したチェックアウトでは欠損になる。テクスチャ・blockstate・モデルの中身は正しい。生成物をコミットするようにし、実機で再確認済み |
| Integration Table の使えない拡張スロットに × が出ない（空のとき） | ✅ | 原作どおり（2026-11-27 に GuiIntegrationTable / TileIntegrationTable と照合）: × は入力に合うレシピがあるときだけ、そのレシピの最大拡張数より大きい番号の拡張スロットに、中身の有無に関係なく描く。入力が空ならレシピがないので × は出ない。実装は同じ条件 |
| Filler（ほか Builder / Architect）の `gui.inventory` が翻訳されない | ✅ | 1.20.1 のキー `container.inventory` に変更。実機で再確認済み |
| Requester のタイトルが最上段の要求枠と重なる | ✅ | 原作 GuiRequester どおりタイトルを描かない。実機で再確認済み |

## 8-2. ロボット・電力の回帰テスト (既存の範囲と不足)
2026-11-17 時点。外部レビュー（GitHub 上の `RobotGameTests` だけを見たもの）では「Pump / Planter / Delivery の専用テストなし」とされたが、未プッシュの `RobotBoardGameTests` に `pumpTakesFluidSource` / `planterPlantsSeed` / `deliveryBringsRequestedItems` がある。CI（`ci.yml`）は `runGameTestServer` を実行するので、合否はプッシュ後の CI で記録する。2026-11-17 にローカルで `runGameTestServer` を実行し、追加した 3 本を含む 150 本すべて成功。その後の 3 本を加えて 153 本、`RobotEdgeCaseGameTests` の 13 本を加えて 167 本すべて成功。

### 既存テスト
| テスト | 確認していること | 確認していないこと |
|---|---|---|
| `RobotGameTests.robotLinksToStationAndSurvivesSaving` | 生成、ステーションとの相互リンク、登録、ボード、NBT から作ったコピーの ID・電力・ボード、`discard()` でのステーション解放 | コピーをワールドに戻して動作が再開すること、チャンクの再読み込み、死亡時の解放、配送中の予約 |
| `RobotGameTests.dockedRobotSurvivesUnloadingItsChunk` | 離れたチャンクのロボットをアンロードすると登録から外れ、読み込み直すと 1 台だけ戻り、リンクとドッキングとボードを保つ | 荷物を運んでいる途中のアンロード |
| `RobotGameTests.robotWithoutEnergyShutsDown` | 電力 0 で生存したまま Shutdown | 停止中の荷物の保持、再充電後の復帰 |
| `RobotGameTests.carrierMovesItemsBetweenStations` | 提供アクションなしでは取れない、鉄 5 個を全部運び搬出元が空になる | 満載・部分受け入れ、NORTH 以外の面（搬送先満杯は `carrierLoadIsDroppedWhereTheDestinationIsFull`） |
| `RobotGameTests.powerPipeStationChargesRobot` | 電力パイプのステーションで充電され、充電中はドッキングを保つ | 満充電で止まること、有限の電源、通常の機械との分配 |
| `RobotGameTests.fluidCarrierMovesFluidBetweenStations` | タンク 1 個・4000 mB・初期は空、木パイプ側から積み、ロボット 1 杯分（4000 mB）以上が届く。毎 tick「元タンク＋元パイプ＋ロボット＋先パイプ＋先タンク = 8000」とロボットの 4000 mB 上限を確認 | — （搬送先満杯・別の液体は `fluidUnloading*`、フィルタは `fluidLoadingFollowsTheFilters`） |
| `RobotGameTests.powerPipeStationSharesNetworkWithMachine` | 同じ電力パイプにステーションと Refinery を置き、両方に電力が届く、どちらも容量を超えない | PowerMode での制限（有限の電源は 2026-12-07 から: Creative Engine が M2 の 20 RF/t になり、受け取った合計が出力を超えないことも確認） |
| `RobotBoardGameTests.deadDeliveryRobotReleasesItsReservations` | 要求を予約した Delivery ロボットを `kill()` すると、死亡演出（20 tick）のあとに除去された時点で、要求・要求元ステーション・メインステーションが解放され、2 台目が同じ要求を 3 個だけ届ける。死亡演出中は除去前なので予約は残り、AI も動き続ける | 積んだあと・一部を届けたあとの死亡、ステーション破壊 |
| `RobotBoardGameTests.deliveryResumesAfterReload` | 要求の 3 個を積んだ Delivery ロボットを保存してアンロードし、読み込み直すと、荷物と要求を保ったまま 1 回だけ届ける（チェスト 5 個、要求先 3 個） | 一部を届けたあとの保存、ワールドの再起動そのもの |
| `RobotGameTests.killedRobotDropsWhatItCarries` | `kill()` したロボットが持っていた鉄 5 個を落とし、ステーションを解放する | — （道具・装備品は `killedRobotDropsItsToolAndWearables`） |
| `RobotGameTests.killedRobotDropsItsToolAndWearables` | 倒されたロボットが手の道具（つるはし）と装備品（革の帽子）を 1 個ずつ落とし、装備品が残らない（原作 EntityRobot.dropEquipment） | — |
| `RobotGameTests.carrierLoadIsDroppedWhereTheDestinationIsFull` | 搬送先のチェストに 2 個分しか空きがないとき、Carrier は 5 個をすべてステーションのパイプへ下ろし、チェストに 2 個、残り 3 個はパイプが落とす（原作どおり、パイプは行き先がなければ落とす）。なくならない | 落ちたアイテムを誰が拾うか（ほかのテストの Picker が拾うことがある） |
| `RobotGameTests.fullRobotLeavesPowerToMachine` | 満充電のロボットのステーションは電力を受け取らず、隣の Refinery が満タンになる | 有限の電源 |
| `RobotBoardGameTests.twoDeliveryRobotsDeliverOneRequestOnce` | 2 台の Delivery ロボット（それぞれのホームとチェスト）と 1 つの要求: 予約した 1 台だけが積み、要求は 1 回だけ届き、毎 tick 鉄の総数が変わらない、終わると要求とステーションが解放される | — （3 台・要求 2 つは `threeDeliveryRobotsFillTwoRequestsOnce`） |
| `RobotBoardGameTests.threeDeliveryRobotsFillTwoRequestsOnce` | 3 台の Delivery ロボット（それぞれのホームとチェスト）と、1 つの Requester の 2 つの要求（鉄 3 個・2 個）: 積むのは要求を予約したロボットだけで同時に最大 2 台、それぞれの要求はちょうど 1 回だけ満たされ、毎 tick 鉄の総数（24）が変わらない。終わると要求とステーションが解放される | — （要求元が 2 つの Requester のときは `twoDeliveryRobotsServeTwoRequesters`） |
| `RobotBoardGameTests.twoDeliveryRobotsServeTwoRequesters` | 2 台の Delivery ロボットと、別々のステーションの隣にある 2 つの Requester（鉄 3 個・2 個）: それぞれ求めた数をちょうど 1 回受け取り、毎 tick 鉄の総数（16）が変わらない | — |
| `RobotBoardGameTests.deliveryRobotDyingAfterPartOfTheRequestsLeavesTheRestToAnother` | 2 つの要求の片方を届けたあと、もう片方を積んだまま死んだロボットは荷物を落として要求とステーションを解放し、2 台目が残りを届ける、鉄・金とも増減しない | 落とした荷物を自動で拾い直すこと（テストで箱に戻している） |
| `RobotBoardGameTests.robotShutsDownWhenItsMainStationIsBroken` | 積んだあとにホームのパイプを壊すと、ステーションは登録から消え、ロボットはリンクを失って原作どおりその場で停止（no docking station）、生きたまま荷物を保持 | 停止後に新しいステーションへ付け直す操作 |
| `RobotBoardGameTests.deliveryRobotServesTheSameRequestRoundAfterRound` | 同じ要求を 5 回続けて届ける（毎回要求側の在庫を消費、ホームに「起こす」アクション）、各回ちょうど 3 個、毎 tick 総数が変わらず、電力切れしない。これで `AIRobotGotoStation` が原作と違いブロック資源を予約して解放せず、同じステーションへ 2 回目以降行けなかった不具合を見つけて修正 | 数万 tick の運転、チャンクのアンロードをまたぐ運転 |
| `RobotBoardGameTests.pumpTakesFluidSource` | 水源 1 個を汲んでタンクに 1000 mB、水源が消える | — （液体がないときは `pumpWithoutSourceSleeps`、フィルタ不一致は `pumpFilterLeavesOtherFluids`。タンクに何か残っていれば先に下ろすので、残り容量不足にはならない） |
| `RobotBoardGameTests.planterPlantsSeed` | 耕地に小麦の種を植える | — （`RobotEdgeCaseGameTests` の planter の 3 本） |
| `RobotBoardGameTests.deliveryBringsRequestedItems` | 要求 3 個を届け、要求が満たされ、チェストから 3 個だけ減る | 要求の保存・復元、2 台が同じ要求を取り合う、要求先の消失 |
| `RobotBoardGameTests`（その他のボード） | Miner / Lumberjack / Harvester / Farmer / Shovelman / Leave Cutter / Picker / Butcher / Knight / Stripes / Builder を実行、Bomber は TNT の点火まで | 道具が摩耗しきったときの返却（バニラの道具は耐久 0 で壊れるため起きにくい） |
| `ChargingTableGameTests` | Charging Table でロボットのアイテムを充電、ボードなしは電力を持たない | — |
| `TransportCompatibilityGameTests.powerSplitExcludesInputAndUsesRemainingDemand` | 電力パイプが入力側を除き、残りの需要で分ける | ステーションと通常の機械が同じ電力網にある場合 |
| `RobotEdgeCaseGameTests.stationWorksOnEverySide` | ステーション 6 面（UP / DOWN / EAST / WEST / NORTH / SOUTH）とゲートの面の 9 通りで、登録・提供アクション・ロボットのリンクとドッキング（SOUTH のときはチェストを北に置く） | — |
| `RobotEdgeCaseGameTests.loadingStopsAtRobotCapacity` | 満載なら積まない、要求数だけ積む、在庫より多く求めたら在るだけ積む。スタックは丸ごと入るスロットにしか入らない（62 個のスロットに 5 個は入らず、2 個なら入る。原作 `isItemValidForSlot` どおり） | — |
| `RobotEdgeCaseGameTests.fluidLoadingStopsAtTankCapacityAndFluid` | 3999 mB のロボットは 1 mB だけ積み、満タンなら積まない、溶岩を持っていたら水を積まない | — |
| `RobotEdgeCaseGameTests.fluidLoadingFollowsTheFilters` | 「液体を提供」のパラメータに溶岩を指定したステーションは、水だけ受け取るロボットにも溶岩だけ受け取るロボットにも水を渡さない。水を指定すれば水を受け取るロボットに渡す。原作 ActionRobotFilter.canInteractWithFluid どおり、パラメータはロボットのフィルタとしか照合しないので、フィルタのないロボットは溶岩を指定したステーションからも水を積む | — |
| `RobotEdgeCaseGameTests.fluidUnloadingKeepsWhatTheTargetRefuses` / `fluidUnloadingFillsOnlyTheRoomLeft` | 別の液体のタンクには混ざらず、空きが少ないタンクは空き分だけ満たす。毎 tick 総量が一定 | — |
| `RobotEdgeCaseGameTests.brokenRequestingStationIsDeliveredOnceRebuilt` | 要求の予約中に要求元ステーションを壊すと登録から消え、作り直すと 1 回だけ届く。毎 tick 鉄の総数（チェスト＋要求先＋ロボット＋地面）が 8 | メインステーションの破壊 |
| `RobotEdgeCaseGameTests.partlyFulfilledRequestResumesAfterReload` | 3 個中 1 個を持つ要求先には 2 個だけ積み、積んだまま読み込み直しても 1 回だけ届く | — |
| `RobotEdgeCaseGameTests.limitedPowerPipeCapsStationAndMachine` | PowerMode M2（20 RF/t）の鉄の電力パイプから、ステーションと Refinery が受け取る合計が 200 tick で上限（＋パイプの蓄え 1 tick 分）を超えない | — |
| `RobotEdgeCaseGameTests.pumpHoldingOtherFluidLeavesSource` / `pumpFilterLeavesOtherFluids` | 溶岩を持つ Pump、溶岩フィルタの Pump は水源を汲まない | — |
| `RobotEdgeCaseGameTests.planterKeepsSeedsWithoutSoil` / `planterPlacesNothingThatIsNotASeed` | 石の上には植えず種を減らさない、種でないものは置かない | — |
| `RobotEdgeCaseGameTests.planterSkipsSoilThatIsCovered` / `pumpWithoutSourceSleeps` / `minerWithoutPickaxeLeavesOre` | 上にじゅうたんがある耕地には植えず種を減らさない、作業範囲に水源がない Pump は何も持たない、ステーションにつるはしがない Miner はシャベルを取らず鉱石を残す。3 本とも最後は眠る（AIRobotSleep）。ブロックの探索は原作どおり 1000 tick で諦めるので、その後で確かめる | — |
| `RobotEdgeCaseGameTests.shutDownRobotKeepsItsLoad` / `lowRobotRechargesThenWorks` | 電力切れで停止しても荷物と液体を保つ。安全量を下回ったロボットは電力ステーションで充電してから植える | 停止したロボットはその場では再開しない（原作どおり、回収して充電する） |

### 残り
2026-11-27 に Delivery ロボットの 2 台同時の取り合い、一部を届けたあとの死亡、メインステーションの破壊、連続運転（5 回）を追加。2026-12-08 に道具・装備品のドロップ、搬送先が満杯のとき、有限の電源での分け方を追加。同日、ボードがやることのないときの扱い（植える場所がふさがっている、水源がない、つるはしがない）を追加。同日、SOUTH 面のステーションと、液体の積み込みのフィルタを追加。同日、3 台で 2 つの要求を分ける場合を追加。同日、要求元が 2 つの Requester の場合を追加。テストが増えて配置がずれ、`lowRobotRechargesThenWorks` の耕地に洞窟の水が落ちてきたので、ほかの Planter のテストと同じく天井を付けた。乾いた耕地が無作為に土へ戻って `planterPlacesNothingThatIsNotASeed` がまれに失敗していたのを、横に水を置いて直した。残りは上の表の「確認していないこと」の各項目（数万 tick の運転、チャンクのアンロードをまたぐ運転など）。

テストの記録には対象のコミット、テスト名、成功 / 失敗、失敗した tick、期待値と実測値を残す。

---

## 8-3. 原作 7.1.x との網羅チェック (2026-11-27)
原作（BuildCraft 7.1.x ブランチ、本体 843 クラス + API 188 クラス）のソースを取得し、次の観点で突き合わせた。

| 観点 | 方法 | 結果 |
|---|---|---|
| クラス | 命名の対応（`TileX`→`XBlockEntity`、`BlockX`→`XBlock`、`GuiX`→`XScreen`、`ContainerX`→`XMenu`、`RenderX`→`XRenderer`）で照合 | 1031 クラス中 735 に同名・対応名あり。残り 296 の大半は 1.20 で不要か別の形（プロキシ、GUI ハンドラー、独自パケット、描画ライブラリ、設定マネージャー、CoFH API、Tablet、更新確認、IMC）、または名前を変えて実装済み（パイプ 34 種は種類×素材の振る舞いとしてすべて登録済み、エンジン、油田など） |
| 中身 | 対応するクラスの行数を比べ、原作の 45% 未満のものを確認、コード中の TODO・Placeholder・簡略化の印を確認 | 下の「実装の抜け」 |
| ブロック・アイテム | 原作の registerBlock / registerItem | すべてあり（`red_plasma` は原作でも開発者モード用） |
| レシピ | 原作の作業台・Assembly・Integration・Refinery・Programming のレシピ | 下の「実装の抜け」の 3。ゲートのエネルギー（10 万〜120 万 RF）は原作と一致 |
| ゲートの条件・動作 | 原作の Trigger / Action クラス | すべてあり。ただしエネルギー多い / 少ないは候補に出ない（下の 5） |
| 設定項目 | 原作の設定キー | すべて定義済み。ただし多くは読まれていない（下の 10） |
| 設計図のスキーマ | 原作の registerSchematicBlock / Entity | 一致（下の「実装の抜け」の 2 で追加） |
| 燃料・冷却液 | 原作の addFuel / addCoolant | 一致（燃料の設定値は読まれていない） |

### 実装の抜け（サーバー側、後半のクライアント作業の前に片付ける）
| # | 項目 | 内容 |
|---|---|---|
| 1 | ~~Flood Gate~~ | ✅ 2026-11-27 に原作 TileFloodGate どおり実装: 16 tick ごとに 1 バケツを、ゲートか置いた液体の隣で一番低い層へ置く（上方向と横 64 ブロック超は除く）、置き場がないと探し直しを 128〜16384 tick に延ばす、レッドストーンで停止し信号が消えると探し直す、レンチで面を塞ぐ / 開く（上面は探し直し）、ネザーの水は消える、液体の受け口（取り出しは不可）。あわせて Pump のレッドストーン停止も効いていなかった（ブロックから通知していなかった）ため修正。FloodGateGameTests・PumpRegressionGameTests で検証、弁のテクスチャは実機で確認済み |
| 2 | ~~設計図のスキーマ~~ | ✅ 2026-11-27 に原作の登録どおり `SchematicRegistry` に追加: 全パイプ（SchematicPipe）、Tank・Flood Gate（状態を無視）、精製機・Pump・自動作業台、Filtered Buffer・Requester・BC ホッパー（中身ごと）、Laser・Mining Well・Architect・Blueprint Library（向きと中身）、Plain Pipe（無料）、ランドマーク・経路マーカー（記録しない）。バニラは 1.20 で種類ごとに分かれたブロック群をクラスで登録: ベッド（足側だけ素材を要求し頭側も置く）、看板（その木の看板を要求）、頭（ブロックステートで回転）、シルバーフィッシュ入りの石、ジャック・オ・ランタン、木のドア、背の高い花（記録しない）、色付き板ガラス、葉・苗木、チェスト・かまど・ディスペンサー・ドロッパー・ホッパー、はしご。`SchematicBlockEntity` は原作 SchematicTile どおり中身も材料として要求する。SchematicRegistrationGameTests で検証
| 3 | ~~レシピ~~ | ✅ 2026-11-27: 鉄〜エメラルドのゲートに OR のレシピ（AND と同じ材料・エネルギー、赤石ゲートは原作どおり AND のみ）。プラグは作業台で構造パイプ → 4 個（Assembly Table のレシピは原作にないので削除）。ファサードは穴あき 6 個（8000 RF）と穴あき⇄穴なし（160 RF、`StrictNBTIngredient` で同じブロックのファサードだけ）を Assembly Table に、向きの切替を作業台の特殊レシピ `FacadeTurningRecipe`（軸を持つブロックを次の軸へ、原作は原木・クォーツの柱）に追加。BC ホッパーの「バニラのホッパー＋石の歯車」。粘着玉 → Pipe Sealant は `TransportConfigCondition`（`bcreborntransport:config`）で設定 `slimeballWaterproofRecipe` が有効なときだけ読み込む。RecipeGameTests で検証。`facadeNoLaserRecipe` の作業台版ファサードは下の 10 に残す
| 4 | ~~油・燃料の液体ブロック~~ | ✅ 2026-11-28 に原作 BlockBuildCraftFluid どおり `BuildCraftFluidBlock` を追加: 油は燃え（燃焼度 0 なので燃え尽きない火元、`oilCanBurn`）、中の生き物を押さえて沈める（`oilIsDense`）。燃料は燃える（燃焼度 5、火元ではない）、重くない。燃える液体はネザー（ultraWarm の次元）で置かれる / 隣が変わると威力 4 の燃える爆発を起こし、爆発で隣の液体も連鎖する。爆発で何も落とさない。あわせて水と同じく `replaceable` / `liquid` にした（油の中にブロックを置ける）。設定は毎回読むので再起動なしで効く。FluidBlockGameTests で検証。滴るパーティクル（randomDisplayTick）はクライアント側の項目
| 5 | ~~エネルギーのトリガー~~ | ✅ 2026-12-04 に原作 TriggerEnergy どおり: ゲートがパワーパイプ上にあるか、隣（どの面でも）にエネルギーを蓄えるブロックがあると「エネルギー多い（95% 超）/ 少ない（5% 未満）」が候補に出る。木のパイプの抽出用バッテリーは自身としては数えない。GateGameTests で検証 |
| 6 | ~~自動作業台~~ | ✅ 2026-12-04: 原作どおり、容器が残る材料（牛乳バケツなど）を含むレシピは扱わず、その材料は入れられない（失われない）。あわせて、自動作業台のブロックに ticker がなく一度も動いていなかったことと、レシピ欄が置いた物を保持していなかったことを修正（以前は何も作れなかった）。FactoryCraftingGameTests で検証 |
| 7 | ~~Packager~~ | ✅ 2026-12-04 に原作 TilePackager どおり: パターン枠ごとの「使う」印（`patternSet`、空の手でクリックで切替、物を置くと使う）、空の使う枠はほかの枠が求めない 1 種類の物を、全枠ぶん足りる 1 スタックから取る。材料は自分の欄と東西南北の隣のインベントリから集める。上下の面からは紙 / パッケージ欄だけに入る。使う枠は画面で強調表示（実機で確認済み）。以前のセーブは物のある枠を使う枠として読む |
| 8 | ~~Advanced Crafting Table~~ | ✅ 2026-12-04 に原作 searchNeighborsForIngredients どおり: パターンの材料が入力欄に足りないと、下と東西南北の隣のインベントリから 1 tick に 1 個引き込む（同じ物か、レシピの同じ材料として通る物）。FactoryCraftingGameTests で検証 |
| 9 | ~~設計図の液体~~ | ✅ 2026-12-04 に原作どおり: Builder に 8 バケツのタンク 4 つ（パイプから入れる、取り出せない。同じ液体のタンクか空のタンクへ）を追加し、液体の源ブロックはタンクから 1 バケツ分か、その液体が 1 バケツ以上入った容器で払う。1.20 の液体ブロックにはアイテムがないので、材料は「その液体のバケツ」で表す（以前は材料が空になり無料で建っていた）。タンクは保存とクライアント同期あり（Builder 画面のタンク表示は実機で確認済み）。BuilderGameTests で検証 |
| 10 | ~~設定項目~~ | ✅ 2026-12-04 に読むようにした: 燃料の燃焼量・時間（`fuel.*.combustion*`）、`baseFluidRate`（各パイプの流量は 10 の倍数として比例）、`pipes.hardness`（以前はパイプが一瞬で壊れた）、ファサードのブラックリスト / ホワイトリスト扱い、`facadeNoLaserRecipe`（作業台レシピ `FacadeCraftingRecipe` に切替）、`gateCostMultiplier` / `chipsetCostMultiplier`（読み込み時にレシピのエネルギーへ）、`pumpsNeedRealPower`、`markerRange`、`builderMaxIterationsPerItemFactor`、`miningBreaksPlayerProtectedBlocks`、`dropBrokenBlocks`、設計図の `excludedBlocks` / `excludedMods`、ロボットの `boards.blacklist`（プログラム台の候補から外す）、`clientDatabaseDirectory`、デバッグ出力 2 つ。読まないまま残すもの: `longUpdateFactor`（液体パイプは変化のたびに同期するので定期同期がない）、`useServerDataOnClient`（シングルプレイの描画用の近道でクライアント側）、`kinesisPowerLossOnTravel`（原作でも実験的）、`updateCheck`（更新確認は対象外）、ブロック・アイテムごとの有効 / 無効（1.20 では登録が設定より先）。ConfigGameTests で既定値を検証 |
| 11 | ~~小さな違い~~ | ✅ 2026-12-04: 精製機は、レシピの 1 番目の材料の液体だけを 1 番目のタンクに、2 番目の材料の液体だけを 2 番目のタンクに受け入れる。Pump は汲める液体が予定にあるときだけゲートへ稼働中と伝える。`ActionPipeDirection` は設計図の回転で向きが回る（上下はそのまま）。FactoryCraftingGameTests で検証 |
| 12 | ~~要再確認（行数が原作の半分以下）~~ | ✅ 2026-12-04 に照合して補った: TankBlock は液体の明るさで光る（ブロックステート `light`、溶岩で 15。バケツ操作・コンパレーターは揃っていた）。ListMatchHandlerOreDictionary はタグ `種類/素材`（`forge:ingots/iron`）で原作の TYPE / MATERIAL / CLASS を区別（以前は全部「同じタグ」）。BuildingSlotBlock は原作どおり、置いたブロックが違えば取り除く・保存された材料と合わなければ取り除く（改ざん対策）・飛行中の建材が保存を挟んでもスキーマと消費アイテムを保つ（SchematicFactory が 1 つも登録されていなかったので Block / Mask / Entity を登録）。BuildingSlotEntity は何も建てない空実装だったので原作どおり実装（設計図の額縁・絵画・トロッコなど）。FacadeItem はクリエイティブタブを原作どおり（既定で板材・石レンガ・ガラス・ランダム 1 種とその穴あき版）。RecheckGameTests で検証 |

### 後半（クライアント側）に回すもの
2026-12-04 の時点で上の「実装の抜け」1〜12 はすべて片付き、ここに挙げていたクライアント側の項目も実装した（実機で確認済み）: Quarry のアームとドリル（原作 EntityMechanicalArm の梁 2 本・柱・ヘッド、テクスチャはブロックごとに繰り返す）、機械の LED（RenderLEDTile、Filler / Quarry / Architect / Mining Well / Pump）、油・燃料のしずく、ロボットの電力パーティクル（スプライトが無く見えなかった）、Obsidian パイプの吸い込み（パケットで近くのクライアントへ）、Builder の必要数のツールチップ、エンジンの選択枠（原作の箱、当たり判定は 1 ブロック）、液体ゲージ（16 ピクセルずつ並べて上端を切る）、Stamping Table の点滅、ゲートのパラメータのアイコン（ファクトリ登録のパラメータは一度も読み込まれていなかった、ワイヤー信号の動作は未登録だった）とフィラーのパラメータのアイコン、ロボットのツールチップ（ボードと充電量）、List の液体の例示。あわせて経路マーカーは右クリックで接続を試みる処理と ticker が無く、つながらなかったので修正。ほかに Packager の使う枠の強調表示、Builder の画面のタンク、光るタンク、ファサードのクリエイティブタブ。

実機での確認手順は `docs/client-verification.md`（8 章のチェックリストとここに挙げた項目を、手順と合格の基準にしたもの）。

### 対象外（原作にあるが移植しない）
Tablet と red plasma（原作でも開発者モード用）、更新確認と `/buildcraft changelog`、他 MOD 連携の IMC、1.7.10 の仕組み（プロキシ、独自パケット・描画ライブラリ、CoFH の RF API）。

---

## 9. 既知の制限事項 (設計上の合意・変更不要)

- **同一 tick 多段ホップ**: PipeA→PipeB が同tick で処理される。BuildCraft 互換として許容。
- **バウンスループ (A↔B)**: 原作に詰まり検出（bounceCount）はなく、折り返すのは Iron・Daizuli・Clay だけ。2 本の折り返すパイプの間を往復し続けるのは原作通り。`bounceCount` は保存されるが使っていない。
- **Capability キャッシュなし**: tick毎ルックアップは意図的。
- **PipeNetwork グラフなし**: 現スケールでは不要。
- **ワイヤー信号の計算方法**: 原作は隣接パイプを再帰的に更新していたが、本実装はつながったパイプを `visited` 付きで探索し、信号源からの距離で強度を決める。結果は同じ（強度 255 から 1 本ごとに -1）。

## 10. 原作との意図的な差異
- **Zone Planner の地図データ**: 原作は専用スレッドから定期保存していた。地図データはサーバースレッドでも書き換わるため、サーバースレッドで 2 分ごと・ワールドのアンロード時・サーバー停止時に保存する。サーバー起動前から読み込まれていたチャンクは、地図を計算するときにまだ記録がなければその場で記録する。
- **Electronic Library の削除**: 原作どおりクライアントのライブラリから消す。サーバーへ削除を送るパケットは撤去した（統合サーバーでは、他のプレイヤーが送るとホストのファイルを消せた）。
- **パイプワイヤー**: 原作は 1 アイテムをダメージ値で 4 色に分けていた。1.20 では色ごとに別アイテム。
- **Quarry のフレーム建設**: 置き換え可能なブロックは上書き、壊せるブロックは採掘して置く。岩盤・BlockEntity を持つブロック（チェストや機械）・Quarry 自身の位置は壊さず待つ。フレーム 1 個のエネルギーは 25 RF（原作の設計図ビルダーの消費量は再現していない）。
- **Assembly Table**: レシピはサーバーにしかないため、GUI のレシピ一覧はサーバーで作って同期する。製造は原作通りエネルギーが溜まった時点で行い、レシピの `crafting_time` は使わない。
- **アイテムの色**: 原作と同じく移動中のアイテム（TravelingItem）に持たせる。以前の実装はスタックの NBT（`BCPipeColor`）に書いていたため、パイプから出たアイテムが元のアイテムとスタックしなかった。
- **Emzuli のスロット色の保存形式**: 原作は `EnumColor` の番号＋1、本実装は `DyeColor` の番号＋1（0 = 塗らない）。
- **Quarry のチャンクローディング**: 原作は Quarry ごとに Forge のチケットを取っていた。1.20 の Forge は所有ブロック位置ごとに強制チャンクを保存・復元するため、チケットは使わず追加・解除だけを行う。範囲の上限は 1.7.10 の Forge の既定値（1 チケット 25 チャンク）で固定。
- **ブロックの設計図対応（スキーマ）**: 原作はブロック＋メタデータごとに登録していた。1.20 ではブロックの既定の状態で登録し、他の状態はそこへフォールバックする。専用のスキーマがないブロックは起動時にまとめて登録する（HeuristicBlockDetection 準拠。BlockEntity を持つブロックはクリエイティブ専用）。
- **Filler GUI の操作**: 原作はクライアントでパラメータを変えてからサーバーへ送っていた。本実装はクリックをバニラのメニューボタンパケットで送り、サーバーでパラメータの `onClick` を呼ぶ。パラメータのアイコンは説明キーから `filler_parameter` の画像を選んで直接描画する。
- **Wood 系パイプのバッテリー**: Emerald / Emzuli にもエンジンの電力を受けるバッテリーを持たせた（以前は Wood だけで、Emerald は抽出できなかった）。
- **ブロッキングするプラガブルと接続**: 原作通り、プラグ・ゲート・穴なしファサード・ロボットステーションを付けた面は接続を閉じる（以前はエネルギーパイプだけが閉じていた）。プラガブルの設置はクリックした面ではなく狙ったアームに対して行う（原作 addOrStripPipePluggable）。
- **レンズ / フィルターのアイテム**: 原作は 1 アイテムをダメージ値で分けていた（0〜15 レンズ、16〜31 フィルター、32 / 33 透明）。1.20 では色と種類ごとに別アイテム。
- **色付きパイプのテクスチャ**: 原作はパイプの色からアイコンを選んでいた。色は BlockEntity の状態なので BlockState には入れず、モデルデータ（`PipeBlockEntity.PIPE_COLOR`）で渡し、`ColoredPipeModel` が既定色テクスチャの面をその色のテクスチャに貼り替える。
- **Integration Table のプレビュー**: 原作はインベントリのスロット 10 に入れていた。本実装はインベントリ外の 1 スロットに持ち、取り出しもドロップもされない。
- **経路マーカー建築の表示**: 原作は回収した経路をレーザーで描いていた。本実装は経路を保存して建築するが、レーザーは描かない。
- **自分で出力先を決めるパイプとフィルター**: Iron / Diamond が選んだ出力先をフィルターが通さない場合、折り返すパイプ（Iron）は来た方向へ戻し、それ以外は通常のルーティングで選び直す。
- **液体パイプの表示量**: 原作はパイプ内 7 区画の量をそのまま描いた。本実装はタンク 1 つなので、「タンクの量」と「その tick に通過した量」の多い方を、材質の転送量で割って水位にする（転送量いっぱいに流れていれば満杯に見える）。
- **ロボットの探索と経路探索**: 原作は専用スレッド（IterableAlgorithmRunner）で実行していた。別スレッドからのワールド読み取りは安全でないため、サーバースレッド上で 1 tick あたりの回数を区切って進める（探索 2000 ブロック、経路 400 ステップ。作業範囲の外のブロックはワールドを見ずに飛ばすので 5 個で 1 個と数える）。1 回の量が原作（10000 / 1000）より少ないぶん tick 数を増やし、打ち切りまでに調べる量を原作に合わせた（経路 50000 ノード、候補 1000 万ブロック）。Planter と Stripes の無作為な探索は候補が尽きないので、1000 tick（200 万ブロック）で打ち切る。
- **PowerMode**: 原作の M2〜M128（20〜1280 RF/t）に戻した。以前の独自値（OFF〜MAX）で保存したゲートの電力制限アクションは読み込まれない。
- **ロボットとリード**: 原作ではリードを付けてもロボットは動かなかった。1.20 のリードは引きずるため、付けられないようにした。
- **設計図のはしご**: 原作は手前のブロックを待つ（手前が空気だと Builder が終わらない）。本実装は掛かっている壁のブロックを待つ。
- **設計図の鉱石**: 原作のとおり、宝石などの鉱石は石（深層岩の鉱石は深層岩）で建てる。鉄・金・銅の鉱石は 1.20 では原石を落とすので、材料は鉱石そのものにした。
- **ロボットの移動**: 行き先のブロックが途中でふさがったら、移動を失敗として終える（`AIRobotGotoBlock.isDestinationBlocked`）。移植したままの処理では手前で止まり、電池が切れるまで同じ経路を探し直していた。
- **地図に書いたゾーン**: 原作はアイテムの NBT に全部を書いていた。本実装はゾーンの中身をワールドの保存データに置き、アイテムには番号だけを書く（広いゾーンがパケットの上限を超えるため）。使われなくなったゾーンは消さないので、保存データは増え続ける。別のワールドへ持っていった地図は空のゾーンになる。古い形式の地図も読める。
- **作業中の機械の明るさ**: 原作の `BlockBuildCraft.getLightValue` は作業中の機械（Auto Workbench、Refinery、Laser、レーザーテーブル）に +8 するが、光の再計算を呼ばないので効いたり効かなかったりする。移植していない。
- **ブロックの音**: 原作は Quarry（金床）を除いて石の音。本実装は素材に合わせる（2026-12-31 にユーザーが決定）。機械は金属、エンジンは木・石・金属、パイプは素材ごと（`PipeMaterial.getSound`。粘土は砂利の音）、タンクと枠はガラス、マーカーは木。レーザーテーブルは黒曜石なので石、Quarry は金床のまま。
- **そのままにした小さな差 (2026-12-31)**: Programming Table は材料が切れても選択を保つ（原作は忘れる）。Void 液体パイプが 1 tick に消す量はタンクの容量まで（原作は全部）。Advanced Crafting Table の「作業中」は、作れるかどうかで判定する。Lapis パイプを染料でクリックすると腕を振る。

## 11. 開発メモ
- **GameTest ワールドは毎回新しい**: `runGameTestServer` は `run/gametest` に平坦なワールドを作り直す（2026-12-30 から）。ただし全テストが 1 つのワールドを共有し、`/test` は開いているワールドで動くので、範囲探索を伴うテスト（ランドマークなど）は周囲のブロックに影響されない書き方にする。
- **GameTest の名前空間**: 有効なのは `bcreborntransport` のみ。他モジュールのテストも `@GameTestHolder(BCRebornTransport.MODID)` で transport 配下に置く。
- **テンプレート**: `empty_3x3` と、11×11 のフレームが収まる `quarry_13x8x13`（y=0..1 が石）。

## 12. 残りのタスク (2026-12-09 時点)
実機確認の結果は `docs/client-verification-results.md`。ここは、そこから残ったものと次にやることだけをまとめる。

### 12-1. Obsidian パイプがアイテムを吸わない（2026-12-14 修正）
原作 `PipeItemsObsidian` に合わせて書き直した（13 章）。電池 `RFBattery(2560, 640, 0)`、接続がちょうど 1 つのときだけその反対側から毎 tick 吸う、何も吸わなかった tick は 5 RF、触れたアイテムは無料、矢とトロッコの中身、自分で落としたアイテムは 200 tick 吸わない。GameTest `obsidianPipeSucksItemsIntoAChest` / `obsidianPipeTakesItemsTouchingItForFree` で検証。実機でも、創造エンジンで 2 ブロック先のアイテムを吸ってチェストに入れることを確認した。

### 12-2. 実機確認が済んでいない項目
2026-12-31 時点。ほかは確認済み（`docs/client-verification-results.md`）。
- **人が聞いて確かめるもの**: 素材ごとに変えたブロックの音。
- **2 人必要なもの**: 途中参加のプレイヤーにも、ランドマークの枠と飛行中の建材が見えること。
- 見た記録がなかった 5 項目（Stamping Table の点滅、Obsidian パイプの吸い込み、置いた Sandstone / Emerald 動力パイプ、オーバーヒートしたエンジンの復帰、Creative Engine のピストンの速さ）は 2026-12-31 に実機で確認し、すべて合格した。オーバーヒートした tick にもエンジンが送電していた不具合を 1 件直した（`c121040d`）。

### 12-3. メモ
- GameTest は 2026-12-30 から `run/gametest` の平坦なワールドを毎回新しく作って動かす（`build.gradle` の `prepareGameTestWorld`）。以前の `run/world` では、自然の地形から落ちる砂利や水と前回の残りで、毎回違うテストが失敗していた。テストを足すと、他のテストが拾う落下物（鉄インゴットなど）の位置が変わる。足したテストは最後に `helper.killAllEntities()` で片付ける。
- 原作との接続禁止は `PipeConnectionBans` に一本化済み（`PipeBlock.canConnectTo` と `PipeBlockEntity.canTransferEnergy` から使う）。ここと原作の `PipeConnectionBans` は一致。
- Quarry・Architect・Filler の LED は待機中は点かないのが仕様（`getLEDLevel`）。作業中に点くことは実機で確認した。

## 13. 原作との比較レポートの対応 (2026-12-14)
`docs/original-comparison.md`（2026-12-13、193 件）の 9 章の優先順位に沿って修正した。各修正は GameTest で検証している（`OriginalParityGameTests`、`RecipeParityGameTests`、`OriginalBehaviourGameTests`、既存テストの更新）。原作と違う前提で書かれていた既存テストは、原作の挙動に合わせて書き換えた（各コミットに記載）。

### 13-1. 対応済み
- **P0（全 14 件）**: 機械を壊したときの中身のドロップと硬さ、ロボットの被ダメージ、燃料切れのエンジンの送電、Obsidian パイプ、パイプと Builder / Filler の接続と `IPipeConnection`、電力パイプ（余剰の持ち越し、損失は設定時のみ、Wood / Emerald だけが外部から受電）、液体パイプ（Diamond / Clay の行き先、Sandstone、抜き取り禁止と流量制限）、ゲートのトリガー（隣のパイプ、液体・電力の中身、Valve の解除）、Iron エンジンのスロットとバケツ、タンクの液体混在、パイプのスキーマティック・1.20 のブロック対応・flags、`/robot` の権限、Construction Marker、Requester と予約の保存。
- **P1（全 6 件）**: アイテムパイプ・silicon・robotics・Quarry ほかのレシピを原作どおりに。色付きガラスのパイプと、変換で色を保つレシピ。`forge:gears/*` タグとタグを使うレシピ。
- **P2（全 16 件）**: ブロック破壊のエネルギー式、Builder / Filler の電池、Pump の速度、アイテムパイプの減速、Iron / Diamond の経路と List 対応のフィルター、`itemLifespan`、Hopper の電力、Laser の探索と向き、Packager の面、テーブルの余剰エネルギーと周期、Light Sensor、Filler のパターンアクション、Quarry の `IHasWork` と溶岩、ゲートのレッドストーン、ロボットの消費電力・攻撃者・保護ブロック、エンジンの出力面・連結・向き・爆発、ファサードのブラックリスト、油田の湖、レンチ・マーカー・ペイントブラシ・List のツールチップ。
- **P3（一部）**: パイプの当たり判定にプラガブルを含める（ファサードの面で松明が付く）、ファサードの厚さ 2/16 と穴あきの描画、Quarry の枠のレーザー、Wood / Iron エンジンのピストン速度、ロボットのライト、ボードの色と名前、Laser の色と先端の揺れ、Package のツールチップ、ゲートの方向・色アクションのアイコン。
- **P4（一部）**: 読まれない設定項目を設定画面から外した（ファイルのコメントに「未使用」と記載）、レンチの `forge:tools/wrench` タグ、`BlockInteractionEvent` / `RobotEvent.Place`、List の種類（食べ物・ロボット）、エンジンの不要な同期、テンプレートのログ。
- **P4-2（表示名）**: 英語の表示名を原作 `en_US.lang` に戻した（Redstone / Stirling / Combustion Engine、Land Mark、Path Mark、Construction Mark、Chute、Mining Pipe、Recipe Packager、Zone Planner、Architect Table、Electronic Library、Blueprint / Template、Docking Station、Redstone Board、"Wooden Transport Pipe" などのパイプ名、Wood Gear など）。日本語も原作の名前に合わせ（レッドストーン / スターリング / 燃焼エンジン、シュートなど）、実績の文と一致させた。クリエイティブタブの題名を翻訳キーにした。

### 13-2. 残り
- **P3-6** 未実装の描画: すべて実装し、実機でも確認した（2026-12-31、13-5）。
- **P4-2 の残り**: 更新確認（`bc_update.*`、対象外）。
- 13-1 の描画・画面の変更は実機で確認済み（手順は `docs/client-verification.md` の 5 章）。

### 13-3. 追加の対応 (2026-12-22)
- **P4-5 パイプの同期**: 中身の動きだけを小さなパケットで送る（`PipeBlockEntity.syncTransport`）。アイテムは入る・出る・折り返す・行き先や速度や色が変わるときだけ、液体は `updateFactor / 2` tick ごと、電力は `updateFactor * 2` tick ごとで、変化がなければ送らない（原作の 3 種のパケットと同じ間隔）。それまでは動いているパイプと、すべての電力パイプが毎 tick ブロックエンティティの NBT 全体を送っていた。`setChanged()` は NBT 全体を送るので、毎 tick 変わる状態には `setChangedWithoutSync()` を使う。
- **Stripes パイプ**: トロッコ・Package（ディスペンサーの動作）、卵・雪玉・経験値の瓶・花火を扱い、ハンドラの順番を原作に合わせた。ディスペンサーも Package を投げる。
- **ロボットの探索**: 打ち切りまでに調べる量を原作に合わせた（10 章）。
- **P3-1 ゲートの見た目**: アイテムは論理・素材・拡張のモデルを重ね（`GateItemModel`）、設置したゲートは点灯 / 消灯の面と素材・拡張の面を描く（`GateRenderer`）。
- **P3-7 の一部**: 6 種のレーザーテーブルのエネルギー表示、Refinery のフィルター枠（タンクは最初に入った液体に固定され、スニーク + レンチで解除）。
- **画面の共通の不具合**: Refinery、Chute、Auto Workbench、Packager、Assembly 以外のレーザーテーブル、Architect などで、背景の暗転とアイテムのツールチップが出ていなかった。`BuildCraftScreen.render` にまとめた。
- **Iron 動力パイプ**: レンチでだけ段階が変わり、スニーク + レンチで戻る。テクスチャが段階に従う。電力の数値を隠す設定では段階名を表示する。
- **P4-2 の一部**: Architect のモードのツールチップ、`/buildcraft` のヘルプ。
- 描画と画面は実機で確認済み（手順は `docs/client-verification.md` の 5-4）。

### 13-4. 追加の対応 (2026-12-30)
- **P3-7 の一部**: Programming Table の選択肢を原作の 6 × 4 のグリッドで選ぶ。クリックで選択、選択中のものをもう一度クリックで解除。原作の候補にない空のボードは外した。原作と違い、入力が空になっても選択は残る（続けて入れたボードも同じ内容になる）。画面は実機で確認済み（`docs/client-verification.md` の 5-5）。
- **P3-7 の残り**: Zone Planner に全画面表示（FS ボタン・M、Esc で戻る）、追加 / 削除の道具（`tip.tool.*`）、右クリックで中心を移す操作、`+` `-` F5 のキー、原作の拡大率（1 ドットあたり 0.125〜8 ブロック、全画面は 4 まで）を入れた。Shift + ドラッグの削除と右ドラッグの移動は残した。原作と違い、全画面でも道具と FS のボタンを出す。画面は実機で確認済み（`docs/client-verification.md` の 5-6）。
- **Zone Planner の広いゾーン**: 塗るたびにゾーン全体を送っていたので、約 900 ブロック四方を超えると 1 パケットの上限（32767 バイト）に入らなかった。塗った長方形だけを送る。保存形式も 1 つのバイト列にした（古い形式も読める）。塗れるのは地図の範囲（2048 ブロック四方）の中だけ。

### 13-5. 自走で直したもの (2026-12-31)
作業の一覧は `docs/unattended-work-plan.md`、実機の結果は `docs/client-verification-results.md` の Fifth pass。
- **P3-6 の描画**: タンクの重ね表示、Filler の正面の模様、Builder の上面の点灯、Architect の波打つレーザー、Construction Marker のレーザーと浮かぶ設計図、エンジンの煙と赤い粉。
- **クラッシュと保存**: 働くロボットの電力パーティクルでのクラッシュ、予約したブロックがあるワールドのロボット登録の読み込み失敗、チャンクのアンロード後も登録に残るロボット、読み直すと消えるランドマークの範囲、閉じたワールドの一覧の残り。
- **動作**: 一部だけ受け取られた配達、ブロックの硬さ・爆発耐性・道具、エンジンの当たり判定、機械の側面、原油と燃料の流れ方・光・爆発の連鎖、ワイヤーやプラグをスニークで外す操作、Diamond / Emerald パイプへのファサードと地図とコピー機、物を持ったままのゲート画面、水バケツでの色落とし。
- **描画**: ロボット、ゲートの前面、LED、画面のラベル、搬出口、レーザーの色と太さ、液体の色、エンジンと Chute の明るさ。
- **原作との比較の続き（コードを照合し、GameTest で確認）**: タンクの列を 1 つのタンクとして扱う、動力のある Pump からも液体が出る、エンジンのピストン・放熱・紙の燃料・出力の上限、Auto Workbench はレッドストーンエンジンだけで動く、配達ロボットが Builder に材料を届ける、Filler の隠れた 28 番目のスロット、在庫と液体のトリガーの「空き」の判定、ゲートの信号がブロック越しに届く、閉じたバルブの先へ電力を求めない、作業台の余り物、ロボットの拾い方と壊す速さ。コミットの一覧は `docs/unattended-work-plan.md` の 9 章。
- **原作との比較の続き 2**: アイテムが断られた面を覚え、落ちるときは進む向きに飛ぶ。Stripes パイプのバケツと 2 本目のパイプ。設計図の扉・レール・作物・ジュークボックス・額縁など。ない MOD のブロックを空気にしない。空にした条件欄、バルブの方向、リストの種類と素材の一致。油の湖は砂地だけ。Y=0 より下のサトウキビ。チップセットのレシピはタグで受け取る。
- **原作との比較の続き 3**: 画面の細部（見本スロットの Shift + クリックとドラッグ、名前を入力中に E で閉じる不具合、Builder と Electronic Library のスクロールバー、Filtered Buffer の閉じたスロット、エンジンの熱の小数）、ピストンが上がったときのエンジンの蛇腹、ステーションのどの面からでも置けるロボット、採掘パイプの当たり判定、経路マーカーのドロップ、機械が地図に出る色。
- **原作との比較の続き 4（GameTest と実機で確認）**: Auto Workbench・Requester・Zone Planner・Architect・Electronic Library にアイテムパイプがつながらなかった不具合。パイプは狙った部分ごとに中クリックと枠が働き、プラグやゲートは通行をふさがない。クリエイティブで壊すと何も落ちず、爆発では必ず落ちる。電力パイプの中身（通常はシアン、過負荷は赤）、ファサードの模様の切り抜き、ファサード・パイプ・プラグのアイテムの形、ファサードの名前。
- **実機確認と原作との比較の続き 5（実機で確認）**: パイプと Quarry の枠の内側を描き、腕をチェストやタンクまで伸ばす。染めたガラス・レンズ・アイテムの箱の色を原作の色にし、ガラスをパイプの骨組みの後ろに置く。ロボットステーションの模様の縮み、積んだタンクの継ぎ目のすき間、暗い所で見えない Zone Planner の地図。ロボットが遠回りに向きを変える不具合も実機で確認した。
- **実機確認の続き 6（実機で確認）**: Stone・Iron・Creative エンジンが、木・Emerald・黒曜石・Stripes パイプ、Power Adapter、ロボットステーションに電力を送れなかった不具合。機械を壊すと紫と黒の粒が出る不具合。落ちた機械と手に持った機械が、置いたブロックと同じ大きさで描かれる不具合。過負荷の赤い棒と液体の流れの向きも確認した。
- **原作との比較の続き 7（GameTest で確認、見えるものは実機でも確認）**: Package を投げるとクライアントが落ちる不具合。機械の搬出品がアイテムパイプの隠れたフィルターに入って消える不具合。ワールドを開き直すとロボットステーションが使えなくなる不具合。床の松明・レバー・はしごで Builder が止まる不具合。エンジンの燃料が保存されず、壊しても落ちない不具合。ほかの差は `docs/unattended-work-plan.md` の 9 章。設計図で、状態に入った中身が無料になる点は案だけ残した。
- **原作との比較の続き 8（一部は実機でも確認）**: 止まっているロボットを保存するとプログラムが消える不具合。Builder と Filler が使った材料が、開き直すと戻ることがある不具合。レーザーが壁や天井でも上を向く不具合。Flood Gate、Refinery、テーブルの見た目。エンジンに向いた動力パイプの腕を塗りつぶす。Iron 動力パイプの初期の上限は 20 RF/t（以前は 1280）。液体は出口ごとに流量の上限まで流れる。ほかは `docs/unattended-work-plan.md` 9 章、実機の結果と見ていないものは `docs/client-verification-results.md` の「Comparison of the remaining classes」。
- **原作との比較の続き 9**: Pump が出口の数だけ多く液体を出す不具合。半分入った容器で Builder や Refinery を右クリックするとタンクから吸い出す不具合。設計図を置く API が使えない不具合。パイプの中で他 MOD のアイテムのデータが消える不具合。前回の未確認分は実機で確認済み（`docs/client-verification-results.md` の "The changes nobody had looked at"）。
- **原作から変えたもの（2027-01-01）**: 壊せないブロックをしばらく避ける（5-2）、届かない建築先を後回しにする（5-3）、ブロックの状態に入った中身を設計図の材料に数える、能力（Capability）だけの倉庫にも搬出する、整地しただけの場所を建築済みにしない。GameTest だけで確かめた。
