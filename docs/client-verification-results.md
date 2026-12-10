# Client verification results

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

