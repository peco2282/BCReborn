# Client verification results

Log of the checks in a real client, oldest first. A later section replaces what an earlier one says about the same item, so PARTIAL and FAIL entries of the first passes are mostly settled further down. Open as of 2027-01-01:

- the block sounds by material (to be heard by a person)
- the landmark frame and flying building items for a player who joins late (needs two players)
- the changes of 878cd9fd, 8a7f26b0, 8c6ef5da, 580ceb21 and 269cf0ea (GameTest only)

## First pass (2026-12-08)

- Date: 2026-12-08, computer-use run on Windows 11, `gradlew.bat runClient` (Forge 47.4.8, JEI present)
- World: `BCR verification` (Creative, cheats, Superflat), language ja_jp unless noted
- `F3`+`P` (pause on lost focus) could not be sent by computer use; the game window was kept in front instead.
- Items 2-6, 2-10 and 3-2 were fixed and re-checked in the client on the same day (screenshots 2026-12-08 ~20:19-20:21).
- The three FAIL items (3-3, 3-13, 4-7) were fixed on 2026-12-09 (see "Fixes after the run"); they were re-checked in the client the same day, and 4-4 was run afterwards and passed.
- "Use Item" was rebound to `G` during the run (a synthetic right-click turns the camera); restored to the right mouse button at the end. Many setups used `/setblock`, `/data merge` and `/advancement grant`.

| Item | Result | What was seen | Evidence |
|---|---|---|---|
| 1-1 | PASS | The lower tank filled. The wooden pipe first picked the (empty) tank below as its extraction face; one wrench click moved it to the water tank on the side. | |
| 1-2 | PASS | Normal wooden texture. | run\screenshots\2026-12-08_19.28.29.png |
| 1-3 | PARTIAL | Filler: "インベントリ" shown. Builder: the player inventory has no heading at all (no raw key either). Architect: the heading is drawn directly under the name text field and its top is hidden by it. Also on the Architect screen the three option buttons show raw keys (see Other findings). English not checked yet. | run\screenshots (Architect, 2026-12-08 ~19:29) |
| 1-4 | PASS | No title is drawn over the request slots. | |
| 1-5 | PASS | Red and blue preset filters and the red paint colour were still there after Save and Quit and rejoin. | |
| 1-6 | PASS | Not reproduced. Wood -> stone fluid pipes (5 straight, 3 after a horizontal corner, 3 vertical), water and lava, each checked pipe holding 1000 mB. No white blobs or gaps from the side, from above or at the corners (one distance, about 3-8 blocks). | run\screenshots (2026-12-08 19:20-19:23) |
| 2-1 | PARTIAL | Iron AND gate on an iron pipe: left click = next, right click / wheel down = previous, shift click clears, icons and slot layout look right (checked Iron, Diamond, Emerald), the row lamp lights. Trigger / action names are English with the Japanese language (`Items in Inventory`, `Redstone Signal`, `赤色 Pipe Signal On`). The half-lit lamp was not checked. | run\screenshots (2026-12-08 ~19:40) |
| 2-2 | PARTIAL | Wire signal parameter (red) and the redstone "Gate Side Only" parameter show icons and cycle. The pipe direction arrow and the other wire colours were not checked. | |
| 2-3 | PARTIAL | Emerald item pipe: opens with an empty hand; holding a pipe places the pipe instead; 9 filter slots; whitelist / blacklist / round-robin buttons look pressed when selected, tooltips in Japanese; the filter survived wrench use. Emerald fluid pipe: the screen has only 1 filter slot and no mode buttons (confirm that this is intended). | run\screenshots\2026-12-08_19.31.36.png |
| 2-4 | PASS | 9 filter and 9 storage slots; the filter of an occupied slot did not change. The "インベントリ" heading is drawn over the storage row (see Other findings). | |
| 2-5 | PASS | Gate + pulsating chipset: the preview slot shows the result. With a robot as input, the 7 expansion slots beyond the recipe limit are crossed out (none for the gate recipe, which has no limit). | |
| 2-6 | PARTIAL | First run: clicking a recipe did nothing (`ServerPacketAccess.menuTarget()` had no `AssemblyTableMenu` case). **Fixed and re-checked**: a click plans the recipe (red frame) and the energy bar fills, a second click cancels it. The frame for missing materials was not checked. |  |
| 2-7 | PARTIAL | Powered Filler on a 5x5 landmark area: Fill, Clear and the hollow Cylinder worked; pattern names shown; parameter icons appear (Pyramid, Stairs, Cylinder) and cycle (filled / hollow). Flatten, Frame, Horizon, Pyramid, Stairs and Box were selected but not run. Clearing left Build Tool Box items on the ground (see Other findings). |  |
| 2-8 | PARTIAL | A blueprint recorded by the Architect was built (2x2 stone bricks); the required-materials list shows the item with 必要数: 4; the fluid tank area is drawn; the blueprint stays in the Builder when done. Not checked: the area frame, a blueprint with water, the tank clear button. The powered Builder's front turns into the missing texture (see Other findings). |  |
| 2-9 | PARTIAL | Map shown, colour picked, left drag paints, wheel zooms, name field present. Not checked: Shift+drag erase, right-drag pan (computer use cannot send them), writing a map item and the progress bar, preview on the block front. | run\screenshots (2026-12-08 ~19:44) |
| 2-10 | PASS | First run: the server crashed with `NullPointerException` in `LibraryId.writeData` when a blueprint was added (crash report below). **Fixed and re-checked**: the blueprint is added to the list, the selected entry is written onto a blank blueprint, delete removes it; no crash. The delete button still shows a raw key. | run\crash-reports\crash-2026-12-08_19.49.11-server.txt |
| 2-11 | PASS | The request slot shows the held item with its count and a tooltip. | |
| 2-12 | PASS | Stone Engine flame gauge, Iron Engine fuel and coolant tanks drawn with the fluid textures, energy tab on the right. | run\screenshots (2026-12-08 ~19:35) |
| 2-13 | PASS | First empty-hand click highlights the slot (faintly), the second clears it; clicking with pipes held shows the pipe in the slot. | |
| 2-14 | PARTIAL | With a powered Laser the table works and the blue progress bar grows. The alternation between two patterns could not be judged from still images. | |
| 3-1 | PARTIAL | Straight, vertical and corner connections look right. Moving items and the painted-item box were not checked. |  |
| 3-2 | PARTIAL | First run: painted pipes were opaque boxes. **Fixed and re-checked**: a painted Stone Item Pipe and Lapis Item Pipe show see-through tinted glass. Redraw on wrench / dye change and the tooltip colour were not checked. | run\screenshots\2026-12-08_20.00.23.png |
| 3-3 | PASS | After the 2026-12-09 fix: the extraction arm of a wooden item pipe toward the chest is drawn as a solid brown arm, the other arms stay standard. |  |
| 3-4 | PARTIAL | Vertical pipes form a column, full pipes have no gaps (1-6). Level animation, flow direction and lava glow in the dark were not checked. |  |
| 3-5 | PARTIAL | Plug shows a plate; the blue lens shows a frame with tinted translucent glass. Removed arm, item icon tint (the red lens icon is tinted) and the Power Adapter were not fully checked. |  |
| 3-6 | PARTIAL | A phased facade (planks / stone bricks on the red wire) switches to stone bricks when the gate drives the wire. The transparent state was not checked. |  |
| 3-7 | PASS | The red wire turns bright when a signal is on it. |  |
| 3-8 | PARTIAL | Red frame appears after connecting. With redstone a vertical beam appears, but it is dark purple, not blue. Late-joining player not checked (needs multiplayer). | run\screenshots (2026-12-08 ~19:47) |
| 3-9 | PASS | Frame is built, then two beams (X and Z), the column down to the drill and the drill head; textures repeat per block; they follow the drill. Quarry built on a stone platform (superflat is too shallow to see it). The area lines inside the frame look dark purple. | run\screenshots (2026-12-08 ~19:54) |
| 3-10 | PARTIAL | Mining Well: red LED lit. Pump (energy full): green LED lit, no red LED visible. Filler (7.36k of 10k FE, idle): no LED visible. Quarry and Architect LEDs not checked. | run\screenshots (2026-12-08 ~19:56) |
| 3-11 | PARTIAL | Items fly from the Filler to their places in an arc. The late-joining player part needs multiplayer. |  |
| 3-12 | PARTIAL | Wrench on a powered Creative Engine prints `Creative engine output: 40 RF/t`, `80 RF/t`. Piston motion, the full cycle, the selection boxes and the overheat case were not checked. | |
| 3-13 | PARTIAL | After the 2026-12-09 fix: standing under oil above a one-block ceiling for about 35 s no longer crashes the client (the old test world with that setup was opened). The drip itself was not seen (the oil had spread into a large black mass); the robot power particles and the Obsidian Pipe suction were not checked. |  |
| 3-14 | PASS | A tank with lava lights up and lights the ground at night; emptied, it goes dark. | run\screenshots\2026-12-08_19.55.49.png |
| 3-15 | PARTIAL | In a pool of oil on solid ground the player sank to the bottom; fire lit on the oil spread over it (50 fire blocks) and was still burning after 15 s. Heavy movement was not measured; the view inside the oil did not visibly change; the Nether part was not run. |  |
| 4-1 | PASS | Using the Gate Copier on a gate prints `ゲートの設定をコピーしました` and the item icon changes. |  |
| 4-2 | PARTIAL | RF/t and mB/t lines shown (Gold Energy 2560 RF/t, Gold Fluid 80 mB/t); a description line in Japanese on the Stone Item Pipe. Shift lines not checked (computer use cannot hold Shift while looking). | |
| 4-3 | PARTIAL | The mod's tab appears, toasts show, names and descriptions are Japanese. The two blueprint / template advancements have missing-texture icons. Granted with `/advancement`; unlocking by crafting and the count of 20 on screen were not checked (20 files exist). | run\screenshots (2026-12-08 ~19:59) |
| 4-4 | PASS | Run on 2026-12-09 in a new default-terrain world. `/locate biome bcrebornenergy:oil_desert` found a Desert Oil Field at (-4229, -3834); F3 shows `bcrebornenergy:oil_desert` and the desert-like terrain (a small oil pool was there). `/locate biome bcrebornenergy:oil_ocean` found an Ocean Oil Field at (-3708, -6772); F3 shows `bcrebornenergy:oil_ocean`, and `/clone` counts found several thousand oil blocks around it (3835, 2054, 2423 in 31x31 columns), rendered as dark, near-black patches on the sea floor. No crash or log error while exploring. Not checked: the oil texture and flow animation up close, and the biome tint of the sky and water. |  |
| 4-5 | PASS | Robots with the Picker board show the board name, its description and フル充電 (green), 60% 充電済み (yellow), 10% 充電済み (dark red), 充電なし. Charge set with `/give` NBT, not a Charging Table. |  |
| 4-6 | PARTIAL | With the default config the Transport tab lists all facades. The default of `facadeShowAllInCreative` is **true** (`TransportConfig.java:273`); the original registers it as `true` too (`BuildCraftTransport.java:303`, `main.cfg`), so the checklist's "off by default" was wrong and the code stays. The off setting was not tried. |  |
| 4-7 | PASS | After the 2026-12-09 fixes: the background and slot frames are drawn; the P / T / M buttons are saved per line (`Ft` after T, `Fm` after M). With a water bucket in the first slot and T on, the rest of the row shows a bucket, a lava bucket, an oil bucket and other containers. Material mode only has the water bucket itself in vanilla, so no further examples appear there. Needed the match handlers to be registered (see Fixes). |  |
| 4-8 | PARTIAL | Right-clicking one of two path markers draws a line between them. The Builder path part was not checked. |  |

