"""The cores. One line each: id, name, tier, crystal colour, etching colour, etching style, what it makes, how to get it.

makes: 'mod:item', '#tag' (first installed match), '~fluid', '~#fluid_tag'; a list tries each in turn; '*4' sets the amount.
       In tags, 'c:' becomes 'forge:' before Minecraft 1.21.
from:  '8 mod:item' / '8 #tag' = crafted from a Blank Core and 8 of it; 'a+b' = synthesized; a list of pairs tries each in turn.
Cores whose product isn't installed are left out by the game, so modded ones cost nothing when the mod is missing.
"""
from collections import namedtuple

Pattern = namedtuple('Pattern', 'id name tier primary accent style makes source chance')
PATTERNS = []


def core(id, name, tier, primary, accent, style, makes, source=None, chance=None):
    PATTERNS.append(Pattern(id, name, tier, primary, accent, style, makes, source, chance or {1: .5, 2: .4, 3: .3, 4: .2, 5: .12}[tier]))


# ---- Tier 1: Pelos. Blank Cores imprinted with a basic material.
core('blank', 'Blank', 1, '7C8794', '4C5561', 'plain', None)
core('cobblestone', 'Cobblestone', 1, '9A9A9A', '6B6B6B', 'speckled', 'minecraft:cobblestone', '8 minecraft:cobblestone')
core('dirt', 'Dirt', 1, '8A6142', '5F4029', 'speckled', 'minecraft:dirt', '8 minecraft:dirt')
core('sand', 'Sand', 1, 'E3D8A8', 'C6B67A', 'barred', 'minecraft:sand', '8 minecraft:sand')
core('wood', 'Wood', 1, 'A07C4B', '5C4626', 'barred', 'minecraft:oak_log', '8 #minecraft:logs')
core('flint', 'Flint', 1, '4C4A4C', '2C2A2D', 'plain', 'minecraft:flint', '8 minecraft:flint')
core('bone', 'Bone', 1, 'EDEAD6', 'C2BD9C', 'barred', 'minecraft:bone', '8 minecraft:bone')
core('wheat', 'Wheat', 1, 'DDBB57', 'A78430', 'ringed', 'minecraft:wheat', '8 minecraft:wheat')
core('string', 'String', 1, 'EFEFEF', 'C9C9D2', 'speckled', 'minecraft:string', '8 minecraft:string')
core('clay', 'Clay', 1, 'A4AABA', '7F8698', 'plain', 'minecraft:clay_ball*2', '8 minecraft:clay_ball')
core('brick', 'Brick', 1, 'B4624A', '7E3E2E', 'barred', 'minecraft:brick*2', '8 minecraft:brick')
core('andesite', 'Andesite', 1, '8D9190', '6A6E6D', 'speckled', 'minecraft:andesite', '8 minecraft:andesite')
core('diorite', 'Diorite', 1, 'CFCFD1', '98989B', 'speckled', 'minecraft:diorite', '8 minecraft:diorite')
core('granite', 'Granite', 1, '9A6B58', '6F4A3B', 'speckled', 'minecraft:granite', '8 minecraft:granite')
core('deepslate', 'Deepslate', 1, '56565C', '35353A', 'barred', 'minecraft:cobbled_deepslate', '8 minecraft:cobbled_deepslate')

