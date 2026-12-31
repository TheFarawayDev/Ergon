"""Generates Ergon's models, textures, recipes, tags, loot tables, advancements, core patterns and English text.

    python tools/generate.py

Shared files go to src/main/resources; files whose format or folder differs between Minecraft versions go to
versions/<version>/src/main/resources. Everything written here is overwritten on the next run, so edit this script.
"""
import json
import os
import shutil

import textures
from patterns import PATTERNS, pattern_json

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
VERSIONS = {'1.18.2': 11802, '1.19.2': 11902, '1.20.1': 12001, '1.21.1': 12101}
PACK_FORMAT = {'1.18.2': 8, '1.19.2': 9, '1.20.1': 15, '1.21.1': 34}
TIERS = ['pelos', 'chalkos', 'sideros', 'chrysos', 'adamas']
SHARED = os.path.join(ROOT, 'src/main/resources')
MACHINES = [f'{t}_fabricator' for t in TIERS] + [f'{t}_dynamo' for t in TIERS] + ['synthesis_chamber', 'eidos_scanner', 'collector', 'core_condenser', 'core_reactor', 'compactor']
STATS = {'speed': 'Speed', 'output': 'Output', 'efficiency': 'Efficiency', 'luck': 'Luck', 'potency': 'Potency', 'stability': 'Stability'}
BLOCKS = [f'{t}_casing' for t in TIERS] + MACHINES
ITEMS = [f'{t}_plate' for t in TIERS] + [f'{t}_crystal' for t in TIERS] + ['wrench', 'tuning_module', 'charged_flux', 'luminous_flux', 'aether'] + [f'{s}_module' for s in STATS]


