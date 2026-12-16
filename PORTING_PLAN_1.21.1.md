# BattleCards: port plan from 1.20.1 to 1.21.1 (Fabric)

## 1. Where the project stands

| | Now | Target |
|---|---|---|
| Minecraft | 1.20.1 | 1.21.1 |
| Mappings | Yarn 1.20.1+build.10 | Yarn 1.21.1+build.3 |
| Fabric Loader | 0.16.10 | 0.16.10 or later |
| Fabric API | 0.92.3+1.20.1 | latest 0.11x.x+1.21.1 |
| Cloth Config | 11.1.106 | 15.0.x (1.21.1 build) |
| Mod Menu | 7.2.2 | 11.0.x |
| Loom | 1.10-SNAPSHOT | 1.10 (fine) |
| Java | 17 | **21** (required since 1.20.5) |
| Data pack format | 15 | **48** |

Codebase: 133 Java files (~9.4k lines), split into `main` and `client` source sets. It has 4 mixins and 2 access-widener entries. Content is mostly data-driven through 4 custom reload listeners (cards, sleeves, booster packs, prebuilt decks). It also ships 2 external datapacks under `datapacks/`.

## 2. Breaking changes that affect this mod, by size of impact

### 2.1 Item NBT replaced by Data Components (largest change)
1.20.5 removed `ItemStack#getNbt/getOrCreateNbt/setNbt/getSubNbt/hasNbt` and `ItemStack.fromNbt/writeNbt`. Almost every gameplay system stores state on stacks:

| Current NBT key | Where | Proposed component |
|---|---|---|
| `battlecard`, `battlecard_variant` | CardManager, GeneratedCardItem, baked model | `battlecards:card` → `record CardData(Identifier id, Optional<Identifier> variant)` |
| sleeve id (`SleeveManager.ID_KEY`) | SleeveManager, GeneratedCardSleeveItem | `battlecards:sleeve_id` → `Identifier` |
| sleeve on a card | BattleCardItem.getSleeve | `battlecards:card_sleeve` → `ItemStack` (or sleeve item id) |
| booster pack id | BoosterPackManager, BoosterPackItem | `battlecards:booster_pack` → `Identifier` |
| `card_owner_uuid` | CardOwningItem, CardManaCostListener, bundle, deck | `battlecards:card_owner` → `UUID` (`Uuids.CODEC`) |
| `Items` (bundle contents) | BattlecardBundleItem, PrebuiltDeckSerializer | `battlecards:deck_contents` → `List<ItemStack>` (own component; vanilla `BUNDLE_CONTENTS` has unwanted vanilla behaviour) |
| `deck_drawpile` | BattlecardsDeckItem | `battlecards:draw_pile` → `List<ItemStack>` |
| `hotbar_storage` | BattlecardsDeckItem | `battlecards:hotbar_storage` → list of (slot, stack) |
| `mana_storage`, `hotbar_position` | BattlecardsDeckItem | `battlecards:mana_storage`, `battlecards:hotbar_position` → `Integer` |
| `display.color` (DyeableItem) | deck, color provider | vanilla `DataComponentTypes.DYED_COLOR` (`DyeableItem` is gone) |

Work:
- Create `registration/BCComponents.java` and register each `ComponentType` with a `Codec` (persistent) and a `PacketCodec` (synced to clients). The client uses the card id for names, tooltips and models, so these must be synced.
- Keep component values **immutable** (records, `List.copyOf`). Change them with `stack.set(...)` or `stack.apply(...)`, never by mutating in place. This matters most in `BattlecardsDeckItem` (19 NBT call sites), which currently mutates `NbtList`s directly.
- Add small accessor helpers (`CardData.get(stack)` and similar) and route all reads through them, so call sites stay short.
- **Existing worlds — decided: no migration.** Breaking compatibility with 1.20.1 worlds is accepted. Cards and decks from old saves will come up blank.

Files: CardManager, SleeveManager, BoosterPackManager, PrebuiltDeckSerializer, BattleCardItem, CardOwningItem, GeneratedCardItem, BoosterPackItem, GeneratedCardSleeveItem, BattlecardBundleItem, BattlecardsDeckItem, RetainCardEffect, CardManaCostListener, PapercraftBoosterRecipe, LootTableEventsListener, plus 3 baked models and BattlecardsClient on the client.