# ---- Tier 2: Chalkos
core('water', 'Water', 2, '3F76E4', '8FB6FF', 'barred', '~minecraft:water*1000', 'clay+sand')
core('coal', 'Coal', 2, '2E2E2E', '151515', 'speckled', 'minecraft:coal', 'flint+wood')
core('gravel', 'Gravel', 2, '8C8583', '655F5E', 'speckled', 'minecraft:gravel', 'cobblestone+flint')
core('glass', 'Glass', 2, 'D6EEF2', 'A9D4DC', 'plain', 'minecraft:glass', 'sand+flint')
core('copper', 'Copper', 2, 'E07C54', '4FAB90', 'ringed', 'minecraft:copper_ingot', 'clay+flint')
core('snow', 'Snow', 2, 'FFFFFF', 'CFE4F2', 'speckled', 'minecraft:snowball*4', 'water+bone')
core('leather', 'Leather', 2, 'B4622F', '7C3E1B', 'ringed', 'minecraft:leather', 'wheat+bone')
core('feather', 'Feather', 2, 'FFFFFF', 'EDEDED', 'plain', 'minecraft:feather*2', 'bone+string')
core('wool', 'Wool', 2, 'F7F7F7', 'DADADA', 'speckled', 'minecraft:white_wool', 'string+wheat')
core('sugar', 'Sugar Cane', 2, 'A5D67B', '6DA04B', 'barred', 'minecraft:sugar_cane*2', 'water+sand')
core('cactus', 'Cactus', 2, '5C8A31', '2F5418', 'barred', 'minecraft:cactus*2', 'sand+wood')
core('kelp', 'Kelp', 2, '4F7F28', '2C4F1A', 'barred', 'minecraft:kelp*2', 'water+wheat')
core('mushroom', 'Mushroom', 2, 'B08A6C', 'C93C34', 'speckled', 'minecraft:brown_mushroom', 'dirt+wood')
core('moss', 'Moss', 2, '6A8233', '4C6124', 'speckled', 'minecraft:moss_block', 'water+dirt')
core('slime', 'Slime', 2, '7CC46B', '4F9A44', 'plain', 'minecraft:slime_ball', 'clay+wheat')
core('gunpowder', 'Gunpowder', 2, '7A7A7A', '444444', 'speckled', 'minecraft:gunpowder', 'coal+bone')
core('ink', 'Ink', 2, '26262E', '4A4A63', 'ringed', 'minecraft:ink_sac', 'water+coal')
core('honey', 'Honey', 2, 'F5B12E', 'B96A10', 'barred', 'minecraft:honeycomb', 'wheat+wood')
core('milk', 'Milk', 2, 'FFFFFF', '3A3A3A', 'speckled', ['~minecraft:milk*1000', '~#c:milk*1000'], 'water+leather')
core('tin', 'Tin', 2, 'C9DBE2', '8FA9B5', 'barred', '#c:ingots/tin', 'clay+cobblestone')
core('zinc', 'Zinc', 2, 'BFCBB6', '8A9C84', 'barred', '#c:ingots/zinc', 'clay+gravel')
core('ice', 'Ice', 2, '9CC0FA', '6F98DE', 'barred', 'minecraft:ice', 'water+snow')
core('bamboo', 'Bamboo', 2, '7FA83A', '4F6E1E', 'barred', 'minecraft:bamboo*4', 'water+wood')
core('melon', 'Melon', 2, 'D8423C', '4F9A2F', 'speckled', 'minecraft:melon', 'water+wheat')
core('pumpkin', 'Pumpkin', 2, 'E38A1D', '9A5510', 'barred', 'minecraft:pumpkin', 'wheat+dirt')
core('potato', 'Potato', 2, 'D9B25A', '9A7630', 'speckled', 'minecraft:potato*2', 'wheat+clay')
core('carrot', 'Carrot', 2, 'F28A1E', '4F9A2F', 'barred', 'minecraft:carrot*2', 'wheat+sand')
core('dripstone', 'Dripstone', 2, '8F6E5C', '66493B', 'barred', 'minecraft:pointed_dripstone*2', 'water+cobblestone')
core('calcite', 'Calcite', 2, 'E4E5DF', 'BEC0B9', 'plain', 'minecraft:calcite', 'bone+clay')
core('tuff', 'Tuff', 2, '6F7168', '4D4F47', 'speckled', 'minecraft:tuff', 'deepslate+cobblestone')
core('flesh', 'Rotten Flesh', 2, 'A9572F', '6B7A2F', 'speckled', 'minecraft:rotten_flesh', 'leather+dirt')
core('spider', 'Spider Eye', 2, 'A02C3A', '5C0F1C', 'ringed', 'minecraft:spider_eye', 'string+bone')