## Other findings (outside the checklist items)

- The Gate screen draws the pipe wire signal action icon (`赤色のパイプ信号`) with the missing texture.
- **Builder front is drawn with the missing texture while it has power.** `BuilderBlockEntity` is an `ILEDProvider`, so `LedRenderer` draws `builder_block/led_red` / `led_green`, which do not exist.
- **Filler Clear drops `bcreborncore:build_tool_box` items.** `BptBuilderBase.createDestroyItems` uses it as the flying marker item, and `BuildingItem.build()` drops the consumed stacks when `writeToWorld` returns false.
- **Japanese translations added later the same day** (`assets/bcreborn/lang/ja_jp.json`, every key of `en_us.json`), plus names for items that had none in any language (paintbrushes, List, Map Location, Redstone Crystal). Checked by key coverage and GameTests only; **then checked in the client**: block and item names, the paintbrush colour, the Filler, Emzuli Pipe, Gate and Stone Engine screens and the gate tooltips are Japanese (the engine energy tab and the config screen were not looked at). A blank blueprint / template showed an empty name `[]` (older bug in `BlueprintItem.getName`); fixed and re-checked, GameTest `blueprintItemIsNamedWhenBlank`.
- **Fixed and re-checked later the same day**: the blueprint / template item models (clean and used), `Spring` (bedrock, as in the original), `Build Tool` and `Build Tool Box` (the original "unknown" icon; they have no art), the oil / fuel block particle models, the Architect buttons and the Library delete button. Other keys that only the 1.7.10 `en_US.lang` had (blueprint tooltips, robot board names and so on) were added in English, and the Builder screen now uses the existing keys; those were not looked at in the client. Left as they were: blank `Path Marker` / `Blue Marker` item icons, the `bcrebornfactory:refinery` blockstate warning, and the missing Japanese translations.
- Missing textures in the BCReborn Core creative tab: `Spring`, `Build Tool`, `Build Tool Box`. `Path Marker` and `Blue Marker` have blank item icons.
- **Blueprint item has no texture.** `bcrebornbuilders:blueprint_standard` is drawn as the purple/black missing model (there is no item model for it under `assets/bcrebornbuilders/models/item/`).
- Beams that should be blue (landmark axis beam, Architect area box) look dark purple.
- Electronic Library screen: the delete button shows a raw key (cut off, reads `ui.del`).

- **Laser beam is not visible.** Laser -> Stamping Table works (the laser data has `isVisible: 1b`), but no beam is drawn. `run\logs\latest.log` has `java.io.FileNotFoundException: bcrebornsilicon:textures/entity/laser.png` (the file does not exist). From the code, `LaserBlockEntityRenderer` also translates to `laser.head` while `LaserData.update()` computes the angles for tail -> head (`LaserRenderer` translates to `tail`), so the beam would extend away from the table. **Fixed and re-checked**: `LaserBlockEntityRenderer` now uses the shared `LaserRenderer`; the red beam reaches the table. It appears a few seconds after a table starts needing energy (the laser searches for tables at intervals).

- Filtered Buffer screen: the "インベントリ" label overlapped the storage slot row; the background has only 6 px there, so the label is no longer drawn (**fixed 2026-12-09**, checked in the client: the screen has no label between the storage row and the inventory).

- Wooden-family item pipes (checked: Emerald) connected only to the inventory on their extraction side. The original `PipeItemsWood` has no connection rule of its own (`PipeTransportItems.canPipeConnect`: any inventory with accessible slots, bans only against other wood-family pipes), so **fixed on 2026-12-09**: Wood, Emerald and Emzuli item pipes join every adjacent inventory and only the extraction side is chosen among them (GameTest `woodPipeJoinsEveryAdjacentInventory`). **Checked in the client**: a Wood pipe with chests on three sides joins all three and extracts from only one (`ExtractionSide` 1).

- Architect screen: the option buttons show raw keys (`tile.architect.rotate`, `tile.architect.excavate`, `tile.architect.noallowCreative`, cut off by the button width). `ArchitectScreen.java:80-82` uses `tile.architect.*`, which exists only in the legacy `assets/bcreborn/lang/en_US.lang`, not in any `.json` language file.
- Japanese language: pipe, wrench and several screen strings are English (`Wood Fluid Pipe`, `Filler`, `Fill`, `Filling Resources`, `Extraction Presets`). `bcreborntransport/lang/ja_jp.json` has no pipe block names.

## Fixes after the run (2026-12-09, re-checked in the client)