### 2.2 Status effects are `RegistryEntry<StatusEffect>`
- `BCStatusEffects`: register with `Registry.registerReference(...)` and hold `RegistryEntry<StatusEffect>` fields.
- `addAttributeModifier(attr, "uuid-string", v, ADDITION)` becomes `addAttributeModifier(EntityAttributes.GENERIC_ARMOR /*now a RegistryEntry*/, Identifier.of(MODID,"effect.armored"), v, Operation.ADD_VALUE)`.
- `hasStatusEffect`, `getStatusEffect`, `removeStatusEffect` and `new StatusEffectInstance(...)` all take entries. That affects ApplyStatus, ClearStatus, TransferStatus, StatusLevelScalar, IfStatusCondition, HungerScalarEffect, BattleCardItem (mana), CardManaCostListener, CobwebBlockMixin and LivingEntityMixin.
- JSON lookup: replace `Registries.STATUS_EFFECT.get(id)` with `Registries.STATUS_EFFECT.getEntry(id)` (returns Optional).
- `BCStatusEffect`: `applyUpdateEffect` now returns `boolean`. Check `canApplyUpdateEffect` and `onApplied` signatures in every subclass. `effectsToRemove` lists become `List<RegistryEntry<StatusEffect>>`, and `instance.getEffectType()` returns an entry (`.value()` gives the `instanceof BCStatusEffect` check).
- **HighStep:** step height is now an attribute (`GENERIC_STEP_HEIGHT`). Give HighStep a `+0.5 per level` attribute modifier and delete the `getStepHeight` mixin, which the TODO in `HighStep.java` already asks for.

### 2.3 Mixins
| Mixin | 1.21.1 status | Action |
|---|---|---|
| `CobwebBlockMixin.onEntityCollision` | still exists | only the status-effect entry change |
| `EntityMixin.baseTick` | still exists | none expected |
| `LivingEntityMixin.isUndead` | **removed** (undead is now the `#minecraft:undead` entity-type tag) | **Decided:** inject at HEAD of `LivingEntity#hasInvertedHealingAndHarm()` and return true when Undeath is active. Smite vulnerability and undead-friendly mob behaviour are wanted but low priority; they're step 12. |
| `LivingEntityMixin.getStepHeight` | step height became an attribute | delete (see 2.2) |
| `PersistentProjectileEntityMixin` (`@ModifyArg` on `setVelocity` in `tick`) | **target gone**: gravity now goes through `Entity#getGravity()/applyGravity()` | Delete the mixin. Override `getDefaultGravity()` in `CardProjectileEntity`. Also rename `BCProjectileEntity#getGravity()` (float), because it clashes with `Entity#getGravity()` (double). |

Set `compatibilityLevel` to `JAVA_21` in both mixin configs. The access widener `canHit` and `lastDamageTaken` entries should still be valid; recheck them after remapping.

### 2.4 Projectile entity
- `PersistentProjectileEntity` constructors now take `ItemStack stack, @Nullable ItemStack shotFrom`. `asItemStack()` is replaced by the abstract `getDefaultItemStack()`.
- `PersistentProjectileEntity#setPierceLevel(byte)` is now private, because vanilla piercing comes from the weapon's enchantments. The vanilla pierce logic itself is unchanged. **Done:** made it accessible through the access widener, so `ThrowCardEffect`'s `piercing` parameter works as before.
- `initDataTracker()` becomes `initDataTracker(DataTracker.Builder)` if it is overridden anywhere in the hierarchy.
- `FabricEntityTypeBuilder` is deprecated. Switch to `EntityType.Builder.<CardProjectileEntity>create(CardProjectileEntity::new, SpawnGroup.MISC).dimensions(.25f,.25f).maxTrackingRange(...).trackingTickInterval(10).build()`.
- Renderer: `CardProjectileModel.render(..., float r,g,b,a)` becomes `render(..., int color)`. `ModelTransformationMode` is unchanged in 1.21.1.

### 2.5 Items and tooltips (wide but mechanical)
- `FabricItemSettings` becomes `Item.Settings`, and `FabricBlockSettings.copyOf` becomes `AbstractBlock.Settings.copy`.
- `new Identifier(ns, path)` becomes `Identifier.of(ns, path)`, and `new Identifier(str)` becomes `Identifier.of(str)` or `tryParse`. This is project-wide.
- `getMaxUseTime(ItemStack)` becomes `getMaxUseTime(ItemStack, LivingEntity)`.
- `appendTooltip(ItemStack, World, List<Text>, TooltipContext)` becomes `appendTooltip(ItemStack, Item.TooltipContext, List<Text>, TooltipType)`.
- **`CardTooltipNester` interface:** `appendNestedTooltip(World, List<Text>, TooltipContext, int)` and `appendInlineTooltip` are implemented in **53 files**. Change the interface to `(Item.TooltipContext, List<Text>, TooltipType, int)` and update every implementer. Do it as one scripted find-and-replace, then fix any implementer that actually used `world`. It also removes the `net.minecraft.client.item.TooltipContext` import from common code, which was a latent server-side classloading risk.
- `BattlecardBundleItem.onStackClicked/onClicked` signatures are unchanged in 1.21.1. Rewrite their bodies on top of the contents component.
- `FuelRegistry.INSTANCE` still works in 1.21.1. The item-group code is unchanged.

