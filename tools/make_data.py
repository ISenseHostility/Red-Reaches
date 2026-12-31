#!/usr/bin/env python3
"""Writes the models, texts, loot, recipes and world generation files of every version of the game.

Usage: python3 tools/make_data.py            (from anywhere)

Everything is described once, down below. The small functions at the top know how each version wants to have it written.
"""
import json
import pathlib
import shutil

from texts import BOOKS, LANG

ROOT = pathlib.Path(__file__).resolve().parent.parent
M = "redreaches"
SHARED = ROOT / f"shared/src/main/resources/assets/{M}"
LINES = {"1.20.1": 20, "1.21.1": 21, "26.x": 26}
V = 26  # the version being written right now
OUT = ROOT


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent="\t", ensure_ascii=False) + "\n")


def mc(name):
    return name if ":" in name else "minecraft:" + name


def ours(name):
    return f"{M}:{name}"


# ---- Models. All versions read the same ones: old ones pass by items/, new ones by what they have no use for.


def asset(path, value):
    write(SHARED / (path + ".json"), value)


def item_file(name, model):
    asset(f"items/{name}", {"model": {"type": "minecraft:model", "model": model}})


def flat(name, parent="minecraft:item/generated", texture=None):
    asset(f"models/item/{name}", {"parent": parent, "textures": {"layer0": texture or ours(f"item/{name}")}})
    item_file(name, ours(f"item/{name}"))


def block_item(name, model=None):
    asset(f"models/item/{name}", {"parent": model or ours(f"block/{name}")})
    item_file(name, model or ours(f"block/{name}"))


def cube(name, **textures):
    if textures:
        asset(f"models/block/{name}", {"parent": "minecraft:block/cube_column", "textures": {k: ours(f"block/{v}") for k, v in textures.items()}})
    else:
        asset(f"models/block/{name}", {"parent": "minecraft:block/cube_all", "textures": {"all": ours(f"block/{name}")}})
    asset(f"blockstates/{name}", {"variants": {"": {"model": ours(f"block/{name}")}}})
    block_item(name)


def turned(model, x=0, y=0):
    out = {"model": model}
    if x:
        out["x"] = x
    if y:
        out["y"] = y
    if x or y:
        out["uvlock"] = True
    return out


def stairs_and_slab(kind, of):
    texture = ours(f"block/{of}")
    sides = {"bottom": texture, "top": texture, "side": texture}
    for suffix, parent in {"_stairs": "stairs", "_stairs_inner": "inner_stairs", "_stairs_outer": "outer_stairs", "_slab": "slab", "_slab_top": "slab_top"}.items():
        asset(f"models/block/{kind}{suffix}", {"parent": f"minecraft:block/{parent}", "textures": sides})
    stairs = ours(f"block/{kind}_stairs")
    variants = {}
    for facing, y in {"east": 0, "south": 90, "west": 180, "north": 270}.items():
        for half, x in {"bottom": 0, "top": 180}.items():
            low = half == "bottom"
            variants[f"facing={facing},half={half},shape=straight"] = turned(stairs, x, y)
            for shape in ("inner", "outer"):
                variants[f"facing={facing},half={half},shape={shape}_right"] = turned(f"{stairs}_{shape}", x, y if low else (y + 90) % 360)
                variants[f"facing={facing},half={half},shape={shape}_left"] = turned(f"{stairs}_{shape}", x, (y + 270) % 360 if low else y)
    asset(f"blockstates/{kind}_stairs", {"variants": variants})
    asset(f"blockstates/{kind}_slab", {"variants": {
        "type=bottom": {"model": ours(f"block/{kind}_slab")}, "type=top": {"model": ours(f"block/{kind}_slab_top")}, "type=double": {"model": ours(f"block/{of}")},
    }})
    block_item(f"{kind}_stairs")
    block_item(f"{kind}_slab")


def plant(name):
    asset(f"models/block/{name}", {"parent": "minecraft:block/cross", "textures": {"cross": ours(f"block/{name}")}})
    asset(f"blockstates/{name}", {"variants": {"": {"model": ours(f"block/{name}")}}})
    flat(name, texture=ours(f"block/{name}"))