# ---- Tier 3: Sideros
core('iron', 'Iron', 3, 'D8D8D8', 'A98A78', 'barred', 'minecraft:iron_ingot', 'copper+coal')
core('lava', 'Lava', 3, 'E8641B', 'FFD04A', 'speckled', '~minecraft:lava*1000', 'coal+water')
core('redstone', 'Redstone', 3, 'C61A09', '6E0A04', 'speckled', 'minecraft:redstone*4', 'copper+lava')
core('lapis', 'Lapis', 3, '2A56B8', 'D9B84C', 'speckled', 'minecraft:lapis_lazuli*4', 'copper+water')
core('gold', 'Gold', 3, 'F9D849', 'C98A1B', 'ringed', 'minecraft:gold_ingot', 'iron+copper')
core('obsidian', 'Obsidian', 3, '1C1429', '4A3570', 'speckled', 'minecraft:obsidian', 'water+lava')
core('netherrack', 'Netherrack', 3, '7A3434', '4E1F1F', 'speckled', 'minecraft:netherrack*2', 'lava+dirt')
core('soul_sand', 'Soul Sand', 3, '5B4538', '3A2A21', 'speckled', 'minecraft:soul_sand', 'netherrack+sand')
core('quartz', 'Quartz', 3, 'F2ECE5', 'CDB9A8', 'barred', 'minecraft:quartz*2', 'netherrack+glass')
core('nether_wart', 'Nether Wart', 3, '9A1C22', '5C0F14', 'speckled', 'minecraft:nether_wart*2', 'soul_sand+mushroom')
core('glowstone', 'Glowstone', 3, 'FBD770', 'B5813C', 'speckled', 'minecraft:glowstone_dust*4', 'redstone+gold')
core('magma', 'Magma Cream', 3, 'D9832A', '8DB13C', 'speckled', 'minecraft:magma_cream', 'slime+lava')
core('amethyst', 'Amethyst', 3, 'A678F1', '6F4FAB', 'barred', 'minecraft:amethyst_shard*2', 'glass+lapis')
core('prismarine', 'Prismarine', 3, '6FB7A4', '3C7E74', 'barred', 'minecraft:prismarine_shard*2', 'water+lapis')
core('sea_crystal', 'Sea Crystal', 3, 'DCEFE4', '8CC7B6', 'speckled', 'minecraft:prismarine_crystals*2', 'prismarine+glowstone')
core('lead', 'Lead', 3, '5E6685', '3B4160', 'barred', '#c:ingots/lead', 'iron+clay')
core('silver', 'Silver', 3, 'DCE9F2', '9FB6C8', 'ringed', '#c:ingots/silver', 'iron+glass')
core('nickel', 'Nickel', 3, 'DAD7A8', 'A5A16E', 'barred', '#c:ingots/nickel', 'iron+flint')
core('aluminum', 'Aluminum', 3, 'DEE3E8', 'B3BAC4', 'plain', ['#c:ingots/aluminum', '#c:ingots/aluminium'], 'iron+sand')
core('osmium', 'Osmium', 3, 'B4C8DC', '7E98B5', 'ringed', '#c:ingots/osmium', 'iron+lapis')
core('sulfur', 'Sulfur', 3, 'E8DC5A', 'B7A52C', 'speckled', ['#c:gems/sulfur', '#c:dusts/sulfur'], 'gunpowder+lava')
core('niter', 'Niter', 3, 'E9E4DA', 'BFB6A4', 'speckled', ['#c:gems/niter', '#c:dusts/niter', '#c:dusts/saltpeter'], 'gunpowder+sand')
core('salt', 'Salt', 3, 'F4F1F1', 'D8C6C6', 'speckled', '#c:dusts/salt', 'water+glass')
core('apatite', 'Apatite', 3, '6CC5E8', '3A8AB5', 'barred', '#c:gems/apatite', 'lapis+clay')
core('cinnabar', 'Cinnabar', 3, 'C1443F', '7C1F24', 'barred', '#c:gems/cinnabar', 'redstone+glass')
core('fluorite', 'Fluorite', 3, 'C9EDE0', '7FC7B2', 'barred', '#c:gems/fluorite', 'quartz+water')
core('certus', 'Certus Quartz', 3, 'BFE0F0', '7FAFCB', 'barred', '#c:gems/certus_quartz', 'quartz+glass')
core('silicon', 'Silicon', 3, '5C5A66', '35333D', 'plain', '#c:silicon', 'quartz+coal')
core('source', 'Source Gem', 3, 'B24FE0', '6B25A0', 'speckled', '#c:gems/source', 'amethyst+lapis')
core('andesite_alloy', 'Andesite Alloy', 3, 'A9AFA4', '7A8078', 'barred', 'create:andesite_alloy', 'iron+cobblestone')
core('bronze', 'Bronze', 3, 'D48A3A', '96571C', 'ringed', '#c:ingots/bronze', ['tin+copper', 'iron+copper'])
core('brass', 'Brass', 3, 'E3B653', 'A87A28', 'ringed', '#c:ingots/brass', ['zinc+copper', 'gold+copper'])
core('steel', 'Steel', 3, '6D7178', '42454B', 'barred', '#c:ingots/steel', 'iron+coal')
core('blackstone', 'Blackstone', 3, '3A3440', '221E26', 'speckled', 'minecraft:blackstone', 'lava+cobblestone')
core('basalt', 'Basalt', 3, '5A5A60', '38383E', 'barred', 'minecraft:basalt', 'lava+gravel')
core('glow_ink', 'Glow Ink', 3, '3FD9B8', '17695C', 'ringed', 'minecraft:glow_ink_sac', 'ink+glowstone')
core('glow_berry', 'Glow Berry', 3, 'F2A33A', '6FA83A', 'speckled', 'minecraft:glow_berries*2', 'moss+glowstone')
core('sponge', 'Sponge', 3, 'D6CF4A', '99922A', 'speckled', 'minecraft:sponge', 'prismarine+slime')
core('rabbit_foot', "Rabbit's Foot", 3, 'C9A06A', '8A6438', 'plain', 'minecraft:rabbit_foot', 'leather+gold')
core('phantom', 'Phantom Membrane', 3, 'D8D3BE', '9C977F', 'barred', 'minecraft:phantom_membrane', 'leather+lapis')
core('plastic', 'Plastic', 3, 'E9E9EE', 'B9B9C4', 'plain', ['#c:plastic', 'pneumaticcraft:plastic', 'mekanism:hdpe_sheet', 'industrialforegoing:plastic'], 'slime+coal')
core('bitumen', 'Bitumen', 3, '2F2A33', '18151B', 'speckled', 'thermal:bitumen', 'coal+sand')
core('rosin', 'Rosin', 3, 'E08B2A', '9A5310', 'ringed', 'thermal:rosin', 'honey+wood')
core('certus_charged', 'Charged Certus', 3, 'A8E8FF', '5FB4E8', 'speckled', 'ae2:charged_certus_quartz_crystal', 'certus+redstone')
core('graphite', 'Graphite', 3, '4C4F55', '2E3035', 'barred', ['#c:ingots/graphite', '#c:ingots/hop_graphite'], 'coal+obsidian')
core('uraninite', 'Uraninite', 3, '4FD13A', '23701A', 'barred', 'powah:uraninite', 'coal+glowstone')
core('slimesteel', 'Slimesteel', 3, '46D8D0', '1E8A8C', 'ringed', '#c:ingots/slimesteel', 'iron+slime')
core('amethyst_bronze', 'Amethyst Bronze', 3, 'C58BB4', '86567A', 'ringed', '#c:ingots/amethyst_bronze', 'copper+amethyst')
core('pig_iron', 'Pig Iron', 3, 'EBA79C', 'B5685C', 'barred', '#c:ingots/pig_iron', 'iron+honey')