def write(root, path, data):
    path = os.path.join(root, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        f.write(data if isinstance(data, str) else json.dumps(data, indent=2, ensure_ascii=False) + '\n')


# ------------------------------------------------------------------ models

def cube(a, b, faces, cull=()):
    """faces: {'all'|'side'|'up'|'down'|direction: texture}"""
    out = {}
    for d in ('north', 'east', 'south', 'west', 'up', 'down'):
        t = faces.get(d) or (faces.get('side') if d in ('north', 'east', 'south', 'west') else None) or faces.get('all')
        if t:
            out[d] = {'texture': '#' + t}
            if d in cull:
                out[d]['cullface'] = d
    return {'from': list(a), 'to': list(b), 'faces': out}


def machine(name, tier, parts, extra):
    """Two models (idle and lit) sharing the same shape. In `extra`, a '*' marks textures that have a lit version."""
    turn = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
    variants = {}
    for lit in (False, True):
        tex = {'particle': f'ergon:block/{tier}_casing', 'top': f'ergon:block/{tier}_machine_top', 'bottom': 'ergon:block/machine_bottom', 'side': f'ergon:block/{tier}_machine_side*', **extra}
        tex = {k: v.replace('*', '_lit' if lit else '') if ':' in v else f'ergon:block/{v}'.replace('*', '_lit' if lit else '') for k, v in tex.items()}
        model = name + ('_lit' if lit else '')
        write(SHARED, f'assets/ergon/models/block/{model}.json', {'parent': 'block/block', 'ambientocclusion': False, 'textures': tex, 'elements': parts})
        for d, r in turn.items():
            variants[f'facing={d},lit={str(lit).lower()}'] = {'model': f'ergon:block/{model}', **({'y': r} if r else {})}
    write(SHARED, f'assets/ergon/blockstates/{name}.json', {'variants': variants})


SIDES = ('north', 'east', 'south', 'west')
POSTS = [cube((x, 4, z), (x + 2, 13, z + 2), {'side': 'side'}) for x in (0, 14) for z in (0, 14)]


def base(up):
    return cube((0, 0, 0), (16, 4, 16), {'side': 'side', 'up': up, 'down': 'bottom'}, SIDES + ('down',))


def lid(down):
    return cube((0, 13, 0), (16, 16, 16), {'side': 'side', 'up': 'top', 'down': down}, SIDES + ('up',))


def open_lid():
    """A top frame with a hole in it, so what floats inside can be seen from above."""
    faces = {'side': 'side', 'up': 'top', 'down': 'bottom'}
    return [cube((0, 13, 0), (16, 16, 3), faces, ('north', 'east', 'west', 'up')), cube((0, 13, 13), (16, 16, 16), faces, ('south', 'east', 'west', 'up')),
            cube((0, 13, 3), (3, 16, 13), faces, ('west', 'up')), cube((13, 13, 3), (16, 16, 13), faces, ('east', 'up'))]


def models():
    for t in TIERS:
        write(SHARED, f'assets/ergon/models/block/{t}_casing.json', {'parent': 'block/cube_all', 'textures': {'all': f'ergon:block/{t}_casing'}})
        write(SHARED, f'assets/ergon/blockstates/{t}_casing.json', {'variants': {'': {'model': f'ergon:block/{t}_casing'}}})
        machine(f'{t}_fabricator', t, [base('pad'), *open_lid(), *POSTS], {'pad': 'work_pad*'})
        machine(f'{t}_dynamo', t, [base('bottom'), lid('bottom'), *POSTS, cube((1, 4, 1), (15, 13, 15), {'side': 'winding', 'north': 'front'})], {'winding': 'winding', 'front': 'firebox*'})
    machine('synthesis_chamber', 'chalkos', [
        base('pad'), *open_lid(), *POSTS, cube((7, 4, 2), (9, 13, 14), {'side': 'helix'})], {'pad': 'twin_pad*', 'helix': 'helix*'})
    machine('collector', 'chalkos', [base('bottom'), cube((0, 13, 0), (16, 16, 16), {'side': 'side', 'up': 'intake', 'down': 'bottom'}, SIDES + ('up',)), *POSTS,
                                     cube((1, 4, 1), (15, 13, 15), {'side': 'intake'})], {'intake': 'intake'})
    machine('compactor', 'chalkos', [base('bottom'), lid('bottom'), *POSTS, cube((1, 4, 1), (15, 13, 15), {'side': 'jaws'})], {'jaws': 'jaws'})
    machine('core_condenser', 'sideros', [
        base('pad'), lid('bottom'), *POSTS, cube((3, 11, 3), (13, 13, 13), {'side': 'winding', 'down': 'lamp'}), cube((4, 4, 4), (12, 5, 12), {'side': 'winding', 'up': 'pad'}),
        *[cube((x, 4, z), (x + 1, 13, z + 1), {'side': 'lamp'}) for x in (2, 13) for z in (2, 13)]], {'pad': 'work_pad*', 'winding': 'winding', 'lamp': 'lamp*'})
    machine('core_reactor', 'sideros', [
        base('pad'), *open_lid(), *POSTS, cube((7, 4, 0), (9, 13, 1), {'side': 'lamp'}), cube((7, 4, 15), (9, 13, 16), {'side': 'lamp'}),
        cube((0, 4, 7), (1, 13, 9), {'side': 'lamp'}), cube((15, 4, 7), (16, 13, 9), {'side': 'lamp'})], {'pad': 'work_pad*', 'lamp': 'lamp*'})
    machine('eidos_scanner', 'chrysos', [
        base('pad'), cube((5, 4, 5), (11, 6, 11), {'side': 'lamp', 'up': 'top'}),
        *[cube((x, 4, 6), (x + 2, 14, 10), {'side': 'bottom', 'up': 'top'}) for x in (0, 14)],
        *[cube((x, 5, 7), (x + 1, 13, 9), {'side': 'lamp'}) for x in (2, 13)],
        cube((0, 14, 6), (16, 16, 10), {'all': 'top'}), cube((4, 14, 2), (12, 16, 6), {'all': 'top'}), cube((4, 14, 10), (12, 16, 14), {'all': 'top'}),
        cube((5, 13, 5), (11, 14, 11), {'all': 'lamp'})], {'pad': 'work_pad*', 'lamp': 'lamp*'})

    for b in BLOCKS:
        write(SHARED, f'assets/ergon/models/item/{b}.json', {'parent': f'ergon:block/{b}'})
    for i in ITEMS:
        write(SHARED, f'assets/ergon/models/item/{i}.json', {'parent': 'item/handheld' if i == 'wrench' else 'item/generated', 'textures': {'layer0': f'ergon:item/{i}'}})
    styles = ['plain', 'barred', 'speckled', 'ringed']
    for k in styles:
        write(SHARED, f'assets/ergon/models/item/core_{k}.json', {'parent': 'item/generated', 'textures': {
            'layer0': 'ergon:item/core/crystal', 'layer1': f'ergon:item/core/{k}', 'layer2': 'ergon:item/core/frame', 'layer3': 'ergon:item/core/contacts'}})
    write(SHARED, 'assets/ergon/models/item/core.json', {'parent': 'ergon:item/core_plain', 'overrides': [{'predicate': {'ergon:style': i / 4}, 'model': f'ergon:item/core_{k}'} for i, k in enumerate(styles) if i]})


# ------------------------------------------------------------------ text

def language():
    d = {'itemGroup.ergon': 'Ergon', 'item.ergon.core': 'Core'}
    for i, t in enumerate(TIERS):
        name = t.capitalize()
        d[f'tier.ergon.{t}'] = f'Tier {i + 1}: {name}'
        for kind in ('plate', 'crystal'):
            d[f'item.ergon.{t}_{kind}'] = f'{name} {kind.capitalize()}'
        for kind in ('casing', 'fabricator', 'dynamo'):
            d[f'block.ergon.{t}_{kind}'] = f'{name} {kind.capitalize()}'
    d.update({
        'block.ergon.synthesis_chamber': 'Synthesis Chamber', 'block.ergon.collector': 'Collector', 'block.ergon.eidos_scanner': 'Eidos Scanner',
        'item.ergon.wrench': 'Wrench', 'item.ergon.wrench.hint': 'Turns Ergon machines. Sneak to take them down',
        'item.ergon.tuning_module': 'Tuning Module', 'item.ergon.tuning_module.hint': 'Hold a core in your other hand and use this to raise all its stats by 1',
        'item.ergon.charged_flux': 'Charged Flux', 'item.ergon.luminous_flux': 'Luminous Flux', 'item.ergon.aether': 'Aether',
        'tooltip.ergon.blank': 'Surround with 8 of a basic material in a crafting table',
        'tooltip.ergon.makes': 'Makes %s every %s', 'tooltip.ergon.uses': 'Uses %s FE per tick', 'tooltip.ergon.protean': 'Makes nothing until the Eidos Scanner shows it something',
        'tooltip.ergon.crystal': 'Sometimes grown by Fabricators running cores of %s',
        'tooltip.ergon.catalyst': 'Fabricators run %s%% faster. Synthesizes cores up to %s',
        'tooltip.ergon.dynamo.output': 'Burns furnace fuel for %s FE per tick', 'tooltip.ergon.dynamo.range': 'Powers Ergon machines within %s blocks, no cables needed',
        'tooltip.ergon.fabricator.capacity': 'Holds up to %s cores of one kind', 'tooltip.ergon.fabricator.tier': 'Runs cores up to %s', 'tooltip.ergon.fabricator.speed': 'Speed: %sx',
        'tooltip.ergon.synthesizer': 'Merges two cores into a new one. Better catalysts reach higher tiers',
        'tooltip.ergon.collector': 'Gathers items and fluids from Fabricators within %s blocks',
        'tooltip.ergon.scanner': 'Teaches a Protean Core to make almost any item or fluid', 'tooltip.ergon.scanner.cost': 'Uses up %s of the item, or %s mB of the fluid',
        'message.ergon.perfect': 'This core is already perfect',
        'gui.ergon.empty_tank': 'Empty', 'gui.ergon.waiting': 'Not working', 'gui.ergon.full': 'No room for the result', 'gui.ergon.remaining': 'Done in %s',
        'gui.ergon.energy': 'Energy', 'gui.ergon.chance': 'Chance: %s%%',
        'gui.ergon.page.fabricating': 'Fabricating', 'gui.ergon.page.synthesis': 'Core Synthesis', 'gui.ergon.page.foundation': 'Foundation Cores', 'gui.ergon.page.condensing': 'Core Condensing',
        'info.ergon.scanner': 'Put a Protean Core in the scanner with 32 of an item, or fill its tank with 8 buckets of a fluid. The core makes that from then on. Works with items and fluids from any mod, as long as you already have them. Tools, containers and creative-only things are refused.',
        'info.ergon.collector': 'Gathers from every Fabricator within 4 blocks. Has 27 slots and 4 tanks, and pipes and hoppers can empty it.',
        'info.ergon.blank': 'Surround a Blank Core with 8 of a basic material in a crafting table to get your first cores. The Synthesis Chamber uses one up for every new core it makes.',
        'info.ergon.tuning': 'Modules raise stats by 1, up to 10: hold the core in your other hand and use the module. A stat module raises one stat, a Tuning Module raises all six.',
        'info.ergon.crystals': "Fabricators sometimes grow a crystal of their core's tier. Each crystal is needed to make the plates of the next tier.",
        'block.ergon.core_condenser': 'Core Condenser', 'block.ergon.core_reactor': 'Core Reactor', 'block.ergon.compactor': 'Compactor',
        'tooltip.ergon.condenser': 'Presses a heap of one resource into a core that makes it', 'tooltip.ergon.condenser.common': 'Common resources take more. Blocks count for all they hold',
        'tooltip.ergon.reactor': 'Cores inside give power without being used up', 'tooltip.ergon.reactor.tiers': 'Each tier gives 4 times as much, so common cores take more',
        'tooltip.ergon.compactor': 'Packs items into blocks, or unpacks them again',
        'tooltip.ergon.reacts': 'Gives %s FE per tick in a Core Reactor', 'tooltip.ergon.grade': 'Grade %s (%s/%s)', 'tooltip.ergon.module': 'Hold a core in your other hand and use this to raise its %s by 1',
        'gui.ergon.making': 'Making %s FE per tick', 'gui.ergon.using': 'Using %s FE per tick', 'gui.ergon.variety': '+%s%% for %s kinds of core', 'gui.ergon.per_minute': 'About %s %s per minute',
        'gui.ergon.on': 'On', 'gui.ergon.off': 'Off',
        'gui.ergon.option.0': 'Auto-compact', 'gui.ergon.option.0.hint': 'Packs finished items into blocks',
        'gui.ergon.option.1': 'Auto-eject', 'gui.ergon.option.1.hint': 'Pushes results into chests and tanks next to it',
        'gui.ergon.option.2': 'Unpack', 'gui.ergon.option.2.hint': 'On: blocks to items. Off: items to blocks',
        'gui.ergon.option.3': 'Empty', 'gui.ergon.option.3.hint': 'Throws away what it has taken in so far',
        'info.ergon.reactor': 'Holds 9 stacks of up to 16 cores and draws power from them for good. A tier 1 core gives 2 FE per tick and every tier gives 4 times more, so it takes many common cores to match a rare one. Potency gives up to 3 times as much, and every extra kind of core adds 5%.',
        'info.ergon.condenser': 'Put in a Blank Core and plenty of one resource, from 32 for the rarest up to 2048 for the most common. Nuggets, ingots and blocks all count for what they are worth. Condensed cores start with every stat at 3.',
        'info.ergon.compactor': 'Converts anything that can be crafted both ways, such as nuggets, ingots and blocks from any mod. Fabricators and Collectors can also pack their own items: turn on Auto-compact in the corner of their screen.',
        **{f'stat.ergon.{k}': v for k, v in STATS.items()}, **{f'item.ergon.{k}_module': f'{v} Module' for k, v in STATS.items()},
        **{k: v for t, (n, h) in {
            'overclocked': ('Overclocked', '50% faster, but uses twice the power'), 'frugal': ('Frugal', 'Uses half the power'), 'bountiful': ('Bountiful', 'Makes 50% more, a little slower'),
            'fortunate': ('Fortunate', '15% more runs count double'), 'radiant': ('Radiant', 'Gives 50% more power in a Core Reactor'), 'harmonic': ('Harmonic', 'Makes new cores more often in synthesis'),
            'perpetual': ('Perpetual', 'Catalysts last three times as long')}.items() for k, v in ((f'trait.ergon.{t}', n), (f'trait.ergon.{t}.hint', h))},
        'pattern.ergon.unknown': 'Unknown Core', 'pattern.ergon.imprinted': '%s Core (Protean)',
    })
    for p in PATTERNS:
        d[f'pattern.ergon.{p.id}'] = p.name + ' Core'
    for key, (_, _, title, text) in ADVANCEMENTS.items():
        d[f'advancements.ergon.{key}.title'], d[f'advancements.ergon.{key}.description'] = title, text
    write(SHARED, 'assets/ergon/lang/en_us.json', d)


# key: (parent, item, title, description)
ADVANCEMENTS = {
    'root': (None, 'pelos_plate', 'Ergon', 'All work starts with clay'),
    'core': ('root', 'core', 'An Empty Mind', 'Make a Blank Core'),
    'dynamo': ('root', 'pelos_dynamo', 'Let There Be Current', 'Build a Pelos Dynamo'),
    'fabricator': ('core', 'pelos_fabricator', 'Something From Something', 'Build a Pelos Fabricator'),
    'crystal': ('fabricator', 'pelos_crystal', 'Growing Pains', 'Find a crystal in a Fabricator'),
    'synthesis': ('crystal', 'synthesis_chamber', 'Two Become One', 'Build a Synthesis Chamber and merge two cores'),
    'collector': ('crystal', 'collector', 'Hands Off', 'Let a Collector do the gathering'),
    'compactor': ('crystal', 'compactor', 'Tight Squeeze', 'Build a Compactor'),
    'condenser': ('synthesis', 'core_condenser', 'Under Pressure', 'Build a Core Condenser and turn a heap into a core'),
    'reactor': ('sideros', 'core_reactor', 'Core Meltdown', 'Build a Core Reactor and let your cores make the power'),
    'module': ('sideros', 'speed_module', 'Minor Adjustments', 'Make a Speed Module'),
    'sideros': ('synthesis', 'sideros_fabricator', 'Age of Iron', 'Build a Sideros Fabricator'),
    'chrysos': ('sideros', 'chrysos_fabricator', 'The Golden Age', 'Build a Chrysos Fabricator'),
    'scanner': ('chrysos', 'eidos_scanner', 'The Perfect Form', 'Build the Eidos Scanner and copy almost anything'),
    'adamas': ('chrysos', 'adamas_fabricator', 'Unbreakable', 'Build an Adamas Fabricator'),
    'tuning': ('adamas', 'tuning_module', 'Turned Up to Ten', 'Make a Tuning Module'),
}


# ------------------------------------------------------------------ data, per version

def data(version):
    mc = VERSIONS[version]
    root = os.path.join(ROOT, 'versions', version, 'src/main/resources')
    shutil.rmtree(root, ignore_errors=True)
    neo = mc >= 12100
    common = 'c' if neo else 'forge'
    folder = (lambda new, old: new) if neo else (lambda new, old: old)
    recipes, loot, adv = folder('recipe', 'recipes'), folder('loot_table', 'loot_tables'), folder('advancement', 'advancements')
    tag_block, tag_item, tag_fluid = folder('tags/block', 'tags/blocks'), folder('tags/item', 'tags/items'), folder('tags/fluid', 'tags/fluids')

    def ing(s):
        s = s.replace('#c:', f'#{common}:')
        return {'tag': s[1:]} if s.startswith('#') else {'item': s if ':' in s else 'ergon:' + s}

    def shaped(name, count, pattern, keys):
        write(root, f'data/ergon/{recipes}/{name}.json', {
            'type': 'minecraft:crafting_shaped', 'pattern': pattern, 'key': {k: ing(v) for k, v in keys.items()},
            'result': {('id' if neo else 'item'): 'ergon:' + name, 'count': count}})

    glass = '#c:glass_blocks/colorless' if neo else '#c:glass/colorless'
    redstone, glowstone, gold = '#c:dusts/redstone', '#c:dusts/glowstone', '#c:ingots/gold'
    base_material = ['minecraft:clay_ball', '#c:ingots/copper', '#c:ingots/iron', gold, '#c:gems/diamond']
    for i, t in enumerate(TIERS):
        plate, case = f'{t}_plate', f'{t}_casing'
        shaped(plate, 2, [' M ', 'MCM', ' M '], {'M': base_material[i], 'C': redstone if i == 0 else f'{TIERS[i - 1]}_crystal'})
        shaped(case, 1, ['PP', 'PP'], {'P': plate})
        shaped(f'{t}_fabricator', 1, ['PGP', 'GXG', 'PCP'], {'P': plate, 'G': glass, 'C': case, 'X': 'minecraft:crafting_table' if i == 0 else f'{TIERS[i - 1]}_fabricator'})
        shaped(f'{t}_dynamo', 1, ['PWP', 'WXW', 'PCP'], {'P': plate, 'W': '#c:ingots/copper', 'C': case, 'X': 'minecraft:furnace' if i == 0 else f'{TIERS[i - 1]}_dynamo'})
    shaped('core', 4, [' P ', 'GRG', ' P '], {'P': 'pelos_plate', 'G': glass, 'R': redstone})
    shaped('wrench', 1, ['I I', ' P ', ' P '], {'I': '#c:ingots/iron', 'P': 'pelos_plate'})
    shaped('synthesis_chamber', 1, ['PGP', 'KRK', 'PCP'], {'P': 'chalkos_plate', 'G': glass, 'K': 'pelos_crystal', 'R': '#c:storage_blocks/redstone', 'C': 'chalkos_casing'})
    shaped('collector', 1, ['PHP', 'TCT', 'PHP'], {'P': 'chalkos_plate', 'H': 'minecraft:hopper', 'T': '#c:chests/wooden', 'C': 'chalkos_casing'})
    shaped('eidos_scanner', 1, ['PEP', 'GKG', 'QCQ'], {'P': 'chrysos_plate', 'E': 'minecraft:ender_eye', 'G': glass, 'K': 'chrysos_crystal', 'Q': 'minecraft:quartz_block', 'C': 'chrysos_casing'})
    shaped('tuning_module', 1, ['GKG', 'KRK', 'GKG'], {'G': gold, 'K': 'adamas_crystal', 'R': '#c:storage_blocks/redstone'})
    shaped('compactor', 1, ['PTP', 'TCT', 'PTP'], {'P': 'chalkos_plate', 'T': 'minecraft:piston', 'C': 'chalkos_casing'})
    shaped('core_condenser', 1, ['PTP', 'GKG', 'PCP'], {'P': 'sideros_plate', 'T': 'minecraft:piston', 'G': glass, 'K': 'chalkos_crystal', 'C': 'sideros_casing'})
    shaped('core_reactor', 1, ['PRP', 'GKG', 'PCP'], {'P': 'sideros_plate', 'R': '#c:storage_blocks/redstone', 'G': glass, 'K': 'sideros_crystal', 'C': 'sideros_casing'})
    for stat, theme in {'speed': 'minecraft:sugar', 'output': 'minecraft:hopper', 'efficiency': '#c:gems/quartz', 'luck': '#c:gems/lapis', 'potency': 'minecraft:blaze_powder', 'stability': 'minecraft:obsidian'}.items():
        shaped(f'{stat}_module', 2, ['TRT', 'PKP', 'TRT'], {'T': theme, 'R': redstone, 'P': 'sideros_plate', 'K': 'sideros_crystal'})
    shaped('charged_flux', 8, ['RRR', 'RKR', 'RRR'], {'R': redstone, 'K': 'chalkos_crystal'})
    shaped('luminous_flux', 8, ['GFG', 'FKF', 'GFG'], {'G': glowstone, 'F': 'charged_flux', 'K': 'sideros_crystal'})
    shaped('aether', 8, ['EFE', 'FKF', 'EFE'], {'E': '#c:ender_pearls', 'F': 'luminous_flux', 'K': 'chrysos_crystal'})
    write(root, f'data/ergon/{recipes}/foundation.json', {'type': 'ergon:foundation', **({'category': 'misc'} if mc >= 12001 else {})})

    for b in BLOCKS:
        write(root, f'data/ergon/{loot}/blocks/{b}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'ergon:' + b}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    write(root, f'data/minecraft/{tag_block}/mineable/pickaxe.json', {'values': [f'ergon:{b}' for b in BLOCKS]})
    write(root, f'data/{common}/{tag_item}/tools/wrench.json', {'values': ['ergon:wrench']})
    write(root, f'data/ergon/{tag_item}/basic_catalyst.json', {'values': [f'#{common}:dusts/redstone']})
    write(root, f'data/ergon/{tag_item}/fully_compacted.json', {'values': [f'#{common}:storage_blocks']})
    write(root, f'data/ergon/{tag_item}/scan_denied.json', {'values': [
        *[{'id': 'minecraft:' + i, 'required': False} for i in (
            'barrier bedrock command_block chain_command_block repeating_command_block structure_block structure_void jigsaw light debug_stick end_portal_frame spawner '
            'trial_spawner vault knowledge_book petrified_oak_slab reinforced_deepslate budding_amethyst dragon_egg farmland dirt_path chorus_plant frogspawn '
            'infested_stone infested_cobblestone infested_stone_bricks infested_mossy_stone_bricks infested_cracked_stone_bricks infested_chiseled_stone_bricks infested_deepslate').split()],
        *[{'id': i, 'required': False} for i in (
            'avaritia:infinity_ingot', 'avaritia:infinity_catalyst', 'avaritia:infinity', 'avaritia:endest_pearl', 'projecte:red_matter', 'projecte:dark_matter',
            'projecte:red_matter_block', 'projecte:dark_matter_block')]]})
    write(root, f'data/ergon/{tag_fluid}/scan_denied.json', {'values': []})

    for key, (parent, item, _, _) in ADVANCEMENTS.items():
        write(root, f'data/ergon/{adv}/{key}.json', {
            **({'parent': f'ergon:{parent}'} if parent else {}),
            'display': {'icon': {('id' if neo else 'item'): f'ergon:{item}'}, 'title': {'translate': f'advancements.ergon.{key}.title'}, 'description': {'translate': f'advancements.ergon.{key}.description'},
                        **({} if parent else {'background': 'ergon:textures/block/machine_bottom.png', 'show_toast': False, 'announce_to_chat': False})},
            'criteria': {'has': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': [f'ergon:{item}']}]}}}})

    for p in PATTERNS:
        write(root, f'data/ergon/ergon/patterns/{p.id}.json', pattern_json(p, common))

    write(root, 'pack.mcmeta', {'pack': {'description': 'Ergon', 'pack_format': PACK_FORMAT[version]}})
    write(root, 'META-INF/' + ('neoforge.mods.toml' if neo else 'mods.toml'), mods_toml(neo))


def mods_toml(neo):
    need = 'type="required"' if neo else 'mandatory=true'
    deps = ''.join(f'\n[[dependencies.ergon]]\nmodId="{m}"\n{need}\nversionRange="{r}"\nordering="NONE"\nside="BOTH"\n' for m, r in (('neoforge' if neo else 'forge', '${forge_range}'), ('minecraft', '${mc_range}')))
    return f'''modLoader="javafml"
loaderVersion="{'[1,)' if neo else '${forge_range}'}"
license="All Rights Reserved"

[[mods]]
modId="ergon"
version="${{version}}"
displayName="Ergon"
authors="TheFarawayDev"
logoFile="ergon_logo.png"
description=\'\'\'
Machines that turn power into resources. Craft, merge or condense over a hundred cores across five tiers, tune their stats, run a reactor on them, or scan almost any item or fluid from any mod and have it made for you.
\'\'\'
{deps}'''


if __name__ == '__main__':
    shutil.rmtree(SHARED, ignore_errors=True)
    textures.write_all(SHARED)
    models()
    language()
    for v in VERSIONS:
        data(v)
    print(f'{len(PATTERNS)} patterns written for {", ".join(VERSIONS)}')