### 2.6 Recipes
- `SpecialCraftingRecipe(Identifier, CraftingRecipeCategory)` becomes `(CraftingRecipeCategory)`.
- `matches(RecipeInputInventory, World)` becomes `matches(CraftingRecipeInput, World)`, and `craft(..., DynamicRegistryManager)` becomes `craft(CraftingRecipeInput, RegistryWrapper.WrapperLookup)`. Read slots with `input.getStackInSlot(i)`, `input.getWidth()` and `getHeight()`.
- `SpecialRecipeSerializer` constructor references change with the constructor.

### 2.7 Loot table injection (needs a redesign, not just renames)
- `LootTableEvents.MODIFY` now passes `(RegistryKey<LootTable> key, LootTable.Builder, LootTableSource[, WrapperLookup])` and **no `ResourceManager`**. The current workaround (`BoosterPackManager.INSTANCE.reload(resourceManager)` when empty) can't be kept.
- Ordering problem: in 1.21 loot tables load as reloadable registries **before** the custom `SERVER_DATA` reload listeners run. On a `/reload`, MODIFY therefore sees the previous injection data, or none on first load. Options, best first:
  1. **(Decided.)** Inject one custom `LootPoolEntry` (or custom loot function/condition) into every relevant table. It looks up `BoosterPackManager.lootTableInjections` **when loot is rolled**. Always current and survives `/reload`.
  2. Use Fabric's `LootTableEvents.MODIFY_DROPS` (check that it exists in the chosen Fabric API build) to append drops at roll time.
  3. Read the booster and prebuilt JSON directly inside a resource-manager hook that runs before registry reload. Fragile.
- `RandomChanceWithLootingLootCondition` becomes `RandomChanceWithEnchantedBonusLootCondition` (needs the looting enchantment entry from the registry lookup).
- `SetNbtLootFunction` becomes `SetComponentsLootFunction` (or no function at all if option 1 builds the stacks itself).

### 2.8 Client
- **ModelLoadingPlugin** (`BattlecardsGeneratedModelLoadingPlugin`):
  - `pluginContext.addModels(Identifier)` still works.
  - `modifyModelAfterBake` context: `context.id()` is replaced by `resourceId()` / `topLevelId()`. Match on the item's `ModelIdentifier` (`battlecards:battlecard#inventory`) or on `resourceId`.
  - Loading resources through `MinecraftClient.getInstance().getResourceManager()` inside the plugin: check it still works, or move it to `ModelLoadingPlugin.register` with a `PreparableModelLoadingPlugin` (the cleaner 1.21 way).
- **Baked models:** `BakedModelManager.getModel(Identifier)` now takes a `ModelIdentifier`. For the extra `battlecard/...` models, use Fabric's `FabricBakedModelManager#getModel(Identifier)`. Replace NBT reads with component reads. Check the `FabricBakedModel` method signatures against Fabric Renderer API v1 for 1.21.1.
- **Color provider:** read `DataComponentTypes.DYED_COLOR`. Return ARGB with full alpha (`ColorHelper.Argb.fullAlpha`), or the deck may render invisible.
- **`ModelPredicateProviderRegistry`:** still present in 1.21.1. Switch `deck_state` to check the `hotbar_storage` and `draw_pile` components.
- **`HudRenderCallback`:** `(DrawContext, float)` becomes `(DrawContext, RenderTickCounter)`.
- `EntityRendererRegistry.register` is unchanged.
- **Mod Menu / Cloth Config:** bump the versions; the API is the same.

### 2.9 Data files (`src/main/resources/data` and `datapacks/`)
- Vanilla folders were renamed to singular. Use `git mv` for each:
  - `recipes/` → `recipe/`
  - `advancements/` → `advancement/`
  - `loot_tables/` → `loot_table/`
  - `tags/items/` → `tags/item/`