# ---- Tier 4: Chrysos
core('diamond', 'Diamond', 4, '6DEBE2', '2FA8A8', 'barred', 'minecraft:diamond', 'obsidian+glass')
core('emerald', 'Emerald', 4, '3FD46A', '14843A', 'barred', 'minecraft:emerald', 'gold+lapis')
core('blaze', 'Blaze', 4, 'F4A51D', 'FFE873', 'barred', 'minecraft:blaze_rod', 'glowstone+lava')
core('ender', 'Ender', 4, '1F6E60', '0B3A35', 'ringed', 'minecraft:ender_pearl', 'obsidian+redstone')
core('ghast', 'Ghast', 4, 'F3F3F3', 'B9BFC4', 'speckled', 'minecraft:ghast_tear', 'soul_sand+quartz')
core('end_stone', 'End Stone', 4, 'E3E3A6', 'BDBE7F', 'speckled', 'minecraft:end_stone*2', 'ender+cobblestone')
core('chorus', 'Chorus', 4, '9A6E9A', '5C3B5C', 'speckled', 'minecraft:chorus_fruit', 'end_stone+cactus')
core('experience', 'Experience', 4, 'B8E34A', '5E9A1C', 'speckled', 'minecraft:experience_bottle', 'emerald+lapis')
core('protean', 'Protean', 4, '8FE3D0', 'B79CF0', 'ringed', None, 'ender+amethyst')
core('uranium', 'Uranium', 4, '7FBF5F', '3F7A33', 'speckled', '#c:ingots/uranium', ['lead+glowstone', 'iron+glowstone'])
core('cobalt', 'Cobalt', 4, '2F6FD0', '173F8A', 'barred', '#c:ingots/cobalt', 'iron+netherrack')
core('electrum', 'Electrum', 4, 'F3E27A', 'C2A83E', 'ringed', '#c:ingots/electrum', ['gold+silver', 'gold+iron'])
core('invar', 'Invar', 4, 'B5BDB6', '7E8A82', 'barred', '#c:ingots/invar', ['iron+nickel', 'iron+gold'])
core('constantan', 'Constantan', 4, 'D08A62', '9A5A3A', 'barred', '#c:ingots/constantan', ['copper+nickel', 'copper+iron'])
core('rose_gold', 'Rose Gold', 4, 'F2A8A0', 'C96F68', 'ringed', '#c:ingots/rose_gold', 'gold+copper')
core('signalum', 'Signalum', 4, 'F0632B', 'A83410', 'speckled', '#c:ingots/signalum', ['silver+redstone', 'copper+redstone'])
core('lumium', 'Lumium', 4, 'FBEFA8', 'E2C05A', 'speckled', '#c:ingots/lumium', ['tin+glowstone', 'iron+glowstone'])
core('enderium', 'Enderium', 4, '17706C', '0B3F48', 'barred', '#c:ingots/enderium', ['lead+ender', 'iron+ender'])
core('refined_glowstone', 'Refined Glowstone', 4, 'FFE9A0', 'E0A93C', 'barred', '#c:ingots/refined_glowstone', ['osmium+glowstone', 'iron+glowstone'])
core('refined_obsidian', 'Refined Obsidian', 4, '4B3A66', '281D3D', 'barred', '#c:ingots/refined_obsidian', ['osmium+obsidian', 'iron+obsidian'])
core('hepatizon', 'Hepatizon', 4, '6A4F78', '3E2B49', 'barred', '#c:ingots/hepatizon', ['cobalt+quartz', 'copper+quartz'])
core('fluix', 'Fluix', 4, '8E5FBF', '4F3480', 'barred', '#c:gems/fluix', ['certus+redstone', 'quartz+redstone'])
core('sky_stone', 'Sky Stone', 4, '4A4D4C', '2B2D2D', 'speckled', 'ae2:sky_stone_block', 'obsidian+cobblestone')
core('ruby', 'Ruby', 4, 'E0314B', '8F1230', 'barred', '#c:gems/ruby', 'redstone+quartz')
core('sapphire', 'Sapphire', 4, '3C6BE8', '1B3796', 'barred', '#c:gems/sapphire', 'lapis+quartz')
core('peridot', 'Peridot', 4, '9BCB4A', '5D8A22', 'barred', '#c:gems/peridot', 'slime+quartz')
core('manasteel', 'Manasteel', 4, '3F8FE8', '1D55A8', 'ringed', '#c:ingots/manasteel', 'iron+amethyst')
core('tungsten', 'Tungsten', 4, '4C5250', '2E3332', 'barred', '#c:ingots/tungsten', 'iron+obsidian')
core('titanium', 'Titanium', 4, 'B9BECB', '8086A0', 'barred', '#c:ingots/titanium', 'iron+quartz')
core('platinum', 'Platinum', 4, 'CDEFF7', '8FC3D6', 'ringed', '#c:ingots/platinum', 'gold+glass')
core('crude_oil', 'Crude Oil', 4, '1E1A1A', '4B3B52', 'plain', ['~#c:crude_oil*250', '~#c:oil*250'], 'ink+lava')
core('breeze', 'Breeze', 4, 'B9C4EE', '7C86C9', 'barred', 'minecraft:breeze_rod', 'glowstone+snow')
core('crying_obsidian', 'Crying Obsidian', 4, '2A1150', '8F3CF0', 'speckled', 'minecraft:crying_obsidian', 'obsidian+glowstone')
core('sculk', 'Sculk', 4, '0C2F3A', '1FA3A8', 'speckled', 'minecraft:sculk', 'soul_sand+experience')
core('nautilus', 'Nautilus', 4, 'D8C7B8', '9A6F5C', 'ringed', 'minecraft:nautilus_shell', 'sea_crystal+bone')
core('scute', 'Scute', 4, '4FB84A', '256B2A', 'barred', 'minecraft:scute', 'kelp+emerald')
core('turtle_scute', 'Turtle Scute', 4, '4FB84A', '256B2A', 'barred', 'minecraft:turtle_scute', 'kelp+emerald')
core('mana_pearl', 'Mana Pearl', 4, '59B7F0', '2466B0', 'ringed', 'botania:mana_pearl', 'ender+lapis')
core('mana_diamond', 'Mana Diamond', 4, '6BE0F5', '2E8FD0', 'barred', 'botania:mana_diamond', 'diamond+lapis')
core('flux_dust', 'Flux Dust', 4, '8A1F2B', '3E0A12', 'speckled', 'fluxnetworks:flux_dust', 'obsidian+redstone')
core('energized_steel', 'Energized Steel', 4, 'E9C27A', 'A87A30', 'ringed', 'powah:steel_energized', 'iron+gold')
core('blazing_crystal', 'Blazing Crystal', 4, 'F5B642', 'C9641A', 'speckled', 'powah:crystal_blazing', 'blaze+quartz')
core('queens_slime', "Queen's Slime", 4, '3FA85A', '1E5E34', 'ringed', '#c:ingots/queens_slime', ['slime+cobalt', 'slime+gold'])
core('soularium', 'Soularium', 4, '6A4A2F', '3C2817', 'barred', '#c:ingots/soularium', 'soul_sand+gold')
core('dark_steel', 'Dark Steel', 4, '45414D', '26232C', 'barred', '#c:ingots/dark_steel', 'iron+obsidian')

