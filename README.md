# Common Sense Crafting

A Fabric mod for **Minecraft 1.21.1** that adds the recipes vanilla is missing:

- **Block conversions generated from every loaded recipe**, so modded slabs, stairs, walls and ores work too.
- **Backports** of recipes that later Minecraft versions changed or added, copied exactly from that version's vanilla data.
- **Recipes for uncraftable items**, but only where an obvious recipe exists.
- **Uses for useless items**, including a new item, Cured Flesh.
- **Two new enchanting table options**: fill glass bottles with experience, and enchant golden apples.

Every feature and every recipe can be turned off. The mod is built to run alongside the official Cobblemon Fabric modpack. It doesn't change anything Cobblemon owns, and it steps aside whenever another mod already has a recipe for the same thing.

## Requirements

- Minecraft 1.21.1, Fabric Loader 0.16+, [Fabric API](https://modrinth.com/mod/fabric-api), Java 21.
- **Install it on both client and server.** It adds an item and an enchanting table option.
- Optional:
  - [Mod Menu](https://modrinth.com/mod/modmenu) with [Cloth Config](https://modrinth.com/mod/cloth-config) gives you a settings screen.
  - [EMI](https://modrinth.com/mod/emi) or [JEI](https://modrinth.com/mod/jei) shows the enchanting table options as recipes.

## Configuration

Everything lives in `config/commonsensecrafting.json`. It's created on first launch with every option and recipe key filled in.

- Recipe changes apply after `/reload`, or when the world is opened again.
- Enchanting table changes apply straight away.
- On a server, the server's config decides.
- With Mod Menu and Cloth Config installed, the same settings are under Mods → Common Sense Crafting → Config.

| Option | Default | What it does |
|---|---|---|
| `unlock_all_recipes` | `false` | Unlocks every recipe in the recipe book when a player joins |
| `restore_1_21_1_recipes` | `false` | Keeps the 1.21.1 lead, lodestone, copper trapdoor and bundle recipes instead of the backports |
| `yield_to_other_mods` | `true` | Drops this mod's recipe when another mod or data pack already has one for the same grid or furnace input (see [Compatibility](#compatibility)) |
| `recipes` | | One `true`/`false` per fixed recipe; the keys are listed in the tables below |
| `disabled_generated` | `[]` | Generated recipe IDs to turn off one by one; a trailing `*` matches a prefix |
| `dynamic.*` | | Generated recipes (Phase 1) |
| `enchanting.*` | | Enchanting table options (Phase 5) |
| `config_version` | | Set by the mod; used to apply changed defaults once. Don't edit |

## 1. Generated recipes

These are built at load time from the recipes that are actually loaded, the approach of [Wishful Recipes](https://modrinth.com/mod/wishful-recipes). They cover modded blocks as well as vanilla.

- A recipe is skipped if its crafting grid or furnace input is already used by another recipe.
- They're rebuilt on every `/reload`.
- With vanilla alone this makes **241 recipes**. The full list is in [docs/phase1-generated-recipes.md](docs/phase1-generated-recipes.md).
- Each one gets a recipe ID like `commonsensecrafting:generated/<kind>/<namespace>/<item>`, which you can put in `disabled_generated`.
- Each one unlocks in the recipe book when you pick up one of its ingredients.

| Recipe | Config key (`dynamic.`) | Default |
|---|---|---|
| 2 slabs → 1 block, shapeless. If 2 stacked slabs already craft something (e.g. chiseled stone bricks), it's 2 slabs **side by side** instead | `slabs_to_blocks` | on |
| Stairs → 1 block. It takes as many stairs as the stonecutter makes from one block, so nothing can be duplicated | `stairs_to_blocks` | on |
| Wall → 1 block | `walls_to_blocks` | on |
| Blasting for every smelting recipe that takes or makes a stonecutter block, at half the smelting time | `blasting_stonecutter_blocks` | on |
| Blasting for raw metal blocks → metal blocks (raw iron/copper/gold blocks, plus modded ones found the same way), at 9× the ingot XP. The time is set by `raw_metal_blocks_blasting_time` (default 900 ticks, the same as blasting the 9 raw items one by one) | `blasting_raw_metal_blocks` | on |
| Smelting for raw metal blocks, at twice the blasting time | `smelting_raw_metal_blocks` | **off** |
| Blasting for anything that smelts into glass (sand, red sand, `#minecraft:smelts_to_glass`) | `blasting_glass` | on |
| Extra blasting list, `input, output, xp`. Defaults: 16 coloured terracotta → glazed terracotta, clay ball → brick, clay → terracotta, netherrack → nether brick | `extra_blasting` / `extra_blasting_list` | on |
| Unpacking list, `input, output, count`. Defaults: clay → 4 clay balls, snow block → 4 snowballs, packed ice → 9 ice, blue ice → 9 packed ice, white wool → 4 string, honeycomb block → 4 honeycomb, quartz block → 4 quartz, glowstone → 4 dust, dripstone block → 4 pointed dripstone, bricks → 4 brick, nether bricks → 4 nether brick. Amethyst, magma and nether wart blocks are left out on purpose: they are mined in bulk without Silk Touch, so unpacking them would be cheaper than vanilla | `unpacking` / `unpacking_list` | on |
| **Metal salvage**: smelting or blasting metal gear gives back nuggets, scaled by durability. It replaces vanilla's flat 1 nugget for iron and gold tools, armour and horse armour, and adds chainmail and the crossbow. See [Metal salvage](#metal-salvage) | `metal_salvage` / `metal_salvage_percent` / `metal_salvage_list` | on, 33% |
| Any `#minecraft:stone_crafting_materials` instead of cobblestone (blackstone, cobbled deepslate) in the listed recipes. Defaults: dispenser, dropper, lever, observer, piston. These recipes are changed in place, not duplicated | `stone_crafting_materials` / `stone_crafting_materials_list` | on |

### Metal salvage

An undamaged item gives back `metal_salvage_percent` (default 33%) of the metal it was made from, rounded. A damaged item gives proportionally less, and always at least 1 nugget. Mob-dropped gear is usually badly worn, so mob farms only get a nugget or two per piece.

| Item | Metal in it | Undamaged, at 33% |
|---|---|---|
| Pickaxe, axe (iron or gold) | 3 ingots | 9 nuggets |
| Sword, hoe | 2 ingots | 6 nuggets |
| Shovel | 1 ingot | 3 nuggets |
| Helmet | 5 ingots | 15 nuggets |
| Chestplate | 8 ingots | 24 nuggets |
| Leggings | 7 ingots | 21 nuggets |
| Boots | 4 ingots | 12 nuggets |
| Horse armour (iron or gold) | 7 ingots | 21 nuggets |
| Chainmail helmet / chestplate / leggings / boots | 35 / 58 / 47 / 24 nuggets of iron (chains + nuggets) | 12 / 19 / 16 / 8 iron nuggets |
| Crossbow | 1 ingot + half a tripwire hook | 4 iron nuggets |

- `metal_salvage_list` lines are `item, nugget, nuggets of metal in the item`, so modded gear can be added.
- On 1.21.1 a furnace recipe can only output one item, so EMI, JEI and the recipe book show "1 nugget". The furnace hands out the real amount. While a furnace or blast furnace is open, hovering an item shows what it will give.
- A worn item is smelted only when the output slot has room for all of its nuggets.

## 2. Backports

These are copied exactly from that version's vanilla recipe data (pattern, ingredients, output count).

- Each one replaces the vanilla recipe under its vanilla ID, so the recipe book shows it once.
- Turning a backport off brings back the 1.21.1 recipe, if 1.21.1 has one.

| Item | From | Recipe | Config key |
|---|---|---|---|
| Bundle | 1.21.2 | String above leather → 1. Only active when the world has the **Bundle experiment** turned on, and replaces its rabbit-hide recipe | `backport.bundle` |
| Lodestone | 1.21.5 | 8 chiseled stone bricks around 1 iron ingot → 1 (was a netherite ingot) | `backport.lodestone` |
| Saddle | 1.21.6 | ` L ` / `LIL`: 3 leather, 1 iron ingot → 1 | `backport.saddle` |
| Lead | 1.21.6 | `SS ` / `SS ` / `  S`: 5 string → 2 (no slime ball) | `backport.lead` |
| Copper trapdoor | 1.21.9 | 4 copper ingots in a 2×2 → 1 (was 6 → 2) | `backport.copper_trapdoor` |
| Name tag | 26.1 | ` N` / `P `: a nugget top right, paper bottom left → 1. Any `#commonsensecrafting:metal_nuggets`: iron, gold, and copper if a mod adds it | `backport.name_tag` |

## 3. Recipes for uncraftable items

An item only gets a recipe here if there's an obvious one made from existing items. These are deliberately **not** included: nether star, wither skeleton skull, elytra, heart of the sea, echo shard, disc fragments, heavy core, reinforced deepslate, sponge, shulker shell, nautilus shell, mob heads, crying obsidian (piglins barter it often enough), enchanted golden apple (that one is at the enchanting table instead) and gravel.

| Item | Recipe | Makes | Config key |
|---|---|---|---|
| Iron / golden / diamond horse armour | `X X` / `XXX` / `X X` (vanilla's leather horse armour shape) | 1 | `uncraftable.iron_horse_armor`, `uncraftable.golden_horse_armor`, `uncraftable.diamond_horse_armor` |
| Chainmail helmet | `NCN` / `C C` (C = chain, N = iron nugget). A set costs 76% of the iron in iron armour, since it gives 80% of the protection; all-chain shapes would cost more than iron | 1 | `uncraftable.chainmail_helmet` |
| Chainmail chestplate | `C C` / `NCN` / `CNC` | 1 | `uncraftable.chainmail_chestplate` |
| Chainmail leggings | `CNC` / `N N` / `C C` | 1 | `uncraftable.chainmail_leggings` |
| Chainmail boots | `C C` / `N N` | 1 | `uncraftable.chainmail_boots` |
| Trident | `SSS` / ` I ` / ` I ` (prismarine shards, iron ingots) | 1 | `uncraftable.trident` |
| Bell | `SSS` / `WGW` (sticks, any wall, gold ingot) | 1 | `uncraftable.bell` |
| Totem of Undying | `EGE` / `GSG` / `GGG` (emerald eyes, gold ingots, an echo shard in the middle). Gold and emeralds can be farmed, so the echo shard from an ancient city is the real cost | 1 | `uncraftable.totem_of_undying` |
| Glow ink sac | ink sac + glowstone dust | 1 | `uncraftable.glow_ink_sac` |
| Cobweb | `S S` / ` S ` / `S S` (5 string) | 1 | `uncraftable.cobweb` |
| Gilded blackstone | 8 gold nuggets around blackstone | 1 | `uncraftable.gilded_blackstone` |
| Red sand | 8 sand around red dye | 8 | `uncraftable.red_sand` |
| Calcite | `DB` / `BD` (diorite, bone meal) | 2 | `uncraftable.calcite` |
| Tuff | `AC` / `CA` (andesite, cobbled deepslate) | 2 | `uncraftable.tuff` |
| Grass block | dirt + short grass | 1 | `uncraftable.grass_block` |
| Mycelium | dirt + red mushroom + brown mushroom | 1 | `uncraftable.mycelium` |
| Podzol | dirt + spruce leaves | 1 | `uncraftable.podzol` |
| Budding amethyst | 8 amethyst shards around an amethyst block. **Off by default**, because it makes amethyst infinitely renewable | 1 | `uncraftable.budding_amethyst` |

## 4. Uses for useless items

| Recipe | Details | Config key |
|---|---|---|
| Rotten flesh → **Cured Flesh** (smoker) | 0.1 XP, 100 ticks | `useless.cured_flesh_smoking` |
| Rotten flesh → Cured Flesh (campfire) | 600 ticks | `useless.cured_flesh_campfire` |
| 4 Cured Flesh in a 2×2 → 1 leather | | `useless.cured_flesh_to_leather` |
| Dead bush → 2 sticks | | `useless.dead_bush_to_sticks` |
| Any dead coral block → 3 bone meal | | `useless.dead_coral_block_to_bone_meal` |
| Any dead coral fan → 1 bone meal | | `useless.dead_coral_fan_to_bone_meal` |
| Any dead coral → 1 bone meal | | `useless.dead_coral_to_bone_meal` |

Cured Flesh is a new item (`commonsensecrafting:cured_flesh`) in the Ingredients creative tab. It isn't food.

## 5. Enchanting table

Put one of these in the enchanting table's item slot. Instead of the three enchantment offers, the table shows a single option:

| Item in slot | Option | Default cost | Config keys (`enchanting.`) |
|---|---|---|---|
| Glass bottle | **Fill with experience** → bottle o' enchanting | 1 lapis + **11 experience points**. Bookshelves don't matter | `bottle_enabled`, `bottle_xp_cost`, `bottle_lapis_cost`, `bottle_sneak_use_enabled` |
| Golden apple | **Enchant apple** → enchanted golden apple | 3 lapis + **50 levels**, and needs **15 bookshelves** | `apple_enabled`, `apple_level_cost`, `apple_lapis_cost`, `apple_bookshelves`, `apple_sneak_use_enabled` |

- **One click converts one item.** The item slot only holds one item, as in vanilla.
- The option is greyed out when you're short on lapis, XP or bookshelves, and its tooltip says what's missing.
- Creative mode skips the costs.
- **The bottle cost can't go below 11 points.** A thrown bottle o' enchanting drops 3–11 XP, so anything cheaper would be an infinite XP loop.
- The server checks everything again on every click, so it can't be exploited through desync or shift-clicking.
- With EMI or JEI installed, both options appear on an "Enchanting Table" recipe page.
- **Sneak + right-click shortcut.** Hold a glass bottle or golden apple, sneak and right-click an enchanting table to convert one without opening the table. It costs the same and needs the same bookshelves, but the lapis comes from your inventory. If something is missing, the action bar says what. It also works when another mod replaces the enchanting table screen. Turn it off with `bottle_sneak_use_enabled` / `apple_sneak_use_enabled`.

## 6. Vanilla Backport integration

These only load when [Vanilla Backport](https://modrinth.com/mod/vanillabackport) (Fabric 1.21.1) is installed. Vanilla Backport's items use `minecraft:` IDs, so its new blocks also get the [generated recipes](#1-generated-recipes) automatically.

| Recipe | Ingredients | Config key (`recipes`) |
|---|---|---|
| Egg | 1 blue egg, or 1 brown egg (shapeless), so they work in any recipe that needs a plain egg | `vanillabackport.blue_egg_to_egg`, `vanillabackport.brown_egg_to_egg` |
| Copper horse armour | 7 copper ingots, in the horse armour shape | `vanillabackport.copper_horse_armor` |
| Copper / iron / golden / diamond nautilus armour | 6 ingots or diamonds around a nautilus shell (`X X` / `XSX` / `X X`) | `vanillabackport.<material>_nautilus_armor` |

**Metal salvage** also covers Vanilla Backport's gear, in place of its flat 1 nugget: copper tools, armour and horse armour, copper, iron and gold spears, and copper, iron and golden nautilus armour. The entries are in `metal_salvage_list` and are skipped quietly when the mod isn't installed. Config files from before 1.3.0 get these entries added once.

## Compatibility

- **Other mods win clashes.** With `yield_to_other_mods` on (the default), the mod steps aside in each of these cases and logs which recipe was dropped and why:
  - **Overridden vanilla recipe:** if another mod or data pack overrides a recipe this mod backports, theirs is kept.
  - **Same crafting grid:** if another recipe could be crafted from the same grid as one of this mod's recipes, this mod's recipe is dropped. A dropped backport brings the 1.21.1 recipe back.
  - **Same furnace input:** if another recipe already cooks the same item in the same kind of furnace, this mod's recipe is dropped.
- **Generated recipes** never take a crafting grid or furnace input another recipe already uses.
- **Cobblemon:** checked against the official Cobblemon Fabric modpack 1.8.4 (77 mods). Out of 2,427 recipes there were no clashes. No other mod in the pack hooks the enchanting table. The other mods that hook recipe loading (Bookshelf, owo-lib, Fabric API) work alongside this one.
- **Vanilla Backport:** checked with 1.2.2 (Fabric 1.21.1). It backports the lead, lodestone and saddle recipes too, so this mod's copies step aside and Vanilla Backport's are used. Its recipes added from code are included in the clash checks and the generated recipes.
- **EMI and JEI** both work. When both are installed, EMI shows its own page and skips the JEI one.

## Building

```
./gradlew build                # jar in build/libs
./gradlew runDatagen           # regenerates src/main/generated (static recipes, advancements, models, lang)
./gradlew runClient            # dev client (includes EMI)
./gradlew runAuditClient       # dev: applies this mod's mixins at start-up, logs the result, quits
./gradlew runAuditServer       # dev: same on a dedicated server (type "stop" when done)
```

The fixed recipes are written by data generators in `src/main/java/.../datagen`, and their config keys are in `config/RecipeKeys.java`.

## Credits and licence

- MIT licence, © 2026 Lucalaure. See [LICENSE](LICENSE).
- The generated recipes are based on the approach of **Wishful Recipes** by MarsThePlanet (MIT). This is a re-implementation; see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
- The Cured Flesh texture is `rotten_leather.png` from **Undead Leather** by kckarnige (MPL-2.0). See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
