"""Every word the game shows. make_data.py puts them where they belong."""

NAMES = {
    "block": {
        "saguaro": "Saguaro", "juniper_log": "Juniper Log", "juniper_planks": "Juniper Planks", "juniper_stairs": "Juniper Stairs", "juniper_slab": "Juniper Slab", "juniper_fence": "Juniper Fence",
        "juniper_leaves": "Juniper Leaves", "juniper_sapling": "Juniper Sapling", "agave": "Agave", "sagebrush": "Sagebrush", "desert_marigold": "Desert Marigold", "weathered_planks": "Weathered Planks",
        "weathered_stairs": "Weathered Stairs", "weathered_slab": "Weathered Slab", "adobe": "Adobe", "adobe_stairs": "Adobe Stairs", "adobe_slab": "Adobe Slab", "painted_adobe": "Painted Adobe",
        "sun_carving": "Sun Carving", "turquoise_ore": "Turquoise Ore", "turquoise_block": "Block of Turquoise", "sun_seal": "Sun Seal", "sun_door": "Sun Door",
    },
    "item": {
        "saguaro_fruit": "Saguaro Fruit", "turquoise": "Turquoise", "gold_pan": "Gold Pan", "lasso": "Lasso", "snake_rattle": "Snake Rattle", "drifters_iron": "Drifter's Iron", "sun_disc": "Sun Disc",
        "sunstone": "Sunstone", "vulture_spawn_egg": "Vulture Spawn Egg", "rattlesnake_spawn_egg": "Rattlesnake Spawn Egg", "drifter_spawn_egg": "Drifter Spawn Egg", "tumbleweed_spawn_egg": "Tumbleweed Spawn Egg",
    },
    "entity": {"vulture": "Vulture", "rattlesnake": "Rattlesnake", "drifter": "The Drifter", "sun_warden": "Sun Warden", "tumbleweed": "Tumbleweed", "dust_devil": "Dust Devil"},
}

LANG = {f"{kind}.redreaches.{name}": text for kind, names in NAMES.items() for name, text in names.items()} | {
    "itemGroup.redreaches": "Red Reaches",
    "block.redreaches.sun_seal.quiet": "The stone is warm. Nothing stirs.",
    "block.redreaches.sun_seal.empty": "A round hollow, as wide as two hands. Something is missing from it.",
    "entity.redreaches.vulture.guides": "The vulture knows where something lies. Follow it.",
    "entity.redreaches.vulture.lost": "The vulture looks around, but it knows of nothing near here",
    "entity.redreaches.drifter.challenge": "The Drifter looks up. Watch his hand.",
    "item.redreaches.drifters_iron.empty": "It takes iron nuggets.",
    "item.redreaches.sunstone.empty": "It has gone dark. Carry it through the daylight.",
    "structure.redreaches.canyon": "Slot Canyon",
    "structure.redreaches.arch": "Rock Arch",
    "structure.redreaches.hoodoos": "Hoodoos",
    "structure.redreaches.ghost_town": "Ghost Town",
    "structure.redreaches.hollow_mesa": "Hollow Mesa",
}

ADVANCEMENTS = {
    "root": ("The Red Reaches", "Set foot in the badlands"),
    "canyon": ("Between a Rock", "Walk into a slot canyon"),
    "arch": ("Needle's Eye", "Stand under a rock arch"),
    "hoodoos": ("Stone Congregation", "Find yourself among hoodoos"),
    "ghost_town": ("Population: 0", "Ride into a ghost town"),
    "hollow_mesa": ("It Sounds Hollow", "Find what is inside the mesa"),
    "guided": ("As the Vulture Flies", "Feed a vulture rotten flesh and follow where it leads"),
    "duel": ("High Noon", "Outdraw the Drifter"),
    "sun_warden": ("What the Sun Was For", "Give the disc back, and survive the thanks"),
    "dust_devil": ("Let the Dust Settle", "See what a dust devil leaves behind"),
    "panned": ("There's Gold in Them Hills", "Wash gold out of a river"),
}
for name, (title, description) in ADVANCEMENTS.items():
    LANG[f"advancements.redreaches.{name}.title"] = title
    LANG[f"advancements.redreaches.{name}.description"] = description

# name: (title, author, pages)
BOOKS = {
    "prospector": ("Creek Notes", "E. Hollis", [
        "Eleventh day. The creek pays, if you kneel in it long enough. Scoop up sand or gravel, tip the pan, let the water have its share. What stays is yours.",
        "Found old bricks in the canyon bed, under the loose sand. A soft brush does better than a shovel. Somebody lived here before there was anybody.",
        "The buzzards here are clever. Threw one a bit of bad meat and it went up, turned twice, and flew off slow. Slow, like it wanted me to keep up.",
        "I kept up. It brought me to a flat hill, all by itself in the plain. I knocked on the rock with my pick.\n\nIt sounds hollow.",
    ]),
    "saloon": ("House Tab", "Behind the bar", [
        "Owed by the diggers, all of them: everything. Paid by the diggers since they came back from the mesa: everything, twice, in gold.",
        "They have it in the bank now, the round thing. It is as big as a dinner plate, and it is warm. The mayor lets folk hold it for a nugget.",
        "Wind has not stopped in nine days. Sand comes in under the doors. The piano has started to play when nobody sits at it. I water it like the rest.",
        "Coach came through. Nobody got off. Half the town got on.",
    ]),
    "sheriff": ("Case Book", "The Sheriff", [
        "A man walks in at dusk. No horse. He stands in the street and keeps his hat down. He does not touch those who stay out of his way.",
        "Those who walk up to him, he looks at. Then it is the hand you must watch. It goes to the iron, and you hear it click. When it clicks, you move. Sideways. Not before, or he waits for you.",
        "After the shot he has to load. That is all the time you get. Buckley had a shield up and it held.",
        "I shot him on Tuesday. We buried him past the last house, and deep.\n\nWednesday at dusk a man walks in.",
    ]),
    "vault": ("To Whoever Opens This", "The Mayor", [
        "We took it from the hollow mesa. It lay on a stone in the great hall, in front of a figure as tall as a house, and the figure sat there with its head down as if it slept.",
        "Nothing has gone right since. The tank is dry, the wind does not lie down, and the dead do not either.",
        "Somebody must bring it back and lay it on the stone. I believe the sleeper will wake. I believe he will not know the difference between who took it and who returns it.",
        "Bring a pickaxe. He is only rock. Behind him is a door that I have never seen open.\n\nForgive us, we were poor.",
    ]),
    "mural": ("Rubbing of a Painted Wall", "Unsigned", [
        "A row of small figures carries a round sun up a hill.",
        "The hill has a door. Inside sits one who is bigger than the others. They give the sun to him, and he sits down to keep it.",
        "In the last picture he sleeps. The small ones leave, and they cover their eyes.\n\nBetween his hands somebody has drawn a line to the ground, and another, and another. He struck there.",
    ]),
}