# ---- Tier 5: Adamas
core('netherite', 'Netherite', 5, '4D4648', '2C2629', 'barred', 'minecraft:netherite_scrap', 'diamond+netherrack')
core('nether_star', 'Nether Star', 5, 'F4F7E6', 'B9D3E6', 'speckled', 'minecraft:nether_star', 'ghast+blaze', .08)
core('shulker', 'Shulker', 5, '9A6D9A', 'E4E0B8', 'ringed', 'minecraft:shulker_shell', 'chorus+ender')
core('dragon', "Dragon's Breath", 5, '1C171F', 'D65BE0', 'speckled', 'minecraft:dragon_breath', 'end_stone+obsidian')
core('echo', 'Echo', 5, '0F3A44', '2BC4C9', 'speckled', 'minecraft:echo_shard', 'ender+soul_sand')
core('manyullyn', 'Manyullyn', 5, '9A5FD0', '5A2F8C', 'barred', '#c:ingots/manyullyn', ['cobalt+netherite', 'diamond+netherite'])
core('terrasteel', 'Terrasteel', 5, '56C72E', '2C7A14', 'ringed', '#c:ingots/terrasteel', ['manasteel+diamond', 'iron+emerald'])
core('elementium', 'Elementium', 5, 'F28AC9', 'C2529A', 'ringed', '#c:ingots/elementium', ['manasteel+emerald', 'iron+emerald'])
core('draconium', 'Draconium', 5, '7A3FD0', '3D1A78', 'speckled', ['#c:ingots/draconium', '#c:dusts/draconium'], 'ender+diamond')
core('iridium', 'Iridium', 5, 'E6EAF7', 'AAB4DB', 'barred', '#c:ingots/iridium', 'diamond+gold')
core('niotic', 'Niotic Crystal', 5, '39D3E0', '14798A', 'barred', 'powah:crystal_niotic', 'diamond+blaze')
core('polonium', 'Polonium', 5, '2FB8A0', '125C52', 'speckled', 'mekanism:pellet_polonium', ['uranium+diamond', 'emerald+diamond'])
core('heart_of_sea', 'Heart of the Sea', 5, '1F6FB0', '7FD8E8', 'ringed', 'minecraft:heart_of_the_sea', 'nautilus+ender')
core('wither_rose', 'Wither Rose', 5, '2A2B22', '14150F', 'plain', 'minecraft:wither_rose', 'ghast+chorus')