- Recipe JSON: the result `"item"` key becomes `"id"`, in `deck.json`, all sleeve recipes, the brick and block recipes, and the smelting recipe (its result is now an object).
- Advancements:
  - `icon.item` becomes `icon.id`.
  - The `inventory_changed` predicate `"items": ["battlecards:deck"]` becomes `"items": "battlecards:deck"`.
  - The `use_boosterpack`, `use_sleeve` and `gain_mana` criteria need checking against the new formats.
  - **Done:** `use_sleeve` now uses a custom `battlecards:use_sleeve` criterion (optional `sleeve` and `card` item predicates), triggered when a sleeve is put on a card. `using_item` never fired because sleeve use is instant.
  - **Done:** the old fixed-stat sleeve items (`sleeve/iron`, `diamond`, `netherite`, `glowstone`, `redstone`, `gold`, `emerald`) and `SimpleCardSleeveItem` are removed. The netherite sleeve recipe takes the data-driven diamond sleeve via Fabric's `fabric:components` ingredient. Prebuilt decks name data-driven sleeve ids (e.g. `battlecards:basic_sleeves/iron`). The penny sleeve stays: it removes sleeves rather than being one.
- Loot table `blocks/cardfetti_block.json`: check the function and condition names.
- Custom folders (`battlecard`, `battlecard_booster`, `battlecard_sleeve`, `battlecard_prebuilt`) are unaffected. The rename only applies to vanilla folders.
- Card JSON referring to vanilla status effects, blocks and items by id still works. Run a quick audit for anything renamed since 1.20.1.
- `datapacks/*/pack.mcmeta`: set `pack_format` 15 → 48 (or `supported_formats`). Both packs also shared the description "Flare Superiority", a copy-paste mistake. **Done:** they now say Infernal Incursion and Terminal Curiosity.

### 2.10 Build files
- `gradle.properties`: set the versions in the table in section 1.
- `build.gradle`: set `targetJavaVersion = 21`. Remove the `exclude(group: "net.fabricmc.fabric-api")` lines if the new Cloth and Mod Menu builds resolve cleanly.
- `fabric.mod.json`:
  - Set `"minecraft": "~1.21.1"`.
  - Add `"java": ">=21"`.
  - Narrow the `fabric` dependency to `fabric-api`.
- `README.md`: update the version line.

## 3. Pre-existing issue worth fixing during the port
Card, sleeve, booster and prebuilt data are registered as **`SERVER_DATA` reload listeners only**, and there is **no networking**. On a dedicated server the client's `CardManager.GeneratedCards` (and the others) stay empty. The likely result is blank names and tooltips, default models, a broken creative tab, and wrong mana-cost display. Singleplayer works only because the integrated server shares statics with the client.

1.21's payload API (`PayloadTypeRegistry.playS2C()` + `ServerPlayNetworking`) makes a sync packet simple. Send the definitions on join and after `/reload` (`ServerLifecycleEvents.END_DATA_PACK_RELOAD`). Card effects are not `Codec`-based, so the simplest option is to send the raw JSON strings and run them through the existing serializers on the client. **Decided:** fix this as part of the port, at step 10.

**Done (step 10):** each manager implements `Networking/SyncedJsonManager`: `reload` reads the raw json files, and `apply(Map<Identifier,String>)` parses them, so the server and client share one code path. `Networking/DataSync` sends every manager's json as `battlecards:data_sync` payloads (about 64K characters each, the last one flagged) on join and after a successful `/reload`. The client (`client/Networking/ClientDataSync`) collects them and, on the last one, applies them unless it is running the integrated server (which already shares the data), then clears `ItemGroups.displayContext` so the creative tab rebuilds.

## 4. Suggested order of work
Work on a `port/1.21.1` branch. The code won't compile until steps 1–7 are done, so the order matters more than intermediate builds.