def saguaro():
    """A thick middle, and a piece of rib towards every side on which it goes on."""
    side, end, flower = ours("block/saguaro_side"), ours("block/saguaro_top"), ours("block/saguaro_flower")
    textures = {"side": side, "end": end, "particle": side}
    ribs = {"uv": [3, 3, 13, 13], "texture": "#side"}
    tip = {"uv": [3, 3, 13, 13], "texture": "#end"}
    # Leaves the game to work out the light: they stand in the open.
    asset("models/block/saguaro_core", {"textures": textures, "elements": [
        {"from": [3, 3, 3], "to": [13, 13, 13], "faces": {"up": tip, "down": tip, "north": ribs, "south": ribs, "west": ribs, "east": ribs}}]})
    asset("models/block/saguaro_arm", {"textures": textures, "elements": [
        {"from": [3, 13, 3], "to": [13, 16, 13], "faces": {f: {"uv": [3, 0, 13, 3], "texture": "#side"} for f in ("north", "south", "west", "east")}}]})
    asset("models/block/saguaro_bloom", {"ambientocclusion": False, "textures": {"flower": flower, "particle": flower}, "elements": [
        {"from": [2, 12, 8], "to": [14, 20, 8], "shade": False, "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45},
         "faces": {f: {"uv": [2, 4, 14, 12], "texture": "#flower"} for f in ("north", "south")}},
        {"from": [8, 12, 2], "to": [8, 20, 14], "shade": False, "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45},
         "faces": {f: {"uv": [2, 4, 14, 12], "texture": "#flower"} for f in ("west", "east")}}]})
    arm = ours("block/saguaro_arm")
    parts = [{"apply": {"model": ours("block/saguaro_core")}}]
    for way, turn in {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "east": {"x": 90, "y": 90}, "south": {"x": 90, "y": 180}, "west": {"x": 90, "y": 270}}.items():
        parts.append({"when": {way: "true"}, "apply": {"model": arm, **turn}})
    parts.append({"when": {"blooming": "true"}, "apply": {"model": ours("block/saguaro_bloom")}})
    asset("blockstates/saguaro", {"multipart": parts})
    asset("models/item/saguaro", {"parent": "minecraft:block/block", "textures": textures, "elements": [
        {"from": [3, 0, 3], "to": [13, 16, 13], "faces": {"up": tip, "down": tip, **{f: {"uv": [3, 0, 13, 16], "texture": "#side"} for f in ("north", "south", "west", "east")}}}]})
    item_file("saguaro", ours("item/saguaro"))


def models():
    for folder in ("blockstates", "models", "items", "lang"):
        shutil.rmtree(SHARED / folder, ignore_errors=True)
    for name in ("adobe", "painted_adobe", "sun_carving", "turquoise_ore", "turquoise_block", "juniper_planks", "juniper_leaves", "weathered_planks", "sun_door"):
        cube(name)
    stairs_and_slab("adobe", "adobe")
    stairs_and_slab("juniper", "juniper_planks")
    stairs_and_slab("weathered", "weathered_planks")

    log = {"end": ours("block/juniper_log_top"), "side": ours("block/juniper_log")}
    asset("models/block/juniper_log", {"parent": "minecraft:block/cube_column", "textures": log})
    asset("models/block/juniper_log_horizontal", {"parent": "minecraft:block/cube_column_horizontal", "textures": log})
    lying = ours("block/juniper_log_horizontal")
    asset("blockstates/juniper_log", {"variants": {"axis=x": {"model": lying, "x": 90, "y": 90}, "axis=y": {"model": ours("block/juniper_log")}, "axis=z": {"model": lying, "x": 90}}})
    block_item("juniper_log")

    wood = {"texture": ours("block/juniper_planks")}
    for part in ("post", "side", "inventory"):
        asset(f"models/block/juniper_fence_{part}", {"parent": f"minecraft:block/fence_{part}", "textures": wood})
    asset("blockstates/juniper_fence", {"multipart": [{"apply": {"model": ours("block/juniper_fence_post")}}] + [
        {"when": {way: "true"}, "apply": turned(ours("block/juniper_fence_side"), 0, y) | {"uvlock": True}} for way, y in {"north": 0, "east": 90, "south": 180, "west": 270}.items()]})
    block_item("juniper_fence", ours("block/juniper_fence_inventory"))

    for name in ("juniper_sapling", "agave", "sagebrush", "desert_marigold"):
        plant(name)
    saguaro()

    top, side = ours("block/sun_seal_top"), ours("block/sun_seal_side")
    around = ("north", "south", "west", "east")
    asset("models/block/sun_seal", {"parent": "minecraft:block/block", "textures": {"top": top, "side": side, "particle": side}, "elements": [
        {"from": [1, 0, 1], "to": [15, 2, 15], "faces": {"up": {"uv": [1, 1, 15, 15], "texture": "#side"}, "down": {"uv": [1, 1, 15, 15], "texture": "#side", "cullface": "down"}} | {f: {"uv": [1, 14, 15, 16], "texture": "#side"} for f in around}},
        {"from": [3, 2, 3], "to": [13, 7, 13], "faces": {f: {"uv": [3, 9, 13, 14], "texture": "#side"} for f in around}},
        {"from": [1, 7, 1], "to": [15, 10, 15], "faces": {"up": {"uv": [1, 1, 15, 15], "texture": "#top"}, "down": {"uv": [1, 1, 15, 15], "texture": "#side"}} | {f: {"uv": [1, 6, 15, 9], "texture": "#side"} for f in around}},
    ]})
    asset("blockstates/sun_seal", {"variants": {"": {"model": ours("block/sun_seal")}}})
    block_item("sun_seal")

    for name in ("saguaro_fruit", "turquoise", "gold_pan", "sun_disc", "sunstone", "snake_rattle", "vulture_spawn_egg", "rattlesnake_spawn_egg", "drifter_spawn_egg", "tumbleweed_spawn_egg"):
        flat(name)
    for name in ("lasso", "drifters_iron"):
        flat(name, "minecraft:item/handheld")

    texts = dict(LANG)
    for book, (_, _, pages) in BOOKS.items():
        texts |= {f"book.{M}.{book}.{i}": page for i, page in enumerate(pages, 1)}
    asset("lang/en_us", texts)