# ---- Cuboid Outpost: the pack's own metals, in the order the pack unlocks them, and what its other mods add.
core('silica', 'Silica Dust', 2, 'C0B3A6', 'A49383', 'speckled', ['cuboidmod:silica_dust*2', '#c:dusts/silica*2'], 'sand+cobblestone')
core('cellulose', 'Cellulose', 2, 'F0E6F4', 'BCACC9', 'speckled', 'cuboidmod:cellulose', 'wood+water')
core('protein_paste', 'Protein Paste', 2, '846463', '5B4B6D', 'plain', 'cuboidmod:protein_paste', 'water+bone')
core('protein_fiber', 'Protein Fiber', 2, 'D1BDB3', 'A68F7F', 'barred', 'cuboidmod:protein_fiber', 'protein_paste+string')
core('jasper', 'Jasper', 2, 'A34A3A', '6E2A22', 'speckled', 'quark:jasper', 'granite+clay')
core('coal_coke', 'Coal Coke', 3, '6A6A74', '3B3B44', 'speckled', ['immersiveengineering:coal_coke', '#c:coal_coke'], 'coal+brick')
core('carbon_nanotube', 'Carbon Nanotube', 3, '606060', '2E2E33', 'barred', 'cuboidmod:carbon_nanotube', 'coal+cellulose')
core('notsogudium', 'Notsogudium', 3, '8CABB2', '56707A', 'ringed', '#c:ingots/notsogudium', 'iron+silica')
core('black_iron', 'Black Iron', 3, '3A3A40', '1E1E24', 'barred', 'extendedcrafting:black_iron_ingot', 'iron+ink')
core('enriched_iron', 'Quartz Enriched Iron', 3, 'D9D2CE', '9F8F88', 'speckled', 'refinedstorage:quartz_enriched_iron', 'iron+quartz')
core('dry_rubber', 'Dry Rubber', 3, '3B3734', '1F1C1B', 'plain', 'industrialforegoing:dryrubber', 'wood+slime')
core('witch_water', 'Witch Water', 3, '4A1C6E', '7E43A8', 'barred', '~exnihilosequentia:witch_water*1000', 'soul_sand+water')
core('kudbebedda', 'Kudbebedda', 4, '7DB4B6', '3F7276', 'ringed', '#c:ingots/kudbebedda', 'notsogudium+redstone')
core('notarfbadium', 'Notarfbadium', 4, '6DB899', '35705A', 'ringed', '#c:ingots/notarfbadium', 'kudbebedda+gold')
core('redstone_ingot', 'Redstone Ingot', 4, 'D42A1A', '7A0F08', 'barred', 'extendedcrafting:redstone_ingot', 'iron+redstone')
core('ender_ingot', 'Ender Ingot', 4, '2F8F7C', '0F4A40', 'barred', 'extendedcrafting:ender_ingot', 'iron+ender')
core('luminessence', 'Luminessence', 4, 'FFF0A0', 'E0B840', 'speckled', 'extendedcrafting:luminessence', 'glowstone+gunpowder')
core('pink_slime', 'Pink Slime', 4, 'F08ACB', 'B84E96', 'plain', 'industrialforegoing:pink_slime', 'slime+experience')
core('lithium', 'Lithium', 4, 'D8D2C4', 'A0502E', 'speckled', '#c:dusts/lithium', 'salt+redstone')
core('wikidium', 'Wikidium', 5, '59B57D', '2A6643', 'ringed', '#c:ingots/wikidium', 'notarfbadium+diamond')
core('thatldu', 'Thatldu', 5, '41B55C', '1C5A2C', 'ringed', '#c:ingots/thatldu', 'wikidium+ender', .08)
core('crystaltine', 'Crystaltine', 5, 'A8F0F4', '4FA8C0', 'barred', 'extendedcrafting:crystaltine_ingot', 'diamond+lapis')
core('spirited', 'Spirited Crystal', 5, 'A8E03A', '5A8A14', 'barred', 'powah:crystal_spirited', 'emerald+blaze')