- **3-3**: wooden-family item and fluid pipes (Wood, Emerald, Emzuli) now draw the whole extraction arm with the material's solid texture and the other arms with the standard one, as the original `PipeItemsWood` / `PipeFluidsWood.getIconIndex()` does (the Iron output arm in reverse). The `*_extract_*` overlay models, which only textured the hidden end faces, are gone.
- **3-13**: `FluidDripParticle` takes its drip sprites from the particle atlas that the particle engine registers with the texture manager, not from `Minecraft.getTextureAtlas` (which only knows the model manager's atlases). Oil or fuel above a one-block ceiling should no longer crash the client.
- **4-7**: the List screen draws its `list_new.png` background (176 x 191) and the one-stack frame from the right place, and no longer draws the title under the label field. `ImageButton` passed 0 as the button id to its listener, so every P / T / M button toggled line 1's P; it now passes its own id, so T and M are saved and the example items appear. The buttons also show the hover states of the original.

- **4-7 (List examples)**: while re-checking the List it turned out that `ListRegistry.registerHandler` was never called, so the List had no match handlers at all: type / material matching matched nothing and no examples were shown. `BCRebornCore.registerListHandlers()` now registers the Class, Fluid, Tools, Armor and Ore Dictionary handlers; GameTest `listMatchHandlersAreRegistered`. `ListRegistry.itemClassAsType` stays empty (the original filled it for a few item classes).

- **Other defects fixed later on 2026-12-09** (GameTests pass; **checked in the client**: the marker item icons, the blue landmark signal beams (now blue) and the Builder front (drawn normally). **Checked later in the client too**: the Gate's pipe wire signal action (an iron/basic gate on a pipe with a red wire offers `Red Pipe Signal` with its own red icon, no missing texture) and Filler Clear (a Filler set to Clear emptied a 4x4x4 stone area and no `build_tool_box` item was dropped; a Filler placed by `/setblock` only takes the landmark box if the landmarks were linked first by right-click): the Gate's pipe wire signal action icon (`ActionSignalOutput` pointed at a file that does not exist; it now uses `trigger_pipesignal_<colour>_active`); the Builder front (`LedRenderer` skips an LED sprite that is missing, as the Builder has no LED art); Filler Clear (`BuildingItem.build()` no longer drops the `build_tool_box` marker items); the dark purple blue beams (the vertices used overlay 0,0, the red hurt flash of entity render types, and `LaserRenderer` hid it with a 60/60/255 tint on blue beams; it now uses `OverlayTexture.NO_OVERLAY` and no tint); the blank `Path Marker` / `Blue Marker` item icons (item models now use the block texture). The English strings listed under the Japanese language finding were filled in by the "埋める" fix: `ja_jp.json` now covers every key.

- **Wood / Emerald fluid pipes** (checked against the original on 2026-12-09): they join every adjacent fluid handler, as the original `PipeTransportFluids.canPipeConnect` does, so there is no extraction-side restriction as with the item pipes. They did join each other, though; the original `PipeConnectionBans` keeps Wood and Emerald fluid pipes apart (also from their own kind). **Fixed**: `WoodenFluidPipeBehaviour` and `EmeraldFluidPipeBehaviour.canConnectTo`, GameTest `woodFluidPipesDoNotJoinEachOther`. **Checked in the client**: a Wood fluid pipe with another Wood fluid pipe on one side and an Emerald fluid pipe on the other has no arm to either (the pipes stand apart), and joins a Cobblestone fluid pipe and a tank.

- **Pipe connection bans checked against the original `PipeConnectionBans` (2026-12-09)**: the ban table is now one class, `PipeConnectionBans`, used by `PipeBlock.canConnectTo` and by the power transfer (`PipeBlockEntity.canTransferEnergy`). Fixed: Quartz item / fluid pipes did not stay apart from Stone and Cobblestone (the original bans all three pairs, but each kind joins its own); Wood and Emerald power pipes joined each other (the original bans Wood-Wood, Emerald-Emerald and Wood-Emerald); Stone and Cobblestone power pipes did *not* join (the original has no ban for power pipes); Obsidian and Stripes item pipes refused each other (the original only bans Obsidian-Obsidian and Stripes-Stripes). GameTest `connectionBansFollowTheOriginal`; `disconnectedPowerPipesRejectDemandAndEnergy` now uses Wood and Emerald, because it had been built on the wrong Stone / Cobblestone ban. **Checked in the client** with eight pairs side by side (block states read with `/execute if block`): Stone-Quartz, Quartz-Cobblestone, Wood-Emerald power, Wood-Wood power and Quartz-Stone fluid stay apart; Quartz-Quartz item, Obsidian-Stripes and Stone-Cobblestone power join.

- **Second client pass over the PARTIAL items (2026-12-09)**:
  - 1-3: the Builder shows no "Inventory" / resources headings while it holds no blueprint; the original `GuiBuilder` draws them only with a blueprint, so this is as the original. The Architect drew an "Inventory" label under the name field that the original `GuiArchitect` does not have (it draws only the title): **removed**. The Architect option buttons now read `Rotate: On`, `Excavate: On`, `Mode: Survival` (English).
  - 2-3: the original `ContainerEmeraldFluidPipe` also has exactly one filter slot, so the Emerald fluid pipe screen is as intended.
  - 3-1: items move through a Wood -> Stone -> Lapis -> Stone item pipe line into a chest (checked in the client). The painted-item box could not be caught in a still image.
  - 3-10: a powered Quarry, Architect and Filler show no LED while idle. This follows `getLEDLevel` (Filler: done / working; Architect: working or mode; Quarry: energy state and working); the LED renderer itself is checked with the Mining Well and the Pump.
  - 4-3: `/advancement grant @s everything` gave 1412 advancements and the screen opens; the mod's own count of 20 was not read off the screen.
  - Still not checkable with computer use (Shift or a held right button, or two players): 2-9 Shift-drag / right-drag, 4-2 Shift lines, 3-8 and 3-11 late-joining player.

- **2026-12-10**: the `bcrebornfactory:refinery` blockstate warning is gone (a particle-only block model; the block entity renderer draws the refinery). GameTest `clearPatternRemovesBlocksWithoutDrops` covers the Filler Clear fix: it removes the blocks while their removals are in flight, which dropped `build_tool_box` items before the fix.

- **Japanese, 2026-12-10**: keys that only the 1.7.10 `en_US.lang` had (gate wire / expansion tooltip, blueprint author, List buttons) and hard-coded text (robot name "Display name", power limiter "RF/t Limit", builder name) now have keys in both languages. GameTest `japaneseHasEveryEnglishKey` checks that `en_us` and `ja_jp` hold the same keys.

## Errors from the logs

### Server crash (item 2-10)

```
Description: Ticking block entity
java.lang.NullPointerException: Cannot read the array length because "p_130088_" is null
  at net.minecraft.network.FriendlyByteBuf.writeByteArray(FriendlyByteBuf.java:353)
  at com.peco2282.bcreborn.common.blueprint.LibraryId.writeData(LibraryId.java:159)
  at com.peco2282.bcreborn.common.packet.s2c.DownloadBlueprintPacket.encode(DownloadBlueprintPacket.java:42)
  at com.peco2282.bcreborn.common.packet.BCNetworkManager.sendToPlayer(BCNetworkManager.java:231)
  at com.peco2282.bcreborn.common.packet.BCNetworkManager.sendDownloadBlueprint(BCNetworkManager.java:154)
  at com.peco2282.bcreborn.builders.block.entity.BlueprintLibraryBlockEntity.storeToPlayer(BlueprintLibraryBlockEntity.java:169)
  at com.peco2282.bcreborn.builders.block.entity.BlueprintLibraryBlockEntity.tick(BlueprintLibraryBlockEntity.java:131)
```

### Missing texture

```
java.io.FileNotFoundException: bcrebornsilicon:textures/entity/laser.png
```

### Missing models / textures at load (`run\logs\latest.log`)

```
Unable to load model: bcrebornbuilders:blueprint_standard#inventory, blueprint_template#inventory
Unable to load model: bcreborncore:build_tool#inventory, build_tool_box#inventory, eternal_spring#inventory
Unable to load model: bcrebornenergy:block/fluids/oil_still, fuel_still
Exception loading blockstate definition: bcreborncore:build_tool, bcreborncore:eternal_spring, bcrebornfactory:refinery (missing variants)
```

## Third pass (2026-12-13)

Commit under test: `f6bf2459`. Computer use on Windows 11, `gradlew.bat runClient`. World `BCR verification` unless noted.
Rules: the computer-use instructions pasted by the user (not committed), with the order replaced by the third-pass prompt.

| Item | Result | What was seen | Evidence |
|---|---|---|---|
| D-2 | REPRODUCED (new warnings only) | Restarted once. No `Unable to load`, `missing` or `Exception` line names `bcreborn` or BCReborn models: the earlier list (blueprint models, `build_tool`, `eternal_spring`, `oil_still` / `fuel_still` models, refinery blockstate) is gone. Remaining: `Unused frames in sprite bcrebornenergy:block/fluids/{oil,fuel,redplasma}_still: [20..31]` (see Errors from the logs) and the dev-only mixin refmap warning. | `run\logs\latest.log` |
| D-3 | REPRODUCED | All 7 BCReborn creative tabs opened and scrolled (the JEI `@bcreborn` filter could not be typed: keys did not reach the JEI search box). No purple/black or blank item. Found: (a) **every gate item looks the same** (a dark red square) whatever the material, logic or expansion (hover: Gold OR, Emerald AND, Quartz OR + pulsar gates); the original draws material + logic. Suspected cause: `assets/bcreborntransport/models/item/gate.json` is a fixed `item/generated` with `layer0: item/gates/gate_logic_and`, although `textures/block/gates/gate_material_*.png` exist. (b) The Build Tool and Build Tool Box items and a "Build Tool facade" (建築ツールのファサード) show the red `?` "unknown" icon (known placeholder art; the facade of an internal block in the list looks unintended). | `run\screenshots\2026-12-13_11.4*.png` |
| A-1 (3-4) | PARTIAL | Tank (16000 mB water) -> Wood fluid pipe + Creative Engine -> 7 Stone fluid pipes -> tank. Switching the engine on, the level in the horizontal run rose step by step (empty -> about 25% -> 50% -> full height of the inner box); after switching off it drained to empty within about 8 s and the target tank got 4150 mB. The flow texture direction could not be judged: arms use the flowing sprite with a flow direction (`FluidPipeRenderer`), but its motion cannot be seen in still images. | `run\screenshots\2026-12-13_11.47.*.png` |
| A-2 (3-4) | PASS | Lava in tank and pipes, roofed, `/time set midnight`: the lava is drawn at full brightness in the dark. The lava in pipes does not emit block light (F3 block light next to the run was 9 both with and without the lava pipes; the 9 comes from the lava tank 5 blocks away). The original also has no `getLightValue` for pipes and only draws the fluid bright (`FluidRenderData` uses the luminosity), so this matches it. | |
| A-3 (3-1) | FAIL | Painted items in a Stone item run (`/data merge block 106 -60 114 {TravelingItems:[{stack:{id:"minecraft:gold_block",Count:1b},entry_direction:"west",progress:0.3f,speed:0.0001f,color:"red"}]}`, and `color:"blue"` at 107): the gold blocks are drawn, **no coloured box around them**. Suspected cause: `textures/block/pipes/item_box.png` is opaque only in its corners (3x3 px L shapes at the four corners), and `ItemPipeRenderer.java:108-117` draws the box through `BoxQuads.box` from 0.25 to 0.75, which takes the UVs from the position, so only the fully transparent middle of the texture is sampled. The original (`PipeTransportItemsRenderer`, box from -4/16 to 4/16) gets the whole texture on each face because 1.7.10 `RenderBlocks` uses the full icon for bounds outside 0..1. | `run\screenshots\2026-12-13_11.50.51.png` |
| A-4 (3-6) | PASS | Phased facade `bcreborntransport:facade{type:1b,states:[{block:"minecraft:oak_planks"},{wire:0b}]}` on the north side of a Stone item pipe with a red wire and a gate (Redstone On -> Red Pipe Signal). Off: the planks facade is drawn; with a redstone block beside the pipe the facade disappears (pipe and gate visible); removing it brings the planks back. | `run\screenshots\2026-12-13_11.52.49.png` |
| A-5 (2-7) | PASS | Fillers placed with `/setblock` (`pattern`, `box` x142..146 y-60..-57 z142..146, cobblestone) and a Creative Engine. Flatten filled the hole below and removed the bumps; Frame drew the 12 edges; Horizon filled the layer under the box and cleared above; Pyramid 5x5 / 3x3 / apex; Stairs rising steps; Box a hollow shell (inner block is air), `done:1b`. | `run\screenshots\2026-12-13_11.5*.png`, `12.0*.png` |
| A-6 (2-6) | PASS | Redstone chipset planned in the Assembly Table (redstone in slot 0): red frame. After taking the redstone out the plan stays and its frame turns grey. | `run\screenshots\2026-12-13_12.01.*.png` |
| A-7 (2-8) | PASS | A blueprint with water (3x3 stone brick ring, one source block, one block on top) recorded by the Architect (`box` set by NBT). In the Builder screen the required list shows stone bricks and a water bucket; the first tank fills from a fluid pipe in 16 px tiles (not stretched); the clear button empties it. The area frame is drawn around the build area, and the Builder built the structure including the water. (My supply pipes stood inside the build area and were cleared by it: a setup mistake, not a bug.) | `run\screenshots\2026-12-13_12.0*.png` |
| A-8 (2-1, 2-2) | FAIL | Half-lit lamp: PASS (two rows of a Diamond gate with the same action, one trigger true and one false: the true row's lamp is half width). Blue / green / red pipe signal triggers and their other-colour parameters show icons and text: PASS. **Pipe direction action of an Iron pipe: FAIL** — an Emerald gate on an Iron item pipe with two connected sides offers `East Pipe Direction` drawn with the missing texture (purple/black), name in English. Cause: `ActionPipeDirection.registerIcons` uses `BCRebornTransport.location("triggers/trigger_dir_…")`, but the files are in `assets/bcreborncore/textures/item/triggers/`; `getDescription()` returns a hard-coded English string. A scan of all other statement icons found no other missing file. | `run\screenshots\2026-12-13_12.0*.png` |
| A-9 (2-9) | PASS | Zone Planner: a zone painted with a left drag, a Map Location item moved into the write slot, the arrow filled and the written item appeared in the output; the front face shows the map preview. | `run\screenshots\2026-12-13_12.07.16.png` |
| C-2 (2-9) | PARTIAL | Left drag paints (`left_click_drag`). Shift + left drag did not erase with `left_click_drag` + `text: shift` (only the coordinate tooltip appeared; the modifier may not reach the game, not proven to be a bug). Right drag: SKIPPED (input not supported: the computer-use drag has no right button). | |
| A-11 (3-2) | PASS | Stone item pipes painted red and blue with paintbrushes: the overlay appears at once and the two do not join; washing one with the plain paintbrush removes the colour and the pipes join at once. Tooltip of a stained pipe item (`BlockEntityTag:{GlassColor:14}`) shows 着色: 赤色. (The inventory icon of the stained pipe is not tinted.) | `run\screenshots\2026-12-13_12.08.*.png` |
| C-1 (4-2) | PASS | Holding Shift (`hold_key`) over a Lapis item pipe in the inventory adds スニーク＋クリックで色を変える (captured during the hold). The Stone pipe has no Shift line. | |
| A-12 (3-5) | PASS | Plug on the east arm of a Stone item pipe: the arm disappears on both pipes (`[east=false]`). Red lens and green filter icons are tinted and drawn on the pipes. Power Adapter on the east face of a Wood item pipe: plate and base drawn, and a Stone power pipe's arm reaches it (`[west=true]`). | `run\screenshots\2026-12-13_12.11.*.png` |
| A-13 (3-10) | FAIL | While working, none of the three show a lit LED: a Filler filling an 8x5x8 box (also after leaving and rejoining the world), a Quarry digging (`stage: 1`, `/data get`), an Architect with a box (copy mode). Suspected cause: the server changes the LED values without sending them: `FillerBlockEntity.setWorking` only calls `setChanged()` (line 155-159) while `getLEDLevel` reads the client's `isWorking` / `done`; the Quarry computes `ledState` in `writeData` (`QuarryBlockEntity.java:694`) but sends an update only at stage changes. The original sends a network update whenever these change (`TileQuarry.receiveNetworkUpdate` redraws on a new `ledState`). Mining Well / Pump LEDs passed in the earlier pass. | `run\screenshots\2026-12-13_12.13.56.png` |
| A-14 (3-12) | PARTIAL | Stone engine with coal and no receiver: body colour blue -> yellow -> red as it heats (green fell between two captures). The selection outline follows the base and the piston. Not checked: the piston over a full cycle (captures taken inside one batch were identical; motion was seen in the second pass), `F3`+`B` hitboxes (computer use cannot send two non-modifier keys). Note: `/setblock ... stone_engine{Items:[...]}` does not fill the engine; `/item replace block` does. | `run\screenshots\2026-12-13_12.17.*.png` |
| A-15 (3-13) | PARTIAL | Oil drips form under a ceiling with oil on top (a 5x5 pool) and fall, leaving splashes; no crash. Fuel drips and robot power particles not checked (a working robot setup was not built). | `run\screenshots\2026-12-13_12.20.*.png` |
| A-16 (3-15) | PASS | Two 1-wide channels, survival: walking forward 8 s moved 2.6 blocks in oil and 15 blocks in water (`/data get entity @s Pos[0]`), so movement in oil is much slower. Nether part not run. | |
| A-17 (4-3) | PARTIAL | After `/advancement revoke @s everything`, crafting a wooden gear by hand on a crafting table granted ちょっと粗削り (in the existing test world, not a new one). The mod tab opens and the blueprint advancement icon is drawn (not missing). The count of 20 was not read off the screen: the tree does not fit and toasts from `grant everything` covered the right side. | `run\screenshots\2026-12-13_12.23.*.png` |
| A-18 (4-4) | PARTIAL | Desert Oil Field: desert terrain next to a drier-green grass tint, sky like a desert. The sky / fog / water colours in `worldgen/biome/oil_desert.json` and `oil_ocean.json` are identical to vanilla desert / ocean, so no visible difference is expected there. Oil surfaces are flat near-black; the texture and flow animation cannot be made out in captures. (The ocean view at the old spot was blocked by the oil copies made with `/clone` in the second pass.) | `run\screenshots\2026-12-13_12.2[6-8].*.png` |
| A-19 (4-8) | PASS | Two path markers linked (red line); a Builder next to the first one with a one-block (gold) blueprint placed a row of gold blocks along the path. | `run\screenshots\2026-12-13_12.32.*.png` |
| B-1 | FAIL | Engine energy tab: Japanese (エネルギー, 現在の出力, 蓄積量, 温度). **Config screen (Mods -> BCReborn-Core -> Config): every tab, heading and option label is a row of □** (the yes/no buttons and 完了, drawn with the vanilla font, are fine). Cause: `BCRebornConfigScreen` draws with the custom font `bcreborn:orbitron` (`assets/bcreborn/font/orbitron*.json`, a single `ttf` provider with no Japanese glyphs and no reference to the vanilla font). The robot name field, power limiter, blueprint author tooltip, List buttons and gate tooltips: see the B-1b row. | `run\screenshots\2026-12-13_12.32.26.png` |
| B-1b | PASS | Japanese: the gate tooltips (対応するワイヤー, 取り付け済みの拡張), the power limiter actions (160 RF/t に制限, 20 RF/t に制限), the blueprint author tooltip (作成者:). The List's P / T / M buttons have no tooltip (as in the original, which draws only the letters). No robot name field was found to check. | |
| D-4 (List tooltips) | REPRODUCED | On the List screen, hovering an item in the inventory shows no tooltip (checked with a written blueprint; the same item shows one in the creative inventory). Suspected cause: `ListNewScreen.renderLabels` only calls `drawTooltipForSlotAt` (advanced slots) and the screen does not call `renderTooltip` for vanilla slots, which 1.20 does not do by itself. | |
| B-2 | PASS | Crafting table: 8 Stone item pipes around red dye give 8 stained pipes (着色: 赤色); 8 stained pipes around a water bucket give 8 clean pipes and leave an empty bucket; breaking a red pipe drops `tag:{BlockEntityTag:{GlassColor:14}}`, which places stained. | `run\screenshots\2026-12-13_12.3*.png` |
| B-3 | PASS | JEI / crafting: structure pipe -> 4 plugs; vanilla hopper + stone gear -> BC hopper (and the iron-chest recipe); a log facade in the crafting table turns its axis; the Assembly Table offers both 鉄 AND and 鉄 OR gates for iron chipset + red and blue wire. Quartz pillar and the other OR materials use the same code and were not tried. Assembly recipes do not appear in JEI (no JEI category). | |
| B-4 | PARTIAL | Water from a tank through a wooden fluid pipe fills the pit; the wrench sets `blocked[2]:1b` on the north side; a redstone block stops the flow (pit stays dry) and removing it resumes. **The closed side looks the same as an open one** (FAIL part): the original draws the valve overlay only on open sides (`original/.../factory/BlockFloodGate.java:92-117`); `FloodGateBlockEntity.isSideBlocked` is not used by any model or renderer. Steps: wrench a side of a Flood Gate and look at it. Suspected fix place: `assets/bcrebornfactory/models/block/flood_gate_block` needs model data / a multipart per side. | `run\screenshots\2026-12-13_12.39.31.png` |
| B-5 | FAIL | Same orientation: built facing east, idle, `burnTime: 0`, no fuel (pass). Builder turned 90 degrees (facing north instead of west): the block **position turns clockwise** (offset (+2,+1) from the Architect becomes (-1,+2) from the Builder) but the **facing turns counter-clockwise**: the east engine is built facing **north** (`facing=north`, `orientation: 2b`), expected south. Steps: record an east-facing Stone Engine with an Architect facing west; build with a Builder facing north; `/execute if block <engine> bcrebornenergy:stone_engine[facing=south]` fails. Cause: `BlueprintBase.rotateLeft` (`common/blueprint/BlueprintBase.java:118-122`) maps (x,z) to (-z,x), a clockwise turn, while `SchematicBlock.turnLeft` (`api/blueprints/SchematicBlock.java:288`) and `SchematicRotatableBlock.java:24` use `Rotation.COUNTERCLOCKWISE_90`. Probably affects every rotatable block in a turned blueprint (only the engine was tried). The GameTest at `transport/test/BuilderGameTests.java:259-260` asserts east -> north, so it passes with the mismatch. | `/data get block 169 -60 167` |
| B-6 | PASS | `/buildcraft version` and `/bc version` print `BCReborn 1.0.0 (Minecraft 1.20.1)`; `/bc op` and `/bc deop` (no argument; they act on the `[BuildCraft]` fake player) report granting and removing operator level. | chat |
| D-1 | NOT REPRODUCED (so far) | Fancy graphics: full fluid pipes (water, lava, oil; straight, corner, vertical; cobblestone, sandstone, stone, gold, quartz) seen from close, from about 20 blocks and at a low glancing angle: no white blobs. Not done yet: from below, Fast graphics, after a resource reload (F3+T cannot be sent; a language change can stand in). | screenshots in chat only |
| D-4 (oil fluid name) | REPRODUCED | The block overlay on a pipe holding oil shows the raw key `fluid.bcrebornenergy.oil`. Steps: fill a fluid pipe with oil and look at it. `EnergyFluids.java:47` (and `:78` for fuel) sets `descriptionId("fluid.bcrebornenergy.…")`, but the lang files only have `block.bcrebornenergy.…` keys. Fuel was not tried. | |

**Paused on 2026-12-13.** Still to do: A-10, A-20, the rest of D-1, D-4, and `### Errors from the logs`.

## Third pass (2026-12-30)

Commit under test: `fc4221d6` (branch `client-fixes`). Computer use on Windows 11, `gradlew.bat runClient`, world `BCR verification`. The section dated 2026-12-13 above is the earlier pass; its open findings are re-checked here.

| Item | Result | What was seen | Evidence |
|---|---|---|---|
| 5-4 gate items | PASS | Items differ by material (corner dots: none/grey/yellow/cyan/green/white), AND/OR and expansions, in the inventory and in the hand; no overlap flicker seen. | screenshots in chat |
| 5-4 placed gates | PASS | Placed gates show material, logic and expansions; an active gate (inventory contains items -> energy pulse) is drawn lit and the pulsar part moves between frames. | screenshots in chat |
| 5-4 item pipe sync | PASS | Wood -> stone -> gold -> lapis -> sandstone run with a branch and an iron turn: items move forward frame by frame, arrive in the chest, and none stays behind (`/data get ... TravelingItems` is empty and nothing is drawn). Iron turn-back and dye boxes are covered separately. | screenshots in chat |
| 5-4 fluid pipe sync | PASS | Water fills the run while the engine pumps, stays steady without flicker, and disappears after the engine stops. | screenshots in chat |
| 5-4 power pipe glow | PASS | The powered gold run draws the yellow power core; after the engine stops it looks the same as a freshly placed, never powered control run (the red centre line is part of the texture). | screenshots in chat |
| 5-4 laser table energy tab | PASS | All 6 tables (assembly, advanced crafting, integration, charging, programming, stamping) show the tab with required / stored / RF per tick. With a laser and the redstone chipset recipe the assembly table showed 100000 RF required, a growing stored value and 40.0 RF/t. | screenshots in chat |
| 5-4 Refinery filters | PASS | Left click with a filled bucket locks the left (oil) and right (water) filters, Shift+left clears, right click locks to the tank's fluid, the centre shows the output (fuel). | screenshots in chat |
| D-4 fluid names (re-check) | FAIL -> fixed and re-checked (`d860d4e2`) | Tooltips and Jade showed `fluid.bcrebornenergy.oil` / `.fuel` as raw keys. Now the Refinery tanks read 原油 and 燃料. | screenshots in chat |
| Advanced Crafting Table label | FAIL -> fixed and re-checked (`2708a920`) | The inventory label was drawn over the first row of player slots; it now sits between the grid and the inventory. | screenshots in chat |
| 5-4 machine screens | PASS | Background darkened once and slot tooltips shown: stone and iron engine, hopper, filler, architect, builder, blueprint library, filtered buffer, zone planner, requester, packager, diamond / emzuli / emerald / emerald fluid pipe, refinery, laser tables, gate. The Programming Table draws its < > buttons over the 6x4 grid (the selection grid is a known feature gap, not changed here). | screenshots in chat |
| 5-4 Architect | PASS | The mode button shows its explanation tooltip. | screenshot in chat |
| Auto Workbench screen | FAIL -> fixed and re-checked (`21e8a42c`) | Right click opened nothing and the inventory went out of sync: `openScreen` did not send the block position the client menu reads. It opens now. No GameTest (opening a screen needs a real client connection). | screenshot in chat |
| 5-4 Iron kinesis pipe | FAIL -> fixed and re-checked (`b8df1651`, `9d492890`) | A wrench did nothing (the override was `onUse`, the block calls `onWrenchUse`). After that fix the pattern still did not change in a reloaded world (next row). Now the wrench shows 20 RF/t and the marks change. | screenshots in chat |
| Reloaded fluid / power / structure pipes | FAIL -> fixed and re-checked (`9d492890`) | Found through the Iron pipe: all pipe block entity types built an item pipe on load, so reloaded non-item pipes had the `item_pipe` type and the client dropped their synced data (by the code the server also gave them no ticker; not observed directly). Repro: place a fluid or power pipe, leave and rejoin the world, change its state. The client check after the fix covered the Iron kinesis pipe only; all pipe kinds are covered by the GameTest `reloadedPipesKeepTheirKind`. | debug log, screenshots in chat |
| 5-1 facades | PASS | Facades are thin (2/16 to the eye), the hollow one has a centre hole (one face looked at), the stained glass one is translucent. Standing on a facade on top of a pipe gives y = -59.0. A torch attaches to a facade face. | screenshots in chat |
| 5-1 pluggable outlines | PASS | Plug, lens, gate, robot station and facades are drawn on the pipes and can be aimed at (right clicks attach and open them); the selection outline covers the pipe and the plug. Outlines of the other pluggables were not zoomed in. | screenshots in chat |
| 5-1 gate action icons | PASS | Pipe direction (Iron, Daizuli, Stripes) and item colour (Daizuli, Lapis) actions have icons. The direction action names are still the fixed English strings `East Pipe Direction` etc. (`transport/statements/ActionPipeDirection.java:39`); not changed, the original wording cannot be checked here. | screenshots in chat |
| 5-2 Quarry build lasers | PASS | The striped lasers disappear once the frame is built; beams and drill are drawn | Quarry at 300 -60 440 with a creative engine |
| A-13 Quarry LED | FAIL → fixed and re-checked | The green LED stayed off while the quarry received energy (the time of the last receive was never stored). Fixed in 7afc0a22 | Screenshots; GameTest `quarryGreenLedFollowsTheEnergyItReceives` |
| A-13 Filler LED | PASS | The green LED is lit while building with a full battery. With less energy than it uses it is lit only for a moment | Filler at 300 -60 420 |
| A-13 Architect LED | PASS | The copy mode LED is lit, also after a client restart. A table placed by `/setblock` with a box but no saved mode stays dark until its next update (cannot happen in normal play). The red LED was not triggered | Architect at 290 -60 420 |
| 5-2 Laser beam | PARTIAL | The beam is yellow with one creative engine and blue with three, and its tip moves. Red and green were not produced | Assembly Table at 280 -60 420 |
| 5-2 Engine animation | PARTIAL | A fuelled iron engine moves its piston. Screenshots cannot compare speeds or rule out an ACTIVE blink | Iron engine at 240 -60 420 |
| Wrench on stone / iron engine | FAIL → fixed and re-checked | The wrench opened the GUI instead of turning the engine. Fixed in a1bde32d | GameTests `wrenchTurnsStoneEngine`, `wrenchTurnsIronEngine` |
| Fuel bucket on iron engine | FAIL → fixed and re-checked | One use filled the tank and also placed fuel around the engine (the client passed the click on to the bucket). Stone engines had the same code. Fixed in 7866af65; now exactly 1000 mB and nothing placed | Before / after screenshots. Client-side result, so no GameTest |
| 5-3 Creative tabs | PASS | All seven BCReborn tabs looked at (first screen of each): no purple / black textures, blank icons or raw keys. Build Tool and Build Tool Box still show a red "?" (D-3, unchanged) | screenshots in chat |
| 5-3 Robot boards | PARTIAL | The tab has the empty board and programmed boards; the two tooltips hovered are translated. Fluid Carrier / Leaf Cutter names exist in both language files, not hovered | screenshots in chat |
| 5-3 Package tooltip | PASS | Items in slots 0, 4 and 8 are drawn on the diagonal of a 3x3 grid | screenshot in chat |
| 5-3 Config screen tabs | PASS | No Factory or Robotics tab; Transport has no pipe enable / disable entries | screenshots in chat |
| B-1 Config screen text | FAIL → fixed and re-checked | All Japanese text was drawn as boxes: the custom fonts had no fallback. Fixed in af5453de by referencing `minecraft:default` after each TTF | before / after screenshots |
| B-5 Turned blueprint | FAIL → fixed, not re-checked in the client | Positions turned clockwise but facings, the pipe outputs, gate directions and filler parameters turned counter-clockwise. All are clockwise now (1b2fbbf3). Three older GameTest expectations that asserted the counter-clockwise result were corrected. Blueprints recorded before the fix by an Architect facing north or south have to be recorded again | GameTest `blueprintTurnMovesAndFacesTheSameWay` |
| A-3 Painted item box | FAIL → fixed and re-checked | The box only showed the transparent middle of its texture. Fixed in 5fee731a | Red corner marks around a painted gold block in the pipe at 106 -60 114 |
| D-4 List screen tooltips | PASS | An inventory item shows its tooltip on the List screen (already fixed by the common screen class) | screenshot in chat |
| Spectator uses a machine | FAIL → fixed, not re-checked in the client | Right click in spectator mode threw a NullPointerException in the client menu: vanilla opens the menu from `getMenuProvider` without the block position. `BuildCraftBlock` offers no menu there now, so a spectator opens no screen | GameTest `spectatorsOpenNoMachineScreen` |
| Startup log | PASS | No BCReborn exception, missing model or texture; only the mixin refmap warning of a development run | runClient logs |

Still open: B-4 (closed Flood Gate sides look open), D-3 (red "?" on the Build Tool and Build Tool Box), the English pipe direction action names. Not checked: laser beam red / green, engine speed comparison, lit and sleeping robots, Programming Table options, the earlier PARTIAL items (A-1, A-10, A-14, A-15, A-17, A-18, A-20, C-2 shift drag, D-1).

## Fourth pass (2026-12-30)

Commit under test: `0296e570` (branch `client-fixes`). Computer use on Windows 11, Japanese client, "Use Item" bound to G for the run. New superflat creative world "BCR verification 3".

| Item | Result | Notes | Screenshot |
|---|---|---|---|
| 5-5 / A-1 Programming Table | PASS | Empty grid and no frame without a board; 17 boards in the 6 x 4 grid, aligned, no empty board, no `<` `>`; the frame follows the clicked board and goes away on a second click, with a tooltip; Shift + click, double click, number key and Q take nothing out; dragging a stack across the grid places nothing; Shift + click moves the boards into the input; the selection survives reopening and rejoining the world; a laser fed by a creative engine fills the bar and puts the selected board in the output | screenshots in chat |
| 5-6 / A-2 1-3 Zone Planner buttons and fullscreen | PASS | `+` and `FS` overlap nothing; tooltips 追加 / 削除 / 全画面; `+` / `-` paints and erases; FS, M and Esc switch, with no slots, inventory or JEI on the fullscreen map | screenshots in chat |
| 5-6 / A-2 4-5 map tools and alignment | PASS | Wheel and `+` `-` zoom, right click centres, F5 reloads; the tooltip over the redstone block reads 1, 6 (its real position); a corner of the painted area reads -68, -31 both windowed and fullscreen | screenshots in chat |
| 5-6 / A-2 6-8 resize, name field, carried item | PASS | A smaller window and GUI scale 1 keep the map fitted, the name and the zone; M, `+` and E go into the name field, Enter / Esc / a map click end the input; no fullscreen while a stack is on the cursor | screenshots in chat |
| 5-6 / A-2 4 painting in fullscreen | PASS | A left drag adds a rectangle and the - tool removes one, exactly where dragged | screenshots in chat |
| 5-6 / A-2 9 map writing and import | PASS | Shift + click puts maps in the top right slot, the arrow fills and a map named zm+e comes out; with yellow selected, the same map in the import slot copies the zone into yellow. The tooltip shows the name twice (item name and description line) | screenshots in chat |
| 5-6 / A-2 10 right drag, Shift + left drag | SKIPPED | The computer use tools cannot drag with the right button or with Shift held | - |
| 5-6 / A-3 1-2 wide zone on a dedicated server | PASS | runServer bound to 127.0.0.1, offline mode. Painted the whole area the planner maps (about 2048 x 2048 blocks), switched colour and back, erased small patches: no disconnect | screenshots in chat |
| 5-6 / A-3 3-4 map item and rejoin | PASS | The zone written to a map, held, put in a chest (by command) and rejoined with, next to the painted planner: no disconnect. Separate finding: the feedback of `/item replace` with that map was not sent (`String too big (was 444142 characters, max 262144)` in the server log), because the chat hover text carries the whole item NBT | server log |
| 5-6 / A-3 5-6 restart and server log | PASS | The zone, with the erased patches, is still there after `/stop` and a restart; no client-only class errors in either server log | server log |
| C-1 Flood Gate closed sides | FAIL → fixed and re-checked | A closed side looked like an open one. The block state now carries the closed sides: open sides draw the valve, closed ones the plain texture (67452dec) | GameTest `floodGateShowsItsClosedSides` |
| C-2 Build Tool / Build Tool Box "?" | Cause found, not changed | Data generation gives both the placeholder `item/unknown`. Neither has a recipe; both are in the creative tab, and the box is also what flies to a block the builder or quarry removes, so it is seen in normal play. Needs a texture | read from the code |
| C-3 Pipe direction action names | FAIL → fixed, not checked in the client yet | The names were fixed English strings; they use translation keys now (90fd871b) | - |
| B-1 spectator right click | PASS | Stirling engine, quarry, assembly table and Zone Planner open no screen in spectator mode, no exception in the server or client log; in creative the Zone Planner opens again | run/screenshots |
| B-2 rotated blueprint | PASS | A blueprint recorded by the Architect (gold block, east-facing Stirling engine, Iron pipe) built by four Builders facing north / east / south / west: positions and the engine direction turn clockwise in 90 degree steps. The output direction of the Iron pipe was not checked (the pipe had no connections) | `/execute if block` report in the server log |
| B-3 robot with a blocked way | SKIPPED | Hard to reproduce by hand; covered by GameTest | - |
| B-4 Obsidian pipe | PASS | Powered by a creative engine, it sucks 5 diamonds dropped two blocks from its open side; they arrive in the chest | `/data get` of the chest |

**Paused on 2026-12-30.** C-3, D and A-2 10 were done on 2026-12-31 (below).

## Fifth pass (2026-12-31)

Branch `unattended-work`, up to `a64d6249`. Computer use on Windows 11, "Use Item" bound to G, world "BCR verification 3", Japanese and English client. The commits after `a64d6249` only change documents.

| Item | Result | Notes |
|---|---|---|
| C-3 Pipe direction action names | PASS | Japanese and English, on an Iron pipe |
| Iron pipe in a rotated blueprint | PASS | The output direction turns with the blueprint in all four directions |
| Laser beam | PASS | Red, yellow, green and blue by power (colours and thickness fixed in 6dc11994) |
| Robots | FAIL → fixed and re-checked | Black boxes instead of the robot (1fc73220), missing wearables (9bd406c3), client crash on the energy particles (f1cff8ab). The light of a charging robot was not seen |
| Fuel drip, lava glow | PASS | - |
| Flow direction in fluid pipes | PARTIAL | The fluid arrives; the animation was compared on two images only |
| Build Tool textures | PASS | Block and inventory. The Build Tool Box flying to a block was not seen |
| Stacked tanks, filler pattern, builder lamp, architect waves, construction marker, engine smoke and dust | PASS | New in 62ccda16, 4234b1f2, 859c0405, c312dc79 |
| Filler patterns | PASS | Flatten, Frame, Horizon, Pyramid, Stairs, Box |
| Assembly Table | PASS | Dark red frame while a material is missing |
| Builder | PASS | Box, blueprint with water, button that empties the tanks, building along path markers |
| Facades | PASS | Phased facade with a transparent state; creative tab with `facadeShowAllInCreative` off |
| Pipes | PASS | Lapis / Daizuli recolour, Power Adapter, arm behind a lens |
| Gates | FAIL → fixed and re-checked | The front of the body was missing (1b2c0f9d). Lamps, wires and the direction parameter are right |
| LEDs | FAIL → fixed and re-checked | Filler and Pump (e33a489f, 959ef654). The red LED of a working Architect was not seen |
| Machine screens | FAIL → fixed and re-checked | Labels were not where the original has them (a2e84c02) |
| Landmarks | FAIL → fixed and re-checked | The box was lost on reload, no beam when placed on power (bcde9bfc). The beam is blue now |
| Quarry / Mining Well | FAIL → fixed and re-checked | Item hatch and front of the Mining Well (01e7e381) |
| Engines and Chutes under a block | FAIL → fixed and re-checked | They were black (97d70267) |
| Oil and fuel | FAIL → fixed and re-checked | Seven blocks wide, oil ten times slower (25418430); the textures were tinted twice, so oil was plain black (a64d6249) |
| Plug on a Diamond pipe | FAIL → fixed and re-checked | Goes on without opening the screen, comes off with sneak + plug (0a779b24). Facade, wire, map and water bucket: GameTest only |
| Hardness, tools, collision of engines, solid sides | not checked in the client | GameTest only (7f160ff4, 649f8e3b) |
| Old wide map in `run/bcr-server-verification` | not checked | The old formats are covered by GameTest |
| Right drag, Shift + left drag on the zone map | SKIPPED | Computer use cannot send them |

### After the machine comparison (2026-12-31, 13:33)

Checked in the client on commit `bf9aab41`, English, world `BCR verification 3`.

| Item | Result | Notes |
|---|---|---|
| Stirling Engine burning paper | PASS | 1 RF per tick: the stored energy rose by 300 in 15 s, and the ledger reads 1 RF/t |
| Engine piston | PASS | It rests on an engine without a receiver, and moves on the engines that feed a Mining Well and a Refinery |
| Refinery magnets | PASS | They move up and down while oil turns into fuel |
| The other fixes of the comparison | not checked in the client | GameTest or code comparison only |

### After the comparison of items, blueprints and lists (2026-12-31, 13:55)

Checked in the client on the code of commit `ec5ac014`, English, world `BCR verification 3`.

| Item | Result | Notes |
|---|---|---|
| Item leaving an open pipe | PASS | It lands about a block further in the direction of the pipe |
| Build Tool Box flying to a block | PASS | A Filler clearing obsidian sends a line of red boxes |
| Cracks while a block is cleared | PASS | Seen on iron blocks; gone once the block is gone |
| The other fixes of this comparison | not checked in the client | GameTest or code comparison only |

### After the comparison of screens and clicks (2026-12-31, 14:13)

Checked in the client on the code of commit `33d16d5a`, English, world `BCR verification 3`.

| Item | Result | Notes |
|---|---|---|
| Architect Table name | PASS | The field has the focus on opening, "e" is typed instead of closing the screen, Escape first leaves the field |
| List label | PASS | "stone eg" typed and still there after reopening; the tooltip of a filter shows at the mouse |
| Builder with 35 kinds of blocks | PASS | Scrollbar drawn and dragged to the end, "Needed: 1" tooltip at the mouse, the erase button turns red under the mouse |
| Electronic Library with 20 entries | PASS | Scrollbar dragged, blueprints blue and templates black, long names cut, the selection stays while scrolling |
| Emerald pipe, Emerald Fluid Pipe, Filler | PASS | Original texts of the three filter modes, buttons light up under the mouse only; pattern changes on click |
| Filtered Buffer | FAIL → fixed and re-checked | Closed signs were missing; the sign goes away once the slot has a filter (c3ddb8ad) |
| Engine heat | PASS | The ledger reads 95.21 °C |
| Engine chamber | FAIL → fixed and re-checked | Seen on a Stirling Engine facing up and east with the piston out (15032f0b); items show the piston half out |
| Robot on a station | PASS | Station put on a pipe and a Picker robot placed in survival |
| Mining pipe | PASS | The player stops at it |
| Gate copier messages | PASS | "Gate settings copied" and "Gate copier cleared"; the texts are the port's own |
| Drips on fuel | PASS | Yellow drops fall below the stone |
| Colours on a map, wheel on gate parameters, Shift + click on phantom slots, dropped path markers | not checked in the client | GameTest or code comparison only |
| Power in pipes | PASS | Cyan bars, thicker with more power. The red bar of an overloaded pipe was not seen |
| Facades in the world and as items, names in tooltips | PASS | "Facade: Stone Bricks (Hollow)"; a phased facade lists "Default: Oak Planks" and "Red: Transparent" |
| Pipe, plug, lens, frame and robot station items | PASS | |
| Outline and pick block on pipes | PASS | Centre, arm and facade |
| Item pipes next to the workbench, requester, zone planner, architect and library | PASS | All connect |
| Architect: title, empty name field, red LED while working | PASS | |
| Electronic Library: selection after a delete | PASS | The next entry is selected |
| Robot charging at a station on an energy pipe | PASS | 2220 to 5580 RF in about 9 s, cyan light on |
| Clicks on pipes and machines in survival | PASS | A pipe is placed next to an engine; water bucket washes a stained pipe and stays full; a wire and a facade are used up. A torch holds on the Pump, whose sides are solid in the original too |
| Colours of glass, lenses and item boxes | FAIL → fixed and re-checked | Modern dye colours were used, and the glass covered the bars of the pipe |
| Pipes and frames | FAIL → fixed and re-checked | The inside was not drawn, arms ended in a wall and stopped short of chests and tanks |
| Robot station | FAIL → fixed and re-checked | Its texture was squeezed |
| Fluid in stacked tanks | FAIL → fixed and re-checked | A gap at every joint. Water, lava and oil looked at |
| Map on the front of the zone planner | FAIL → fixed and re-checked | It was dark at night; the original is always lit |
| Turning of robots across the south | fixed, not seen | Code comparison only: the yaw was interpolated the long way round |

### Remaining items (2026-12-31, 17:26)

| Item | Result | Notes |
|---|---|---|
| Red bars of an overloaded energy pipe | PASS | Seen on a cobblestone kinesis pipe |
| Engine on a wood fluid pipe | FAIL → fixed and re-checked | Only the redstone engine powered wood, emerald, obsidian and stripes pipes, power adapters and robot stations (093ec498). A creative engine now moves lava from tank to tank; the other pipes and the station are covered by GameTest only |
| Direction of the flow in a fluid pipe | PASS | In pictures 0.8 s apart the bright spots of the lava move the way the lava goes |
| Break particles | FAIL → fixed and re-checked | Purple and black pieces (fd30b0bd). Looked at on the filler and the stone engine only |
| Machines dropped, in the hand and in item frames | FAIL → fixed and re-checked | As large as the placed block (b51a3f66) |
| Breaking in survival | PASS | A stone engine stands 4 s of bare hands and drops with an iron pickaxe; so does the filler. Standing beside the body of an engine was not tried |
| Torches | PASS | They fall off the filler, builder, architect, laser, stone engine and tank and hold on the pump and on stone |
| Path marker | PASS | Refused on a slab, placed on the side of a stone, drops when its support is removed |
| Colours on a map | PASS | Black oil, yellow fuel, grey machines, brown workbench; tanks and pipes do not show |
| Wheel in the gate screen | PASS | Trigger, action and the parameter of the redstone action |
| Chute | PASS | Shift + click moves stacks in and out; a pipe in the hand is placed instead of opening it |
| Shift + click on a phantom slot | PASS | Sets the held item. Halving, doubling and dragging are covered by GameTest only |
| Map location on a pipe | PASS | Stores the position and the side |
| Old map with a large zone | PASS | Opened in a copy of the old world: no disconnect, no error, tooltip fine. Rewriting it in a zone planner is covered by GameTest only |

### Last remaining items (2026-12-31, 18:42)

Code of 1aea4720. No new fault was found.

| Item | Result | Notes |
|---|---|---|
| Zone Planner: painting and erasing | PASS | Left drag paints a rectangle. Shift + click erases, and so does a drag with the remove tool. Shift + drag itself could not be sent; Shift is read when the button goes down, and the drag is the one of the remove tool |
| Zone Planner: moving the map | PASS | Right drag moves the map and the zone by the dragged distance, in the window and in fullscreen; right click centres. The right drag was sent to the window as mouse messages |
| Break particles of the other blocks | PASS | Wood, iron and creative engine, chute, tank, refinery, mining well, requester, zone planner, builder, architect, library and the three markers: no purple pieces |
| Engines on the other pipes | PASS | Creative engine on an obsidian pipe (picked up 8 ingots), a stripes pipe (broke a plank), a power adapter on a wood pipe (moved 64 cobblestone), an emerald pipe with a filter (moved 64). Without a filter the emerald pipe moves nothing, as in the original. The engine below a robot station runs |
| Old map rewritten in a zone planner | PASS | The large zone was imported and written back; the player file shrank from 125 KB to 1.7 KB, and `/item replace` with the map gives no error |
| Standing beside the body of an engine | PASS | Engine facing up: on the base, at half a block. Engine facing east: on top of the trunk, at three quarters |
| Amounts in phantom slots | PASS | Auto workbench: 9, Shift + left click 5, Shift + right click 10, right click 11. A drag sets one item in each slot, also in the filtered buffer |
| Robot turning past ±180° | PASS | Yaw set to 170 and -170 in turn: all 18 pictures show it on the short way |
| Block sounds | NOT TESTED | They have to be heard by a person |

### Items without a record (2026-12-31, 18:55)

Code of 582b1594. Moving things were measured on pictures of the window taken about every 30 ms.

| Item | Result | Notes |
|---|---|---|
| Placed sandstone and emerald kinesis pipes | PASS | Cream and green bars with red corners. Emerald joins the engine and the laser, sandstone joins only pipes and leaves the laser beside it alone |
| Item sucked in by an obsidian pipe | PASS | The diamond flies to the pipe in about 0.15 s, faster towards the end, and is gone inside it |
| Stamping table bar | PASS | Two shades of blue change places every 0.2 s (4 ticks) |
| Overheated engine and the wrench | PASS, one fault fixed | A full stone engine stops with a black trunk and stays stopped at 20 degrees and 0 RF. A wrench starts it again (blue trunk, piston moving, power rising) and does not turn it. Fixed on the way: the engine still sent power in the tick it overheated and kept its pumping flag (c121040d). The fix shows nothing new on screen and is covered by GameTest only |
| Piston speed of the creative engine | PASS | One stroke takes 2.6 s at 20 RF/t, about 0.7 s at 160 RF/t and 0.45 s at 1280 RF/t: 52, 14 and 9 ticks, as the original formula gives |

### Second comparison with the original (2026-12-31, 19:58)

The fixes of this round and what they show in the client. The first four rows ran on the code before the pipe fixes, the rest on abd4284f, except the wrench, mining well, pump and engine rows, which ran on 176efed2.

| Item | Result | Notes |
|---|---|---|
| Thrown package | FAIL (crash) → fixed and re-checked | The client crashed when a package was thrown: its entity had no renderer. It also fell at the thrower's feet. It now flies and spills its items, from the hand and from a dispenser (01c953c0) |
| Screen of old lists | FAIL → fixed and re-checked | Background, items by cursor, the "Accept Equivalents" button and the name work and are kept after reopening (724797f4) |
| Lasers in the dark | PASS after the fix | At midnight the laser of a path marker is dim, the beams of landmarks stay bright (1e4f2d9e). The lasers of robots and construction markers were not looked at in the dark |
| Planned recipes of the Assembly Table | PASS | Red frame when planned, grey frame without materials |
| Mining well into an item pipe | FAIL → fixed and re-checked | The output now travels through the pipes into the chest (9f5ef276). Before, it vanished into a hidden filter of the pipe (found in the code, not looked at) |
| Wrench on an arm of a wood pipe | PASS | The arm that is hit becomes the extraction side ("Extraction side: east") |
| Fluid pipes beside the pump | PASS | A wood and a cobblestone fluid pipe join it |
| Fuel of an engine | PASS | 33 coal are in the saved data of the block. Reopening and dropping are covered by GameTest only |
| Robot station after reopening the world | FAIL → fixed and re-checked | "Station is already taken" on a free station: a station loaded with its pipe never entered the registry (abd4284f). A robot can be put on it now |
| Solid robot | PASS | A player stands on a docked robot at its upper face (y 150.75). A boat that stopped next to it did not pick it up |
| Swinging tool of a robot | PASS | The pickaxe of a miner swings every 0.45 s (9 ticks) while it breaks ore |
| Pulsar gate | PASS | The plate slides all the way out and back in about 5 s |
| Builder: floor torch, lever, ladder, fences, leaves, snow | PASS | All are built and the Builder finishes. Fences are joined, the leaves are persistent, the snow has 3 layers |

Covered by GameTest only at that time (most were looked at later, see the next section): gate statements in a turned blueprint, stained pipes and wires with a stripes pipe, the slots of the Packager and the charging and integration tables, ore costs, plugs beside structure pipes, tridents and the obsidian pipe, TNT and robots.

### Comparison of the remaining classes (2026-12-31, 21:07)

Rows marked "775774c7" ran on that commit, before the fixes of this round; the others ran on f034b3db.

| Item | Result | Notes |
|---|---|---|
| Laser on walls, floor and ceiling | FAIL → fixed and re-checked | Every laser stood upright; it now points away from its block on the floor, the ceiling, the south, east and west side (23d8a905). North was not in view |
| Flood gate | FAIL → fixed and re-checked | The open sides had a white border; the plain texture now shows below the valve (e9d280b0) |
| Refinery | FIXED, looks right | Turned by 90 degrees, the output tank is now on the facing side (looked at south and east). Far walls and the fluid are drawn without flicker in still pictures (5f5fb0d5) |
| Programming, integration and charging table | FAIL → fixed and re-checked | The screen of the programming table was a white plate; it is glass now. The other two are as high and wide as in the original (23d8a905) |
| Arms of wood and emerald kinesis pipes | FAIL → fixed and re-checked | Solid towards every engine, two at once on the wood pipe, and open again when the engine is removed (4695894c) |
| Light of the robot station | PASS after the fix | Green when free, red when a robot is linked, also after reopening the world (a907eff6) |
| Robot without power after reopening the world | PASS after the fix | Still a miner (3908fee7) |
| Laser of the construction marker | PASS after the fix | Drawn after reopening the world, bright at midnight (10f85bb4) |
| Emzuli pipe buttons | PASS after the fix | From none: left click gives white, right click black (57a605ce) |
| Filler pattern in a gate | PASS after the fix | The tooltip says "Pattern: Stairs" (ec44a11c) |
| Gate in a turned blueprint | PASS | Architect facing south, Builder facing east: "pipe direction east" became "north" in the built pipe |
| Stained pipe and wire with a stripes pipe | PASS | The new pipe has the red glass of the item. A void pipe pulled the row back and it was laid again: red glass and red wire were still there |
| Builder in survival: ores | PASS (775774c7) | Diamond ore is built as stone, iron ore as iron ore for one iron ore |
| Trident and arrow at an obsidian pipe | PASS (775774c7) | The arrow is sucked in, the trident stays |
| Slot of the packager and the charging table | PASS | Cobblestone is refused (packager on 775774c7) |
| Plug beside a structure pipe | PASS | The red wire ends at the plug and goes on without one |
| Fuel of an engine | PASS | 7 coal are there after reopening the world and drop when the engine is broken |
| TNT without an igniter beside a robot | PASS | The robot is alive with full health. This robot had no power and was pushed away by the blast; the original adds the blast to its motion in the same way (read in the code) |

Covered by GameTest only: shares of a fluid between outputs, inputs of an empty fluid pipe, wooden fluid pipes without a tank, energy triggers on wooden kinesis pipes, uncut power demand, redstone at Iron and Daizuli pipes, lists by type and material, stations on emerald pipes, saving the used materials, handing back items that are no blueprint, the slots of the integration table.

Changed but not seen: the laser of a robot in the dark (nothing in the mod switches it on, apart from the API). The other changes of this round were checked in the next section.

### The changes nobody had looked at (2026-12-31, 21:25)

On 471b52d2.

| Item | Result | Notes |
|---|---|---|
| Architect Table: name and settings | PASS | "house" and "Rotate: Off" are still there after closing the screen and after reopening the world |
| Electronic Library: click below the list | PASS | With 15 entries, a click on the inventory leaves the selection alone |
| Electronic Library: entry of the wrong kind | PASS | A template entry is not written onto a blueprint and the item stays. As in the original, the item has to be put in again after another entry is selected; then it is written |
| Integration Table slots | PASS | Cobblestone is refused by an expansion slot, the preview and the output |
| Direction parameter of a gate | PASS | Emerald gate on a fluid pipe with tanks west and east: the first click gives west, the second east, kept after reopening the screen |
| Screen of the List | PASS | No "Inventory" label |
| Box of the Builder | PASS | Drawn after reopening the world. A second player who joins later was not tried |

Covered by GameTest only: a library entry over 1 MB stays in its slot, the 400 mB limit of the pump, containers with fluid never drain a tank (d80c01ba), the blueprint deployer of the API (3561f394), capability data of items in pipes (e9f27154).

### While filming the preview (2027-01-01)

On 3e14d732, in a new creative world with natural terrain. Everything was placed, filled and switched on by hand, without `/tp` or `/setblock`. Jade, JEI and the other mods of the development client were loaded.

| Item | Result | Notes |
|---|---|---|
| Item pipes | PASS | Chest, wooden, two cobblestone and a golden pipe, chest; a Redstone Engine switched on by a lever. Iron travels through the pipes and arrives in the second chest |
| Land Marks | PASS | Four of them, one on a column, joined by one right click: red lasers on all three axes |
| Filler | PASS | Takes the box of the Land Marks (they drop as items) and draws it with stripes. "Pyramid" chosen in its screen, 128 stone bricks, 320 RF/t: a 7x7 pyramid of four layers is built |
| Creative Engine | PASS | Turns to the machine beside it; the wrench raises the output from 40 to 1280 RF/t, with a message each time |
| Quarry | PASS | Default area in front of it, frame, drill, digging, and the blocks go into the chest on top of it |

The changes of 878cd9fd, 8a7f26b0, 8c6ef5da, 580ceb21 and 269cf0ea were not part of this and are covered by GameTest only.