# ---- Loot


def when(kind, **rest):
    return {("type" if V == 26 else "condition"): mc(kind), **rest}


def does(kind, **rest):
    return {("type" if V == 26 else "function"): mc(kind), **rest}


def between(lo, hi):
    return {"type": "minecraft:uniform", "min": lo, "max": hi}


def conditions(node, terms):
    if terms:
        node |= {"condition": terms[0] if len(terms) == 1 else when("all_of", terms=terms)} if V == 26 else {"conditions": terms}
    return node


def functions(node, steps):
    if steps:
        node |= {"modifier" if V == 26 else "functions": steps}
    return node


def silk():
    if V == 26:
        return "minecraft:tool/can_silk_touch"
    if V == 21:
        return when("match_tool", predicate={"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}})
    return when("match_tool", predicate={"enchantments": [{"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]})


def shears():
    if V == 26:
        return "minecraft:tool/can_shear"
    return when("match_tool", predicate={"items": "minecraft:shears" if V == 21 else ["minecraft:shears"]})


def luck(*chances):
    return when("table_bonus", enchantment="minecraft:fortune", chances=list(chances))


def item(name, lo=1, hi=None, weight=1, terms=(), steps=()):
    node = {"type": "minecraft:item", "name": mc(name)}
    if weight != 1:
        node["weight"] = weight
    count = [does("set_count", count=lo if hi is None or hi == lo else between(lo, hi))] if (lo, hi) not in ((1, None), (1, 1)) else []
    return functions(conditions(node, list(terms)), count + list(steps))


def nothing(weight):
    return {"type": "minecraft:empty", "weight": weight}


def worn(lo, hi):
    return does("set_damage", damage=between(lo, hi))


def enchanted():
    return does("enchant_randomly", **({} if V == 20 else {"options": "#minecraft:on_random_loot"}))


def book(name, weight=1):
    title, author, pages = BOOKS[name]
    pages = [{"translate": f"book.{M}.{name}.{i}"} for i in range(1, len(pages) + 1)]
    called = {"text": title, "italic": False}
    flat_text = lambda value: json.dumps(value, separators=(",", ":"))
    if V == 26:
        step = does("set_components", components={"minecraft:custom_name": called, "minecraft:written_book_content": {"title": title, "author": author, "generation": 3, "pages": pages}})
    elif V == 21:
        step = does("set_components", components={"minecraft:custom_name": flat_text(called), "minecraft:written_book_content": {"title": title, "author": author, "generation": 3, "pages": [flat_text(p) for p in pages]}})
    else:
        step = does("set_nbt", tag=json.dumps({"title": title, "author": author, "generation": 3, "pages": [flat_text(p) for p in pages], "display": {"Name": flat_text(called)}}, ensure_ascii=False))
    return item("written_book", weight=weight, steps=[step])


def pool(*entries, rolls=1, terms=()):
    return conditions({"rolls": rolls if isinstance(rolls, (int, float)) else between(*rolls), "entries": list(entries)}, list(terms))


def loot(path, kind, *pools):
    folder = "loot_tables" if V == 20 else "loot_table"
    value = {"type": mc(kind)}
    if pools:
        value["pools"] = list(pools)
    if kind != "archaeology":
        value["random_sequence"] = ours(path)
    write(OUT / f"data/{M}/{folder}/{path}.json", value)


def any_of(*terms):
    return when("any_of", terms=list(terms))


def block_loot():
    for name in ("adobe", "adobe_stairs", "painted_adobe", "sun_carving", "turquoise_block", "juniper_log", "juniper_planks", "juniper_stairs", "juniper_fence", "juniper_sapling",
                 "weathered_planks", "weathered_stairs", "agave", "desert_marigold"):
        loot(f"blocks/{name}", "block", pool(item(ours(name)), terms=[when("survives_explosion")]))
    for name in ("adobe_slab", "juniper_slab", "weathered_slab"):
        double = when("match_block", blocks=ours(name), state={"type": "double"}) if V == 26 else when("block_state_property", block=ours(name), properties={"type": "double"})
        loot(f"blocks/{name}", "block", pool(item(ours(name), steps=[conditions(does("set_count", count=2), [double]), does("explosion_decay")])))

    alternatives = lambda *children: {"type": "minecraft:alternatives", "children": list(children)}
    gently = any_of(shears(), silk())
    loot("blocks/juniper_leaves", "block",
         pool(alternatives(item(ours("juniper_leaves"), terms=[gently]), item(ours("juniper_sapling"), terms=[when("survives_explosion"), luck(0.05, 0.0625, 0.083333336, 0.1)]))),
         pool(item("stick", 1, 2, terms=[luck(0.02, 0.022222223, 0.025, 0.033333335, 0.1)], steps=[does("explosion_decay")]), terms=[when("inverted", term=any_of(shears(), silk()))]))
    loot("blocks/sagebrush", "block", pool(alternatives(item(ours("sagebrush"), terms=[any_of(shears(), silk())]), item("stick", 0, 2, steps=[does("explosion_decay")]))))
    loot("blocks/turquoise_ore", "block", pool(alternatives(
        item(ours("turquoise_ore"), terms=[silk()]),
        item(ours("turquoise"), 1, 3, steps=[does("apply_bonus", enchantment="minecraft:fortune", formula="minecraft:ore_drops"), does("explosion_decay")]))))
    blooming = when("match_block", blocks=ours("saguaro"), state={"blooming": "true"}) if V == 26 else when("block_state_property", block=ours("saguaro"), properties={"blooming": "true"})
    loot("blocks/saguaro", "block", pool(item(ours("saguaro")), terms=[when("survives_explosion")]), pool(item(ours("saguaro_fruit"), 1, 3, steps=[does("explosion_decay")]), terms=[blooming]))
    # These two cannot be broken.
    loot("blocks/sun_seal", "block")
    loot("blocks/sun_door", "block")


def more():
    count = between(0, 1)
    return does("looting_enchant", count=count) if V == 20 else does("enchanted_count_increase", count=count, enchantment="minecraft:looting")


def by_chance(chance, bonus):
    if V == 20:
        return [when("killed_by_player"), when("random_chance_with_looting", chance=chance, looting_multiplier=bonus)]
    return [when("killed_by_player"), when("random_chance_with_enchanted_bonus", unenchanted_chance=chance, enchantment="minecraft:looting",
                                           enchanted_chance={"type": "minecraft:linear", "base": round(chance + bonus, 4), "per_level_above_first": bonus})]


def creature_loot():
    loot("entities/vulture", "entity", pool(item("feather", 0, 2, steps=[more()])), pool(item("bone", 0, 1, steps=[more()])))
    loot("entities/rattlesnake", "entity", pool(item(ours("snake_rattle")), terms=by_chance(0.4, 0.1)), pool(item("rabbit_hide", 0, 1, steps=[more()])))
    loot("entities/drifter", "entity", pool(item("gold_nugget", 3, 9, steps=[more()])), pool(item("bone", 0, 2, steps=[more()])), pool(item("iron_nugget", 2, 6)),
         pool(item(ours("drifters_iron"), steps=[worn(0.35, 0.8)]), terms=by_chance(0.3, 0.1)))
    loot("entities/sun_warden", "entity", pool(item(ours("turquoise"), 5, 10, steps=[more()])), pool(item("gold_ingot", 4, 8, steps=[more()])), pool(item(ours("sun_carving"), 1, 2)))
    loot("entities/tumbleweed", "entity", pool(item("stick", 0, 2)), pool(
        nothing(30), item("string", weight=8), item("wheat_seeds", 1, 3, weight=8), item("gold_nugget", weight=5), item("feather", weight=5), item("paper", weight=3), item("emerald")))
    loot("entities/dust_devil", "entity")


def chests():
    turquoise = ours("turquoise")
    food = [item("bread", 1, 3, 6), item("beetroot_soup", weight=2), item("cooked_beef", 1, 2, 3), item("dried_kelp", 2, 6, 3), item(ours("saguaro_fruit"), 1, 4, 6)]
    tools = [item("iron_pickaxe", weight=4, steps=[worn(0.2, 0.8)]), item("iron_shovel", weight=4, steps=[worn(0.2, 0.8)]), item("lantern", 1, 2, 4), item("compass", weight=3),
             item("torch", 3, 10, 8), item("rail", 4, 12, 5), item("bucket", weight=3)]
    pay = [item("gold_nugget", 2, 9, 12), item("raw_gold", 1, 4, 7), item("iron_nugget", 3, 10, 6), item("coal", 2, 7, 6), item("emerald", 1, 2, 2)]

    loot("chests/prospector_camp", "chest", pool(*tools, *pay, rolls=(3, 5)), pool(*food, rolls=(1, 3)), pool(item(ours("gold_pan"), weight=3), nothing(2)), pool(book("prospector", 3), nothing(1)))
    loot("chests/prospector_barrel", "chest", pool(*food, item("gravel", 2, 6, 3), item("stick", 1, 4, 3), rolls=(2, 4)), pool(*pay, rolls=(1, 2)))

    loot("chests/ghost_town_common", "chest", pool(
        *food, item("leather", 1, 3, 4), item("string", 1, 4, 5), item("paper", 1, 5, 4), item("candle", 1, 3, 3), item("wheat", 2, 6, 5), item("gunpowder", 1, 3, 4), item("gold_nugget", 1, 5, 7),
        item("glass_bottle", 1, 3, 4), item("iron_nugget", 2, 8, 5), rolls=(3, 6)))
    loot("chests/ghost_town_scraps", "chest", pool(
        item("stick", 1, 4, 5), item("string", 1, 2, 4), item("paper", 1, 3, 4), item("glass_bottle", 1, 2, 4), item("dried_kelp", 1, 4, 4), item("beetroot_seeds", 1, 4, 4), item("iron_nugget", 1, 4, 3),
        item("gunpowder", weight=2), item("gold_nugget", weight=1), nothing(24), rolls=(1, 3)))
    loot("chests/ghost_town_saloon", "chest", pool(
        item("glass_bottle", 1, 4, 6), item("honey_bottle", 1, 2, 4), item("paper", 2, 8, 6), item("gold_nugget", 4, 14, 9), item("emerald", 1, 3, 4), item("name_tag", weight=2),
        item("music_disc_13", weight=1), item("golden_carrot", 1, 3, 3), item("clock", weight=2), rolls=(3, 5)), pool(book("saloon", 4), nothing(1)))
    loot("chests/ghost_town_sheriff", "chest", pool(
        item("iron_nugget", 6, 16, 8), item("gunpowder", 2, 6, 6), item("chain" if V < 26 else "iron_chain", 1, 4, 5), item("iron_ingot", 1, 5, 6), item("leather_boots", weight=2, steps=[enchanted()]),
        item("iron_sword", weight=3, steps=[enchanted()]), item("spyglass", weight=2), item(ours("lasso"), weight=4), rolls=(3, 5)), pool(book("sheriff")),
        pool(item(ours("drifters_iron"), steps=[worn(0.1, 0.4)]), nothing(9)))
    loot("chests/ghost_town_stable", "chest", pool(
        item("saddle", weight=5), item("lead", 1, 2, 5), item(ours("lasso"), weight=5), item("iron_horse_armor", weight=3), item("golden_horse_armor", weight=2), item("diamond_horse_armor"),
        item("wheat", 3, 9, 7), item("apple", 1, 5, 6), item("golden_apple", weight=1), rolls=(3, 5)))
    # The sun disc lies in every vault: it is what the town was built on, and what it died of.
    loot("chests/ghost_town_vault", "chest", pool(item(ours("sun_disc"))), pool(book("vault")), pool(
        item("gold_ingot", 2, 8, 10), item("gold_nugget", 6, 20, 8), item("raw_gold_block", weight=2), item("emerald", 2, 6, 5), item("diamond", 1, 2, 2), item(turquoise, 2, 6, 6), rolls=(4, 6)))

    loot("chests/cliff_dwelling", "chest", pool(
        item(turquoise, 1, 5, 9), item("clay_ball", 2, 8, 6), item("brick", 1, 5, 5), item("feather", 1, 4, 5), item("wheat_seeds", 2, 6, 5), item("pumpkin_seeds", 1, 4, 4), item(ours("saguaro_fruit"), 1, 5, 6),
        item("red_dye", 1, 4, 3), item("flower_pot", weight=3), item("gold_nugget", 1, 6, 4), item("prize_pottery_sherd"), item("arms_up_pottery_sherd"), rolls=(3, 6)), pool(book("mural"), nothing(2)))
    loot("chests/reliquary", "chest", pool(item(ours("sunstone"))), pool(item(turquoise, 6, 14)), pool(
        item("gold_block", 1, 3, 6), item("diamond", 2, 5, 5), item("golden_apple", 1, 2, 5), item("enchanted_golden_apple"), item("totem_of_undying"), item("emerald_block", weight=2), rolls=(3, 4)),
        pool(item("book", steps=[enchanted()]), rolls=2))

    loot("archaeology/slot_canyon", "archaeology", pool(
        item(turquoise, weight=4), item("gold_nugget", weight=4), item("bone", weight=3), item("iron_nugget", weight=3), item("arrow", weight=2), item("brick", weight=2), item("prize_pottery_sherd", weight=2),
        item("arms_up_pottery_sherd"), item("skull_pottery_sherd"), item("miner_pottery_sherd"), item("lead"), item("diamond")))
    loot("archaeology/dust_devil", "archaeology", pool(
        item("gold_nugget", weight=5), item(turquoise, weight=4), item("bone", weight=4), item("stick", weight=3), item("dead_bush", weight=2), item("feather", weight=2), item("iron_nugget", weight=3),
        item("paper", weight=1), item("emerald"), item("burn_pottery_sherd"), item("howl_pottery_sherd")))
    loot("gameplay/gold_pan", "chest", pool(
        nothing(38), item("gold_nugget", 1, 3, 26), item("iron_nugget", 1, 3, 10), item("clay_ball", 1, 2, 8), item("flint", weight=6), item(turquoise, weight=5), item("raw_gold", weight=4), item("emerald", weight=2), item("diamond")))


# ---- Recipes, each with the small advancement that puts it into the recipe book


def ingredient(name):
    if V == 26:
        return name
    return {"tag": name[1:]} if name.startswith("#") else {"item": name}


def recipe(name, value, needs, folder="misc"):
    if V == 26 and value.get("category") == "misc":
        del value["category"]
    write(OUT / f"data/{M}/{'recipes' if V == 20 else 'recipe'}/{name}.json", value)
    if V == 20:
        has = {"tag": needs[1:]} if needs.startswith("#") else {"items": [needs]}
    else:
        has = {"items": needs}
    write(OUT / f"data/{M}/{'advancements' if V == 20 else 'advancement'}/recipes/{folder}/{name}.json", {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_it": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [has]}},
            "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipes" if V == 26 else "recipe": ours(name)}},
        },
        "requirements": [["has_the_recipe", "has_it"]],
        "rewards": {"recipes": [ours(name)]},
    })


def result(name, count=1):
    out = {"item" if V == 20 else "id": mc(name)}
    return out | {"count": count} if count != 1 else out


def shaped(name, pattern, key, makes=None, count=1, category="misc", group=None):
    key = {k: v if v.startswith("#") else mc(v) for k, v in key.items()}
    value = {"type": "minecraft:crafting_shaped", "category": category} | ({"group": group} if group else {})
    recipe(name, value | {"key": {k: ingredient(v) for k, v in key.items()}, "pattern": pattern, "result": result(makes or ours(name), count)}, next(iter(key.values())))


def shapeless(name, ingredients, makes=None, count=1, category="misc", group=None):
    ingredients = [i if i.startswith("#") else mc(i) for i in ingredients]
    value = {"type": "minecraft:crafting_shapeless", "category": category} | ({"group": group} if group else {})
    recipe(name, value | {"ingredients": [ingredient(i) for i in ingredients], "result": result(makes or ours(name), count)}, ingredients[0])


def cooked(name, kind, from_, makes, experience, time, category="misc"):
    recipe(name, {"type": f"minecraft:{kind}", "category": category, "cookingtime": time, "experience": experience, "ingredient": ingredient(mc(from_)), "result": mc(makes) if V == 20 else {"id": mc(makes)}}, mc(from_))


def cut(name, from_, makes, count=1):
    value = {"type": "minecraft:stonecutting", "ingredient": ingredient(from_)}
    recipe(name, value | ({"result": makes, "count": count} if V == 20 else {"result": {"id": makes, "count": count}}), from_)


def recipes():
    logs = "#" + ours("juniper_logs")
    shapeless("juniper_planks", [logs], count=4, category="building", group="planks")
    shapeless("weathered_planks", ["#minecraft:planks"] * 4 + ["red_sand"], count=4, category="building")
    for kind, of in {"adobe": "adobe", "juniper": "juniper_planks", "weathered": "weathered_planks"}.items():
        group = None if kind == "adobe" else "wooden_"
        shaped(f"{kind}_stairs", ["#  ", "## ", "###"], {"#": ours(of)}, count=4, category="building", group=group and group + "stairs")
        shaped(f"{kind}_slab", ["###"], {"#": ours(of)}, count=6, category="building", group=group and group + "slab")
    shaped("juniper_fence", ["W#W", "W#W"], {"W": ours("juniper_planks"), "#": "stick"}, count=3, category="misc", group="wooden_fence")
    shapeless("adobe", ["red_sand", "red_sand", "clay_ball", "wheat"], count=4, category="building")
    shaped("painted_adobe", ["###", "#T#", "###"], {"#": ours("adobe"), "T": ours("turquoise")}, count=8, category="building")
    shaped("sun_carving", ["#", "#"], {"#": ours("adobe_slab")}, category="building")
    cut("adobe_stairs_from_stonecutting", ours("adobe"), ours("adobe_stairs"))
    cut("adobe_slab_from_stonecutting", ours("adobe"), ours("adobe_slab"), 2)
    cut("sun_carving_from_stonecutting", ours("adobe"), ours("sun_carving"))

    shaped("turquoise_block", ["###", "###", "###"], {"#": ours("turquoise")}, category="building")
    shapeless("turquoise", [ours("turquoise_block")], count=9)
    shapeless("cyan_dye_from_turquoise", [ours("turquoise")], "cyan_dye", 2, group="cyan_dye")
    shapeless("yellow_dye_from_desert_marigold", [ours("desert_marigold")], "yellow_dye", group="yellow_dye")
    shapeless("red_dye_from_saguaro_fruit", [ours("saguaro_fruit")], "red_dye", group="red_dye")
    shapeless("string_from_agave", [ours("agave")], "string", 2)
    cooked("green_dye_from_saguaro", "smelting", ours("saguaro"), "green_dye", 0.7, 200)
    cooked("turquoise_from_smelting", "smelting", ours("turquoise_ore"), ours("turquoise"), 0.4, 200)
    cooked("turquoise_from_blasting", "blasting", ours("turquoise_ore"), ours("turquoise"), 0.4, 100)

    shaped("gold_pan", ["NBN", "NNN"], {"N": "iron_nugget", "B": "bowl"}, category="equipment")
    shaped("lasso", [" SS", " LS", "S  "], {"S": "string", "L": "leather"}, category="equipment")


# ---- Advancements. The code hands them out, see Game.award.


def advancement(name, parent, icon, frame="task", hidden=False):
    icon = mc(icon)
    show = {
        "icon": {"item": icon} if V == 20 else {"id": icon},
        "title": {"translate": f"advancements.{M}.{name}.title"},
        "description": {"translate": f"advancements.{M}.{name}.description"},
        "frame": frame,
    }
    if hidden:
        show["hidden"] = True
    if parent is None:
        show |= {"background": ours("block/adobe") if V == 26 else ours("textures/block/adobe.png"), "announce_to_chat": False}
    write(OUT / f"data/{M}/{'advancements' if V == 20 else 'advancement'}/reaches/{name}.json",
          ({} if parent is None else {"parent": ours(f"reaches/{parent}")}) | {"display": show, "criteria": {"done": {"trigger": "minecraft:impossible"}}, "requirements": [["done"]]})


def advancements():
    advancement("root", None, ours("saguaro"))
    advancement("arch", "root", "red_sandstone")
    advancement("hoodoos", "arch", "orange_terracotta")
    advancement("canyon", "root", "campfire")
    advancement("panned", "canyon", ours("gold_pan"))
    advancement("dust_devil", "root", "brush")
    advancement("ghost_town", "root", ours("weathered_planks"))
    advancement("duel", "ghost_town", ours("drifters_iron"), "goal")
    advancement("guided", "root", "feather")
    advancement("hollow_mesa", "guided", ours("sun_carving"))
    advancement("sun_warden", "hollow_mesa", ours("sun_disc"), "challenge")


# ---- Tags


def tag(kind, path, *values, space="minecraft"):
    if V == 20:
        kind = {"block": "blocks", "item": "items", "entity_type": "entity_types"}.get(kind, kind)
    write(OUT / f"data/{space}/tags/{kind}/{path}.json", {"values": [v if v[0] == "#" else ours(v) for v in values]})


def tags():
    def both(path, *values, **rest):
        tag("block", path, *values, **rest)
        tag("item", path, *values, **rest)

    both("juniper_logs", "juniper_log", space=M)
    both("logs_that_burn", "#" + ours("juniper_logs"))
    tag("block", "overworld_natural_logs", "juniper_log")
    both("planks", "juniper_planks", "weathered_planks")
    both("leaves", "juniper_leaves")
    both("saplings", "juniper_sapling")
    both("wooden_stairs", "juniper_stairs", "weathered_stairs")
    both("wooden_slabs", "juniper_slab", "weathered_slab")
    both("wooden_fences", "juniper_fence")
    both("stairs", "adobe_stairs")
    both("slabs", "adobe_slab")
    both("small_flowers", "desert_marigold")
    tag("block", "mineable/axe", "saguaro")
    tag("block", "mineable/hoe", "juniper_leaves")
    tag("block", "mineable/pickaxe", "adobe", "adobe_stairs", "adobe_slab", "painted_adobe", "sun_carving", "turquoise_ore", "turquoise_block")
    tag("block", "needs_stone_tool", "turquoise_ore", "turquoise_block")
    tag("block", "sword_efficient", "agave", "sagebrush", "juniper_leaves", "juniper_sapling")
    tag("block", "dragon_immune", "sun_seal", "sun_door")
    tag("block", "wither_immune", "sun_seal", "sun_door")
    if V > 20:
        tag("item", "enchantable/durability", "gold_pan", "lasso", "drifters_iron", "snake_rattle")
    tag("entity_type", "fall_damage_immune", "vulture", "tumbleweed", "dust_devil", "sun_warden")
    for space in ("c",) if V > 20 else ("c", "forge"):
        gems, ores, stores = "gems/turquoise", "ores/turquoise", "storage_blocks/turquoise"
        if V == 20 and space == "c":
            gems, ores, stores = "turquoise", "turquoise_ores", "turquoise_blocks"
        else:
            tag("item", "gems", "#" + space + ":gems/turquoise", space=space)
            both("ores", "#" + space + ":ores/turquoise", space=space)
            both("storage_blocks", "#" + space + ":storage_blocks/turquoise", space=space)
        tag("item", gems, "turquoise", space=space)
        both(ores, "turquoise_ore", space=space)
        both(stores, "turquoise_block", space=space)
    tag("worldgen/biome", "reaches", "#minecraft:is_badlands", space=M)
    write(OUT / f"data/{M}/tags/worldgen/biome/wooded.json", {"values": ["minecraft:wooded_badlands"]})


# ---- The land


def feature(name, kind, **config):
    if V == 26:
        write(OUT / f"data/{M}/worldgen/feature/{name}.json", {"type": kind, **config})
    else:
        write(OUT / f"data/{M}/worldgen/configured_feature/{name}.json", {"type": kind, "config": config})


def number(lo, hi):
    if V > 20:
        return {"type": "minecraft:uniform", "min_inclusive": lo, "max_inclusive": hi}
    return {"type": "minecraft:uniform", "value": {"min_inclusive": lo, "max_inclusive": hi}}


def placed(name, of, *steps):
    write(OUT / f"data/{M}/worldgen/placed_feature/{name}.json", {"feature": ours(of), "placement": [{"type": mc(s[0]), **s[1]} for s in steps]})


def surface():
    return [("in_square", {}), ("heightmap", {"heightmap": "WORLD_SURFACE_WG"}), ("biome", {})]


def scattered(times, wide):
    far, up = number(-wide, wide), number(-2, 2)
    offset = ("offset", {"x": far, "y": up, "z": far}) if V == 26 else ("random_offset", {"xz_spread": far, "y_spread": up})
    return [("count", {"count": times}), offset, ("block_predicate_filter", {"predicate": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}})]


def land():
    feature("saguaro", ours("saguaro"))
    feature("juniper", ours("juniper"))
    for name in ("sagebrush", "agave", "desert_marigold"):
        feature(name, "minecraft:simple_block", to_place={"id": ours(name)} if V == 26 else {"type": "minecraft:simple_state_provider", "state": {"Name": ours(name)}})
    feature("turquoise_ore", "minecraft:ore", size=5, discard_chance_on_air_exposure=0.0, targets=[
        {"state": ours("turquoise_ore") if V == 26 else {"Name": ours("turquoise_ore")}, "target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:terracotta"}}])

    placed("saguaro", "saguaro", ("count", {"count": 1}), *surface())
    placed("juniper", "juniper", ("rarity_filter", {"chance": 4}), *surface())
    placed("juniper_grove", "juniper", ("count", {"count": 1}), *surface())
    placed("sagebrush", "sagebrush", ("count", {"count": 2}), *surface(), *scattered(9, 6))
    placed("agave", "agave", ("rarity_filter", {"chance": 3}), *surface(), *scattered(5, 5))
    placed("desert_marigold", "desert_marigold", ("rarity_filter", {"chance": 5}), *surface(), *scattered(14, 5))
    placed("turquoise_ore", "turquoise_ore", ("count", {"count": 7}), ("in_square", {}),
           ("height_range", {"height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": 50}, "max_inclusive": {"absolute": 130}}}), ("biome", {}))

    # Fabric is told the same in RedReachesFabric.
    reaches, wooded = "#" + ours("reaches"), "#" + ours("wooded")
    grows = {
        "ores": (reaches, "underground_ores", ["turquoise_ore"]),
        "plants": (reaches, "vegetal_decoration", ["saguaro", "juniper", "sagebrush", "agave", "desert_marigold"]),
        "junipers": (wooded, "vegetal_decoration", ["juniper_grove"]),
    }
    for loader in ("forge",) if V == 20 else ("forge", "neoforge"):
        for name, (biomes, step, features) in grows.items():
            write(OUT / f"data/{M}/{loader}/biome_modifier/{name}.json", {"type": f"{loader}:add_features", "biomes": biomes, "features": [ours(f) for f in features], "step": step})

    # The land is shaped before mines and ruins are put into it.
    for name, step in {"canyon": "raw_generation", "arch": "raw_generation", "hoodoos": "raw_generation", "ghost_town": "surface_structures", "hollow_mesa": "surface_structures"}.items():
        write(OUT / f"data/{M}/worldgen/structure/{name}.json", {"type": ours("site"), "site": name, "biomes": reaches, "spawn_overrides": {}, "step": step})

    def sites(name, spacing, separation, salt, weights, **rest):
        write(OUT / f"data/{M}/worldgen/structure_set/{name}.json", {
            "placement": {"type": "minecraft:random_spread", "salt": salt, "spacing": spacing, "separation": separation, **rest},
            "structures": [{"structure": ours(site), "weight": weight} for site, weight in weights.items()]})

    sites("landmarks", 20, 11, 1849051220, {"canyon": 2, "ghost_town": 4, "hollow_mesa": 4}, exclusion_zone={"other_set": "minecraft:ruined_portals", "chunk_count": 8})
    sites("rocks", 9, 4, 730118204, {"arch": 1, "hoodoos": 1}, exclusion_zone={"other_set": ours("landmarks"), "chunk_count": 6})


def main():
    global V, OUT
    models()
    for line, V in LINES.items():
        OUT = ROOT / line / "common/src/main/resources"
        shutil.rmtree(OUT / "data", ignore_errors=True)
        for part in (block_loot, creature_loot, chests, recipes, advancements, tags, land):
            part()
        print(line, sum(1 for _ in (OUT / "data").rglob("*.json")), "files")
    print("shared", sum(1 for _ in SHARED.rglob("*.json")), "files")


main()