# How many the Core Condenser needs, where the tier's own number (2048, 1024, 512, 128, 32) would be too much.
CONDENSE = {'thatldu': 64, 'wikidium': 64, 'nether_star': 8, 'heart_of_sea': 8, 'shulker': 16, 'netherite': 16, 'echo': 16, 'wither_rose': 16, 'experience': 64, 'nautilus': 32, 'sponge': 64, 'rabbit_foot': 64, 'phantom': 128}

RUN_TICKS = {'nether_star': 24000, 'netherite': 6000, 'terrasteel': 6000, 'shulker': 4800, 'manyullyn': 4800, 'cobblestone': 300, 'dirt': 300, 'sand': 300, 'water': 600}


def pattern_json(b, common):
    def product(s):
        s, _, n = s.partition('*')
        fluid, s = s.startswith('~'), s.lstrip('~').replace('#c:', f'#{common}:')
        kind = ('fluid_tag' if fluid else 'tag') if s.startswith('#') else ('fluid' if fluid else 'item')
        return {kind: s.lstrip('#'), **({('amount' if fluid else 'count'): int(n)} if n else {})}

    out = {'tier': b.tier, 'primary': '#' + b.primary, 'accent': '#' + b.accent, 'style': b.style}
    if b.makes:
        out['produces'] = [product(x) for x in b.makes] if isinstance(b.makes, list) else product(b.makes)
    if b.id in RUN_TICKS:
        out['ticks'] = RUN_TICKS[b.id]
    if b.id in CONDENSE:
        out['condense'] = CONDENSE[b.id]
    src = b.source
    if isinstance(src, str) and src.startswith('8 '):
        item = src[2:].replace('#c:', f'#{common}:')
        out['foundation'] = {('tag' if item.startswith('#') else 'item'): item.lstrip('#')}
    elif src:
        pairs = [['ergon:' + p for p in s.split('+')] for s in (src if isinstance(src, list) else [src])]
        out['parents'] = pairs if len(pairs) > 1 else pairs[0]
        out['chance'] = b.chance
    return out


def check():
    """Every parent must exist and never be a higher tier than its child."""
    by_id = {b.id: b for b in PATTERNS}
    assert len(by_id) == len(PATTERNS), 'duplicate id'
    for b in PATTERNS:
        for s in (b.source if isinstance(b.source, list) else [b.source or '']):
            for p in s.split('+') if '+' in s else []:
                assert p in by_id, f'{b.id}: unknown parent {p}'
                assert by_id[p].tier <= b.tier, f'{b.id}: parent {p} is a higher tier'


check()