1. **Toolchain:** set up Java 21 and bump `gradle.properties`, `build.gradle`, `fabric.mod.json` and the mixin configs. Run `genSources` so the 1.21.1 sources are available to check against.
2. **Mechanical renames:** `Identifier.of`, `Item.Settings`, `AbstractBlock.Settings`, the `TooltipContext`/`TooltipType` interface change across the 53 files, and `getMaxUseTime`. Scripted where possible.
3. **Components:** add `BCComponents` and accessors, then convert managers and items in this order: CardManager → SleeveManager → BoosterPackManager → BattleCardItem/CardOwningItem → GeneratedCardItem → BoosterPackItem → sleeves → BattlecardBundleItem → BattlecardsDeckItem → PrebuiltDeckSerializer.
4. **Status effects:** registry entries, attribute modifiers, HighStep as an attribute.
5. **Mixins and projectile:** delete the step-height and gravity mixins, re-implement Undeath, update the projectile entity and entity type.
6. **Recipes.**
7. **Loot injection redesign** (2.7, option 1).
8. **Client:** model plugin, baked models, color, predicate, HUD, projectile model.
9. **Data files:** folder renames, JSON format fixes, datapack `pack_format`.
10. **Client sync** for dedicated servers (section 3).
11. **Full test pass** (section 5).
12. *(Low priority, after everything else)*
    - Undeath extras: smite vulnerability and undead-friendly mob behaviour.
    - **Done (step 12):** Undeath (`StatusEffects/Undeath`) now makes an entity count as undead:
        - It counts as `#minecraft:undead`, `#minecraft:sensitive_to_smite` and `#minecraft:wither_friends` where vanilla checks those tags against an entity: entity predicates, so Smite's bonus damage (`EntityPredicateMixin`), Wither targeting (`WitherEntityMixin`; the Wither's damage immunity to friends is deliberately left alone) and armadillos rolling up (`ArmadilloEntityMixin`).
        - It grants immunity to poison and regeneration, and clears them when applied. This is a HEAD inject on `canHaveStatusEffect`, because vanilla's own check there compares a `StatusEffectInstance` to a `RegistryEntry` and never matches in 1.21.1.
        - Hostile undead mobs (`Monster` + `#undead`) won't target it unless it attacked them, via a HEAD inject on `LivingEntity.canTarget`. A mob remembers the last entity that attacked it (`setAttacker`) for its lifetime; this isn't saved. A mob already chasing the entity drops it when Undeath is applied. Mobs called in by group revenge don't join in unless attacked themselves.
    - **Done (step 12):** `CardProjectileEntity` syncs a `DISPLAY_STACK` tracked item (card id, art variant and sleeve) that the renderer draws.
    - Card projectiles show the art of the card that threw them. Today the client builds the projectile without the card's context, so it always draws the blank card. Fix: sync the card id (and variant) to the client, e.g. as a tracked data field on `CardProjectileEntity`, and have `getDisplayStack()` use it.

## 5. Test checklist (`runClient`, plus `runServer` with a second client for multiplayer)
- [X] Game launches with no mixin or `defaultRequire` failures, and no datapack load errors in the log.
- [X] The creative tab lists every card, variant, sleeve, booster and prebuilt deck, with correct names, tooltips and models.
- [X] Each sleeve applies its modifier (damage, magnitude/duration, mana cost, mana gain) and renders on the card.
- [X] Deck: add and remove cards, dye it, activate, pause, resume and deactivate. The hotbar is stashed and restored exactly, mana is swapped, and the deck model state changes.
- [X] Cards outside a deck have doubled cost (ownership check).
- [X] Projectile cards fly with the right gravity and hit effects. Cobweb walking, Undeath, HighStep and Armored/Reinforced/Sundered/Stability all work.
- [X] Booster packs drop from mobs and chests (looting bonus included) and open into cards. Prebuilt decks appear in chests. All still true after `/reload`.
- [X] Shred and papercraft special recipes, cardfetti fuel values, compression recipes and the smelting recipe work.
- [X] Advancements trigger.
- [X] Both external datapacks load and their cards work.
- [X] Dedicated server: a client sees correct names, models and tooltips (needs section 3).
- [!] Config screen opens from Mod Menu.

## 6. Risks and open questions
- **Loot injection timing (2.7):** the biggest design change. Option 1 is recommended.
- **Exact Fabric API signatures** (ModelLoadingPlugin context, `LootTableEvents`, `FabricBakedModelManager`) change between 1.21.x patch builds. Check each against the genSources of the exact Fabric API version you pin, rather than against this document.

## 6. Issues found in the step 11 test pass
- **Fixed:** the config screen didn't open from Mod Menu. The `modmenu` entrypoint for `BCModMenuIntegration` was never declared in `fabric.mod.json`. This bug predates the port.
- **Fixed:** thrown cards could be picked up after bouncing off a mob with i-frames, duplicating the card. In 1.21, `PersistentProjectileEntity.setOwner` makes a projectile pickable when its owner is a player, and deflection calls `setOwner` again. `CardProjectileEntity` now forces `DISALLOWED` in `setOwner` and its `tryPickup` always returns false.
