"""Language files, recipes, loot tables, tags, advancements and sound list. Run: python tools/make_data.py"""
import json
import os
import shutil

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
A = os.path.join(ROOT, "src", "main", "resources", "assets", "thieves_tides")
D = os.path.join(ROOT, "src", "main", "resources", "data", "thieves_tides")
DATA = os.path.join(ROOT, "src", "main", "resources", "data")
M = "thieves_tides:"


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)


# ------------------------------------------------------------------ language (key: (english, french))
L = {
    "itemGroup.thieves_tides": ("Thieves of the Tides", "Thieves of the Tides"),
    "entity.thieves_tides.pirate": ("Pirate", "Pirate"),
    "entity.thieves_tides.pirate_gunner": ("Pirate Gunner", "Pirate tireur"),
    "entity.thieves_tides.pirate_captain": ("Pirate Captain", "Capitaine pirate"),
    "entity.thieves_tides.pirate_captain.named": ("Captain %s", "Capitaine %s"),
    "entity.thieves_tides.grand_corsair": ("Grand Corsair", "Grand Corsaire"),
    "entity.thieves_tides.grand_corsair.named": ("Grand Corsair %s", "Grand Corsaire %s"),
    "entity.thieves_tides.marine": ("Navy Rifleman", "Fusilier de la Marine"),
    "entity.thieves_tides.navy_swordsman": ("Navy Swordsman", "Sabreur de la Marine"),
    "entity.thieves_tides.navy_officer": ("Navy Officer", "Officier de la Marine"),
    "entity.thieves_tides.navy_commander": ("Navy Commander", "Commandant de la Marine"),
    "entity.thieves_tides.merchant": ("Sea Merchant", "Marchand des mers"),
    "entity.thieves_tides.cannonball": ("Cannonball", "Boulet de canon"),
    "entity.thieves_tides.musket_ball": ("Musket Ball", "Balle de mousquet"),
    "entity.thieves_tides.pirate_sloop": ("Pirate Sloop", "Sloop pirate"),
    "entity.thieves_tides.pirate_brig": ("Pirate Brig", "Brick pirate"),
    "entity.thieves_tides.pirate_frigate": ("Pirate Frigate", "Frégate pirate"),
    "entity.thieves_tides.pirate_man_of_war": ("Grand Corsair's Man-of-War", "Vaisseau de guerre du Grand Corsaire"),
    "entity.thieves_tides.sea_lord_ship": ("Flagship of the Lord of the Seas", "Vaisseau amiral du Seigneur des Mers"),
    "item.thieves_tides.lord_trident": ("Trident of the Drowned Crown", "Trident de la Couronne engloutie"),
    "item.thieves_tides.lord_hat": ("Tricorne of the Lord of the Seas", "Tricorne du Seigneur des Mers"),
    "item.thieves_tides.lord_hat.tip": ("He had taken the whole world. Now it is yours to wear.", "Il avait conquis le monde entier. À toi de le porter."),
    "advancements.thieves_tides.lord_flagship.title": ("The Flagship", "Le Vaisseau amiral"),
    "advancements.thieves_tides.lord_hunted.title": ("Hunted", "Traqué"),
    "advancements.thieves_tides.lord_hunted.description": ("Kill Copix and draw the wrath of the Lord of the Seas upon you", "Tue Copix et attire sur toi la colère du Seigneur des Mers"),
    "advancements.thieves_tides.lord_found.title": ("He Found You", "Il t'a trouvé"),
    "advancements.thieves_tides.lord_found.description": ("Stay too long at sea while the Lord of the Seas hunts you", "Reste trop longtemps en mer pendant que le Seigneur des Mers te traque"),
    "advancements.thieves_tides.lord_escaped.title": ("Lost in the Fog", "Perdu dans la brume"),
    "advancements.thieves_tides.lord_escaped.description": ("Shake off the flagship of the Lord of the Seas sent after you", "Sème le vaisseau du Seigneur des Mers lancé à ta poursuite"),
    "advancements.thieves_tides.tavern_furniture.title": ("Make Yourself at Home", "Fais comme chez toi"),
    "advancements.thieves_tides.tavern_furniture.description": ("Make a piece of tavern furniture: a table, a chair, a bench or a bar stool", "Fabrique un meuble de taverne : une table, une chaise, un banc ou un tabouret de bar"),
    "advancements.thieves_tides.grand_piano.title": ("The Maestro", "Le Maestro"),
    "advancements.thieves_tides.grand_piano.description": ("Make a grand piano for your own cabaret", "Fabrique un piano à queue pour ton propre cabaret"),
    "advancements.thieves_tides.copix_throne.title": ("Usurper", "Usurpateur"),
    "advancements.thieves_tides.copix_throne.description": ("Take Copix's throne for yourself", "Prends le trône de Copix pour toi"),
    "commands.thieves_tides.sealord.hunt": ("Marked by the Lord: 10 more seconds at sea and he comes", "Marqué par le Seigneur : encore 10 secondes en mer et il arrive"),
    "message.thieves_tides.lord_hunt.marked": ("☠ Copix has fallen... The Lord of the Seas felt the death of his right hand. He will try to hunt you down: do not stay too long at sea.",
                                               "☠ Copix est tombé… Le Seigneur des Mers a senti la mort de son bras droit. Il va essayer de vous traquer : ne restez pas trop longtemps en mer."),
    "message.thieves_tides.lord_hunt.warning": ("A cold fog rises from the water... The Lord of the Seas is looking for you. Make for dry land.",
                                                "Une brume froide monte de l'eau… Le Seigneur des Mers vous cherche. Regagnez la terre ferme."),
    "message.thieves_tides.lord_hunt.found": ("☠ The Lord of the Seas has found you! His ship looms out of the fog.",
                                              "☠ Le Seigneur des Mers vous a trouvé ! Son vaisseau surgit de la brume."),
    "message.thieves_tides.lord_hunt.lost": ("The Lord of the Seas has lost your trail... this time.", "Le Seigneur des Mers a perdu votre trace… pour cette fois."),
    "message.thieves_tides.lord_hunt.over": ("The hunt is over: the Lord of the Seas will never come looking for you again.",
                                             "La traque est finie : le Seigneur des Mers ne viendra plus jamais vous chercher."),
    "advancements.thieves_tides.lord_flagship.description": ("Set foot aboard the flagship of the Lord of the Seas", "Pose le pied à bord du vaisseau amiral du Seigneur des Mers"),
    "advancements.thieves_tides.lord_duel.title": ("Crossing Blades", "Croiser le fer"),
    "advancements.thieves_tides.lord_duel.description": ("Fight the Lord of the Seas", "Affronte le Seigneur des Mers"),
    "advancements.thieves_tides.lord_drowned.title": ("Swallowed by the Sea", "Englouti"),
    "advancements.thieves_tides.lord_drowned.description": ("Fall to the Lord of the Seas", "Tombe sous la lame du Seigneur des Mers"),
    "advancements.thieves_tides.lord_rum.title": ("He Can Hold His Drink", "Il a de la descente"),
    "advancements.thieves_tides.lord_rum.description": ("Watch the Lord of the Seas empty a whole barrel of rum", "Regarde le Seigneur des Mers vider un tonneau de rhum entier"),
    "advancements.thieves_tides.lord_slain.title": ("The Lord Has Fallen", "Le Seigneur est tombé"),
    "advancements.thieves_tides.lord_slain.description": ("Kill the Lord of the Seas", "Tue le Seigneur des Mers"),
    "advancements.thieves_tides.lord_crown.title": ("Crown of the Seas", "La couronne des mers"),
    "advancements.thieves_tides.lord_crown.description": ("Take the tricorne of the Lord of the Seas", "Récupère le tricorne du Seigneur des Mers"),
    "advancements.thieves_tides.lord_hoard.title": ("The Conqueror's Hoard", "Le trésor du conquérant"),
    "advancements.thieves_tides.lord_hoard.description": ("Break off a piece of the treasure in his hold", "Arrache un morceau du trésor de sa cale"),
    "advancements.thieves_tides.lord_sunk.title": ("To the Bottom", "Par le fond"),
    "advancements.thieves_tides.lord_sunk.description": ("Sink the flagship of the Lord of the Seas", "Coule le vaisseau amiral du Seigneur des Mers"),
    "advancements.thieves_tides.lord_captured.title": ("The Conqueror's Ship", "Le navire du conquérant"),
    "advancements.thieves_tides.lord_captured.description": ("Capture the flagship of the Lord of the Seas", "Capture le vaisseau amiral du Seigneur des Mers"),
    "item.thieves_tides.lord_blade": ("Blade of the Last Conquest", "Lame de la Dernière Conquête"),
    "commands.thieves_tides.sealord.ship": ("The Lord of the Seas' flagship rises from the deep.", "Le vaisseau amiral du Seigneur des Mers surgit des profondeurs."),
    "commands.thieves_tides.sealord.ship_none": ("No open sea deep enough nearby (she draws 10 blocks of water).", "Pas de mer assez profonde à proximité (il lui faut 10 blocs d'eau sous la coque)."),
    "entity.thieves_tides.merchant_ship": ("Merchant Ship", "Navire marchand"),
    "entity.thieves_tides.navy_frigate": ("Navy Frigate", "Frégate de la Marine"),
    "entity.thieves_tides.navy_man_of_war": ("Navy Ship of the Line", "Vaisseau de ligne de la Marine"),
    "block.thieves_tides.pirate_cannon": ("Cannon", "Canon"),
    "block.thieves_tides.ship_wheel": ("Ship's Wheel", "Barre de navire"),
    "block.thieves_tides.lord_wheel": ("Wheel of the Lord of the Seas", "Barre du Seigneur des Mers"),
    "block.thieves_tides.war_table": ("War Table", "Table de commandement"),
    "item.thieves_tides.cannonball": ("Cannonball", "Boulet de canon"),
    "item.thieves_tides.basalt_cannonball": ("Basalt Cannonball", "Boulet de basalte"),
    "item.thieves_tides.basalt_cannonball.tip1": ("Ammunition for every cannon, with gunpowder: twice the damage of a Cannonball, and it sets ships and crews on fire.",
                                                  "Munition de tous les canons, avec de la poudre : deux fois les dégâts d'un boulet de canon, et il met le feu aux navires et aux équipages."),
    "item.thieves_tides.basalt_cannonball.tip2": ("At the gun of a sailing ship, hold it in your off hand to fire it first.", "Au canon d'un navire en route, tiens-le dans la main gauche pour le tirer en premier."),
    "item.thieves_tides.crescent_sails": ("Crescent Sails", "Voiles du Croissant"),
    "item.thieves_tides.crescent_sails.tip1": ("Right-click the wheel of a ship you captured, at anchor, to sew them on.", "Clic droit sur la barre d'un navire que tu as capturé, à l'ancre, pour les coudre."),
    "item.thieves_tides.crescent_sails.tip2": ("She sails 30 % faster, and a headwind no longer slows her down.", "Il file 30 % plus vite, et le vent de face ne le ralentit plus."),
    "item.thieves_tides.crescent_sails.tip3": ("Sewn for good: if she sinks, they go down with her.", "Cousues pour de bon : s'il coule, elles coulent avec lui."),
    "message.thieves_tides.crescent_sewn": ("☾ Crescent Sails hoisted: she sails 30 % faster, whatever the wind. Take the helm!", "☾ Voiles du Croissant hissées : il file 30 % plus vite, quel que soit le vent. Prends la barre !"),
    "message.thieves_tides.crescent_already": ("She already wears Crescent Sails", "Il porte déjà des Voiles du Croissant"),
    "advancements.thieves_tides.basalt_shot.title": ("Behemoon's Own Fire", "Le feu de Béhémoon"),
    "advancements.thieves_tides.basalt_shot.description": ("Fire a Basalt Cannonball", "Tire un boulet de basalte"),
    "advancements.thieves_tides.crescent_sails.title": ("Moonlit Canvas", "La toile au clair de lune"),
    "advancements.thieves_tides.crescent_sails.description": ("Sew Crescent Sails on your own ship", "Couds des Voiles du Croissant sur ton propre navire"),
    "item.thieves_tides.doubloon": ("Doubloon", "Doublon"),
    "item.thieves_tides.rum": ("Rum", "Rhum"),
    "item.thieves_tides.pirate_saber": ("Pirate Saber", "Sabre de pirate"),
    "item.thieves_tides.captain_saber": ("Captain's Saber", "Sabre de capitaine"),
    "item.thieves_tides.navy_cutlass": ("Navy Cutlass", "Sabre d'abordage de la Marine"),
    "item.thieves_tides.great_saber": ("Officer's Great Saber", "Grand sabre d'officier"),
    "item.thieves_tides.flintlock_pistol": ("Flintlock Pistol", "Pistolet à silex"),
    "item.thieves_tides.musket": ("Musket", "Mousquet"),
    "item.thieves_tides.flintlock_pistol.tooltip": ("%s damage · 1 gunpowder per shot · reload %s s", "%s dégâts · 1 poudre à canon par tir · rechargement %s s"),
    "item.thieves_tides.captain_medallion": ("Captain's Medallion", "Médaillon de capitaine"),
    "item.thieves_tides.captain_medallion.owner": ("Taken from %s", "Pris à %s"),
    "item.thieves_tides.captain_medallion.bounty": ("★ Wanted by the Navy: bounty!", "★ Recherché par la Marine : prime !"),
    "item.thieves_tides.captain_medallion.hint": ("Hand it to a Navy officer", "À remettre à un officier de la Marine"),
    "item.thieves_tides.wanted_poster": ("Wanted Poster", "Avis de recherche"),
    "item.thieves_tides.wanted_poster.blank": ("Right-click to read the name of the wanted captain", "Clic droit pour lire le nom du capitaine recherché"),
    "item.thieves_tides.wanted_poster.target": ("WANTED: Captain %s", "RECHERCHÉ : Capitaine %s"),
    "item.thieves_tides.wanted_poster.coords": ("Last seen near X %s, Z %s", "Aperçu près de X %s, Z %s"),
    "item.thieves_tides.wanted_poster.hint": ("Bring his medallion back to the Navy", "Rapporte son médaillon à la Marine"),
    "item.thieves_tides.navy_contract": ("Navy Contract", "Contrat de la Marine"),
    "item.thieves_tides.navy_contract.named": ("Contract: %s", "Contrat : %s"),
    "item.thieves_tides.navy_contract.progress": ("Progress: %s / %s", "Avancement : %s / %s"),
    "item.thieves_tides.navy_contract.reward": ("Reward: %s doubloons and more", "Récompense : %s doublons et plus"),
    "item.thieves_tides.navy_contract.hint": ("Keep it on you while you do the job", "Garde-le sur toi pendant la mission"),
    "item.thieves_tides.navy_contract.done": ("Done! Bring it back to a Navy officer", "Terminé ! Rapporte-le à un officier de la Marine"),
    "item.thieves_tides.pirate_spawn_egg": ("Pirate Spawn Egg", "Œuf d'apparition de pirate"),
    "item.thieves_tides.pirate_gunner_spawn_egg": ("Pirate Gunner Spawn Egg", "Œuf d'apparition de pirate tireur"),
    "item.thieves_tides.pirate_captain_spawn_egg": ("Pirate Captain Spawn Egg", "Œuf d'apparition de capitaine pirate"),
    "item.thieves_tides.grand_corsair_spawn_egg": ("Grand Corsair Spawn Egg", "Œuf d'apparition de Grand Corsaire"),
    "item.thieves_tides.marine_spawn_egg": ("Navy Rifleman Spawn Egg", "Œuf d'apparition de fusilier de la Marine"),
    "item.thieves_tides.navy_swordsman_spawn_egg": ("Navy Swordsman Spawn Egg", "Œuf d'apparition de sabreur de la Marine"),
    "item.thieves_tides.navy_officer_spawn_egg": ("Navy Officer Spawn Egg", "Œuf d'apparition d'officier de la Marine"),
    "item.thieves_tides.navy_commander_spawn_egg": ("Navy Commander Spawn Egg", "Œuf d'apparition de commandant de la Marine"),
    "item.thieves_tides.merchant_spawn_egg": ("Sea Merchant Spawn Egg", "Œuf d'apparition de marchand des mers"),
    "contract.thieves_tides.pirates": ("Clear the Coast", "Nettoyer la côte"),
    "contract.thieves_tides.pirates.desc": ("Kill 10 pirates", "Tuer 10 pirates"),
    "contract.thieves_tides.fleet": ("Scourge of the Pirates", "Fléau des pirates"),
    "contract.thieves_tides.fleet.desc": ("Kill 25 pirates", "Tuer 25 pirates"),
    "contract.thieves_tides.captain": ("Bring Down a Captain", "Abattre un capitaine"),
    "contract.thieves_tides.captain.desc": ("Kill a pirate captain", "Tuer un capitaine pirate"),
    "contract.thieves_tides.ship": ("Send Her to the Bottom", "Par le fond"),
    "contract.thieves_tides.ship.desc": ("Sink or capture a pirate ship", "Couler ou capturer un navire pirate"),
    "contract.thieves_tides.corsair": ("The Grand Corsair", "Le Grand Corsaire"),
    "contract.thieves_tides.corsair.desc": ("Kill a Grand Corsair", "Tuer un Grand Corsaire"),
    "trade.thieves_tides.armory": ("Arms Merchant", "Marchand d'armes"),
    "trade.thieves_tides.provisions": ("Provisions Merchant", "Marchand de vivres"),
    "trade.thieves_tides.exotic": ("Curiosities Merchant", "Marchand de curiosités"),
    "trade.thieves_tides.materials": ("Metals Merchant", "Marchand de métaux"),
    "trade.thieves_tides.shipwright": ("Shipwright", "Marchand de marine"),
    "message.thieves_tides.raid": ("☠ Pirates are landing!", "☠ Les pirates débarquent !"),
    "message.thieves_tides.raid_ship": ("☠ Sail on the horizon: %s! The pirates are coming for you!", "☠ Voile à l'horizon : %s ! Les pirates viennent pour toi !"),
    "message.thieves_tides.escaped": ("☠ The pirates got away with their loot...", "☠ Les pirates ont filé avec leur butin..."),
    "message.thieves_tides.grudge.1": ("☠ The pirates hold a grudge against you! (grudge 1/5) They will remember your face...", "☠ Les pirates ont une dent contre toi ! (rancune 1/5) Ils se souviendront de ton visage..."),
    "message.thieves_tides.grudge.2": ("☠ Grudge 2/5: your name is spreading among the pirates, brigs are hunting you!", "☠ Rancune 2/5 : ton nom circule chez les pirates, des bricks te traquent !"),
    "message.thieves_tides.grudge.3": ("☠ Grudge 3/5: the captains want your head, frigates are after you!", "☠ Rancune 3/5 : les capitaines veulent ta tête, des frégates sont à tes trousses !"),
    "message.thieves_tides.grudge.4": ("☠ Grudge 4/5: the whole brotherhood is hunting you!", "☠ Rancune 4/5 : toute la confrérie pirate te traque !"),
    "message.thieves_tides.grudge.5": ("☠ Grudge 5/5: the Grand Corsairs are bringing their men-of-war for you!", "☠ Rancune 5/5 : les Grands Corsaires amènent leurs vaisseaux de guerre pour toi !"),
    "message.thieves_tides.grudge.forgotten": ("The pirates have forgotten about you... for now.", "Les pirates t'ont oublié... pour l'instant."),
    "message.thieves_tides.hunter": ("⚓ Ship approaching: %s! The pirates have a bone to pick with you!", "⚓ Navire en approche : %s ! Les pirates ont une dent contre toi !"),
    "message.thieves_tides.sunk": ("⚓ Ship sunk: %s!", "⚓ Navire coulé : %s !"),
    "message.thieves_tides.captured": ("⚓ Ship captured: %s! She is yours.", "⚓ Navire capturé : %s ! Il est à toi."),
    "message.thieves_tides.boarding": ("⚔ %s drops anchor: prepare to be boarded!", "⚔ %s jette l'ancre : à l'abordage !"),
    "message.thieves_tides.ship_solid": ("This ship holds firm: only her cannons can be taken off.", "Ce navire est solide : seuls ses canons peuvent être démontés."),
    "message.thieves_tides.ship_no_build": ("You cannot build on a ship that will sail away.", "Impossible de construire sur un navire qui va reprendre la mer."),
    "message.thieves_tides.prisoners": ("Cries rise from the hold: prisoners are locked in the brig!", "Des cris montent de la cale : des prisonniers sont enfermés au cachot !"),
    "message.thieves_tides.cannot_anchor": ("No room to drop anchor here.", "Pas assez de place pour jeter l'ancre ici."),
    "message.thieves_tides.anchored": ("⚓ %s drops anchor. You may come aboard.", "⚓ %s jette l'ancre. Tu peux monter à bord."),
    "message.thieves_tides.navy_angry": ("The Navy will not forget this attack!", "La Marine n'oubliera pas cette attaque !"),
    "message.thieves_tides.merchant_angry": ("The merchants flee and won't trade with you anymore!", "Les marchands fuient et ne commerceront plus avec toi !"),
    "message.thieves_tides.navy_welcome": ("\"Welcome, sailor. Take a contract, do the job and come back for your pay. We also pay for the medallions of pirate captains.\"",
                                           "« Bienvenue, matelot. Prends un contrat, fais le travail et reviens toucher ta solde. Nous payons aussi les médaillons des capitaines pirates. »"),
    "message.thieves_tides.bounty_paid": ("★ Bounty paid for %s! The Navy thanks you.", "★ Prime versée pour %s ! La Marine te remercie."),
    "message.thieves_tides.medallion_paid": ("The Navy pays you for the medallion of %s.", "La Marine te paie pour le médaillon de %s."),
    "message.thieves_tides.poster.assigned": ("☠ WANTED: Captain %s", "☠ RECHERCHÉ : Capitaine %s"),
    "message.thieves_tides.poster.island": ("He hides on a pirate island near X %s, Z %s (%s).", "Il se cache sur une île pirate près de X %s, Z %s (%s)."),
    "message.thieves_tides.poster.sea": ("His ship was spotted near X %s, Z %s (%s).", "Son navire a été aperçu près de X %s, Z %s (%s)."),
    "message.thieves_tides.poster.where": ("Captain %s: X %s, Z %s — %s blocks, %s.", "Capitaine %s : X %s, Z %s — %s blocs, %s."),
    "message.thieves_tides.poster.found": ("☠ Captain %s is here! Bring back his medallion!", "☠ Le Capitaine %s est là ! Rapporte son médaillon !"),
    "message.thieves_tides.contract.progress": ("%s: %s / %s", "%s : %s / %s"),
    "message.thieves_tides.contract.done": ("★ Contract fulfilled: %s! Bring it back to a Navy officer.", "★ Contrat rempli : %s ! Rapporte-le à un officier de la Marine."),
    "message.thieves_tides.contract.paid": ("★ The Navy pays you for the contract: %s.", "★ La Marine te paie pour le contrat : %s."),
    "message.thieves_tides.cannon.empty": ("Empty cannon: load gunpowder, then a cannonball", "Canon vide : charge de la poudre à canon, puis un boulet"),
    "message.thieves_tides.cannon.powder": ("Powder loaded. Now a cannonball!", "Poudre chargée. Maintenant un boulet !"),
    "message.thieves_tides.cannon.has_powder": ("The powder is already in", "La poudre est déjà chargée"),
    "message.thieves_tides.cannon.need_powder": ("Load gunpowder first", "Charge d'abord la poudre à canon"),
    "message.thieves_tides.cannon.need_ball": ("Powder loaded: a cannonball is missing", "Poudre chargée : il manque un boulet"),
    "message.thieves_tides.ship_yours": ("She is yours now: right-click her wheel to weigh anchor and sail her.",
                                         "Il est à vous : clic droit sur la barre pour lever l'ancre et prendre la mer."),
    "message.thieves_tides.not_your_ship": ("This is not your ship", "Ce n'est pas votre navire"),
    "message.thieves_tides.helm_help": ("At the helm: forward/back trim the sails, left/right turn the wheel, sneak to let go and drop anchor here.",
                                        "À la barre : avancer/reculer règle les voiles, gauche/droite tourne la barre, s'accroupir lâche la barre et jette l'ancre ici."),
    "message.thieves_tides.helm_status": ("Sails %s%%", "Voiles %s %%"),
    "key.categories.thieves_tides": ("Thieves of the Tides", "Thieves of the Tides"),
    "key.thieves_tides.next_gun": ("Next gun (captured ship)", "Canon suivant (navire capturé)"),
    "message.thieves_tides.gun_number": ("Gun %s of %s", "Canon %s sur %s"),
    "message.thieves_tides.gun_wrong_side": ("This gun fires over her side: look out to sea", "Ce canon tire par le flanc : visez vers la mer"),
    "message.thieves_tides.gun_need_ammo": ("You need gunpowder and a cannonball", "Il vous faut de la poudre et un boulet"),
    "message.thieves_tides.gunner_help": ("At a gun: left click fires (gunpowder + cannonball, 2 s), Ctrl goes to the next gun, sneak to leave.",
                                          "Au canon : clic gauche pour tirer (poudre + boulet, 2 s), Ctrl pour changer de canon, s'accroupir pour quitter."),
    "entity.thieves_tides.bounty": (" · Bounty: %s doubloons", " · Prime : %s doublons"),
    "message.thieves_tides.cannon.cooling": ("The barrel is still hot: reload in %s s", "Le fût est encore brûlant : rechargement dans %s s"),
    "message.thieves_tides.cannon.loaded": ("Cannon loaded! Right-click it to man it, then aim and left-click to fire", "Canon chargé ! Clic droit pour le servir, vise puis clic gauche pour tirer"),
    "message.thieves_tides.cannon.manned": ("You man the cannon: it follows your aim. Load it (gunpowder, then a ball), left-click to fire, sneak to leave", "Tu sers le canon : il suit ta visée. Charge-le (poudre puis boulet), clic gauche pour tirer, accroupis-toi pour le lâcher"),
    "message.thieves_tides.cannon.manned_ready": ("Cannon loaded: aim and left-click to fire! Sneak to leave", "Canon chargé : vise et clic gauche pour tirer ! Accroupis-toi pour le lâcher"),
    "item.thieves_tides.gun.controls": ("Hold right-click to aim, left-click while aiming to fire", "Clic droit maintenu : viser — clic gauche en visant : tirer"),
    "message.thieves_tides.cannon.guarded": ("This cannon is served by its crew!", "Ce canon est servi par son équipage !"),
    "message.thieves_tides.cannon.captured": ("Cannon captured: it is yours now", "Canon capturé : il est à toi maintenant"),
    "direction.thieves_tides.north": ("north", "nord"), "direction.thieves_tides.northeast": ("north-east", "nord-est"),
    "direction.thieves_tides.east": ("east", "est"), "direction.thieves_tides.southeast": ("south-east", "sud-est"),
    "direction.thieves_tides.south": ("south", "sud"), "direction.thieves_tides.southwest": ("south-west", "sud-ouest"),
    "direction.thieves_tides.west": ("west", "ouest"), "direction.thieves_tides.northwest": ("north-west", "nord-ouest"),
    "commands.thieves_tides.raid.success": ("The pirates are on their way!", "Les pirates sont en route !"),
    "commands.thieves_tides.raid.failure": ("The pirates cannot reach you here (or a ship is already coming).", "Les pirates ne peuvent pas t'atteindre ici (ou un navire arrive déjà)."),
    "commands.thieves_tides.ship.success": ("%s spawned.", "%s apparu."),
    "commands.thieves_tides.ship.failure": ("No open water deep enough there.", "Pas d'eau assez profonde à cet endroit."),
    "commands.thieves_tides.anchor.success": ("%s is dropping anchor.", "%s jette l'ancre."),
    "commands.thieves_tides.anchor.failure": ("No ship under sail nearby.", "Aucun navire sous voiles à proximité."),
    "commands.thieves_tides.grudge": ("Pirate grudge: %s / 100 points (level %s/5)", "Rancune des pirates : %s / 100 points (niveau %s/5)"),
    "subtitles.thieves_tides.cannon_fire": ("Cannon fires", "Tir de canon"),
    "subtitles.thieves_tides.pistol_shot": ("Pistol shot", "Coup de pistolet"),
    "subtitles.thieves_tides.musket_shot": ("Musket shot", "Coup de mousquet"),
    "subtitles.thieves_tides.raid_horn": ("Pirate horn", "Cor des pirates"),
    "subtitles.thieves_tides.war_drum": ("War drum", "Tambour de guerre"),
    "subtitles.thieves_tides.ship_bell": ("Ship's bell", "Cloche de navire"),
    "advancements.thieves_tides.root.title": ("Black Flag", "Pavillon noir"),
    "advancements.thieves_tides.root.description": ("Meet the pirates", "Rencontre les pirates"),
    "advancements.thieves_tides.land_ho.title": ("Land Ho!", "Terre en vue !"),
    "advancements.thieves_tides.land_ho.description": ("Set foot on a pirate island", "Pose le pied sur une île pirate"),
    "advancements.thieves_tides.mutiny.title": ("Mutiny!", "Mutinerie !"),
    "advancements.thieves_tides.mutiny.description": ("Defeat a pirate captain", "Bats un capitaine pirate"),
    "advancements.thieves_tides.repel_boarders.title": ("Repel Boarders!", "Repoussez l'abordage !"),
    "advancements.thieves_tides.repel_boarders.description": ("Kill a pirate raiding your coast", "Tue un pirate en plein raid"),
    "advancements.thieves_tides.yo_ho_ho.title": ("Yo Ho Ho", "Yo ho ho"),
    "advancements.thieves_tides.yo_ho_ho.description": ("Drink a bottle of rum", "Bois une bouteille de rhum"),
    "advancements.thieves_tides.artillery.title": ("Artillery", "Artillerie"),
    "advancements.thieves_tides.artillery.description": ("Get a cannon", "Obtiens un canon"),
    "advancements.thieves_tides.marked.title": ("Marked", "Homme à abattre"),
    "advancements.thieves_tides.marked.description": ("Make the pirates hold a grudge against you", "Pousse les pirates à avoir une dent contre toi"),
    "advancements.thieves_tides.most_wanted.title": ("Most Wanted", "Ennemi public n°1"),
    "advancements.thieves_tides.most_wanted.description": ("Reach grudge 5/5: the Grand Corsairs come for you", "Atteins la rancune 5/5 : les Grands Corsaires viennent pour toi"),
    "advancements.thieves_tides.sink_ship.title": ("Davy Jones' Locker", "Par le fond !"),
    "advancements.thieves_tides.sink_ship.description": ("Sink a pirate ship", "Coule un navire pirate"),
    "advancements.thieves_tides.capture_ship.title": ("Prize of War", "Prise de guerre"),
    "advancements.thieves_tides.capture_ship.description": ("Board a pirate ship and defeat her whole crew", "Aborde un navire pirate et bats tout son équipage"),
    "message.thieves_tides.scuttled": ("%s has been scuttled: she sinks with everything in her holds", "%s a été sabordé : il coule avec tout ce que contenaient ses cales"),
    "gui.thieves_tides.scuttle": ("Scuttle the ship", "Détruire le navire"),
    "gui.thieves_tides.scuttle.confirm": ("Click again to confirm", "Recliquer pour confirmer"),
    "gui.thieves_tides.scuttle.tooltip": ("Sinks your ship for good: no wreck, nothing left behind. The contents of her chests and barrels are lost; turrets on her decks come back to you.", "Coule ton navire pour de bon : aucune épave, aucune trace. Le contenu des coffres et tonneaux est perdu ; les tourelles du pont te sont rendues."),
    "item.thieves_tides.logbook": ("Captain's Logbook", "Journal de bord"),
    "item.thieves_tides.logbook.desc": ("Right click: your standing with the pirates and with the Navy", "Clic droit : ta réputation auprès des pirates et de la Marine"),
    "gui.thieves_tides.logbook": ("Captain's Logbook", "Journal de bord"),
    "gui.thieves_tides.logbook.pirates": ("☠ The Pirates", "☠ Les pirates"),
    "gui.thieves_tides.logbook.grudge": ("Grudge: %s/100 — %s (level %s/5)", "Rancune : %s/100 — %s (niveau %s/5)"),
    "gui.thieves_tides.logbook.raid.none": ("They don't hunt you: no raid will come.", "Ils ne te traquent pas : aucun raid ne viendra."),
    "gui.thieves_tides.logbook.raid.active": ("A raid is under way against you!", "Un raid est en cours contre toi !"),
    "gui.thieves_tides.logbook.raid.tier": ("They hold a grudge, but their raids only start at the Expert tier.", "Ils t'en veulent, mais leurs raids ne commencent qu'au palier Expert."),
    "gui.thieves_tides.logbook.raid.any": ("A raid may come at any moment.", "Un raid peut tomber à tout moment."),
    "gui.thieves_tides.logbook.raid.minutes": ("No raid for at least %s min.", "Pas de raid avant au moins %s min."),
    "gui.thieves_tides.logbook.navy": ("⚓ The Navy", "⚓ La Marine"),
    "gui.thieves_tides.logbook.standing": ("Standing: %s — %s", "Réputation : %s — %s"),
    "gui.thieves_tides.logbook.prices": ("Prices at the forts: %s%%", "Prix dans les forts : %s %%"),
    "gui.thieves_tides.logbook.prices.refused": ("The Navy refuses to trade with you.", "La Marine refuse de commercer avec toi."),
    "gui.thieves_tides.logbook.specials": ("Special contracts unlocked: %s/3", "Contrats spéciaux débloqués : %s/3"),
    "gui.thieves_tides.logbook.next": ("Next rank: %s at %s", "Grade suivant : %s à %s"),
    "gui.thieves_tides.logbook.hint": ("Sailors of the Navy (right click) and merchants (sneak + right click) will tell you what is said about you.",
                                       "Les marins de la Marine (clic droit) et les marchands (accroupi + clic droit) te diront ce qu'on raconte sur toi."),
    "grudge.thieves_tides.level.0": ("Unknown", "Inconnu"),
    "grudge.thieves_tides.level.1": ("Spotted", "Repéré"),
    "grudge.thieves_tides.level.2": ("Wanted", "Recherché"),
    "grudge.thieves_tides.level.3": ("Hunted", "Traqué"),
    "grudge.thieves_tides.level.4": ("Sworn Enemy", "Ennemi juré"),
    "grudge.thieves_tides.level.5": ("Public Enemy No. 1", "Ennemi public n°1"),
    "standing.thieves_tides.outlaw": ("Outlaw", "Hors-la-loi"),
    "standing.thieves_tides.suspect": ("Suspect", "Suspect"),
    "standing.thieves_tides.stranger": ("Stranger", "Inconnu"),
    "standing.thieves_tides.ally": ("Friend of the Navy", "Ami de la Marine"),
    "standing.thieves_tides.privateer": ("Privateer of the Crown", "Corsaire de la Couronne"),
    "standing.thieves_tides.hero": ("Hero of the Navy", "Héros de la Marine"),
    "message.thieves_tides.standing.up": ("⚓ The Navy holds you in higher regard: you are now %s!", "⚓ La Marine t'estime davantage : tu es maintenant %s !"),
    "message.thieves_tides.standing.down": ("⚓ Your name is falling with the Navy: you are now %s.", "⚓ Ta réputation baisse auprès de la Marine : tu es maintenant %s."),
    "message.thieves_tides.navy_refuses": ("\"The Navy does no business with outlaws. Bring me pirate medallions or finished contracts, and we'll talk.\"",
                                         "« La Marine ne traite pas avec les hors-la-loi. Rapporte-moi des médaillons pirates ou des contrats remplis, et on verra. »"),
    "message.thieves_tides.navy_prices": ("Prices for a %s: %s%%", "Prix pour un %s : %s %%"),
    "talk.thieves_tides.say": ("%s: \"%s\"", "%s : « %s »"),
    "talk.thieves_tides.standing": ("Navy standing: %s (%s)", "Réputation auprès de la Marine : %s (%s)"),
    "talk.thieves_tides.navy.outlaw": ("Hands where I can see them, outlaw!", "Les mains en l'air, hors-la-loi !"),
    "talk.thieves_tides.navy.suspect": ("The Navy has its eye on you, sailor. Behave.", "La Marine t'a à l'œil, matelot. Tiens-toi à carreau."),
    "talk.thieves_tides.navy.stranger": ("Never seen your face. Lend us a hand against the pirates and we'll remember your name.", "Jamais vu ta tête. Aide-nous contre les pirates et on retiendra ton nom."),
    "talk.thieves_tides.navy.ally": ("Good to see you, friend of the Navy!", "Content de te voir, ami de la Marine !"),
    "talk.thieves_tides.navy.privateer": ("Privateer! The officer speaks highly of you.", "Corsaire de la Couronne ! L'officier dit grand bien de toi."),
    "talk.thieves_tides.navy.hero": ("Attention on deck! A hero of the Navy!", "Garde-à-vous ! Un héros de la Marine !"),
    "talk.thieves_tides.merchant.outlaw": ("Away with you! I want no trouble with the Navy.", "Va-t'en ! Je ne veux pas d'ennuis avec la Marine."),
    "talk.thieves_tides.merchant.suspect": ("Hm. The Navy's men speak ill of you.", "Hum. Les marins de la Couronne disent du mal de toi."),
    "talk.thieves_tides.merchant.stranger": ("A new face! The Navy hasn't heard of you yet.", "Une nouvelle tête ! La Marine n'a pas encore entendu parler de toi."),
    "talk.thieves_tides.merchant.ally": ("The Navy says you're a friend. That's good enough for me.", "La Marine dit que tu es un ami. Ça me suffit."),
    "talk.thieves_tides.merchant.privateer": ("The Crown's privateer! Thanks to you these waters are safe.", "Le corsaire de la Couronne ! Grâce à toi, ces eaux sont sûres."),
    "talk.thieves_tides.merchant.hero": ("The hero of the seas, at my stall! What an honour.", "Le héros des mers à mon étal ! Quel honneur."),
    "talk.thieves_tides.rumor.0": ("The pirates don't know you.", "Les pirates ne te connaissent pas."),
    "talk.thieves_tides.rumor.1": ("Word is the pirates know your name.", "On dit que les pirates connaissent ton nom."),
    "talk.thieves_tides.rumor.2": ("Pirates are asking about you in every port.", "Les pirates posent des questions sur toi dans tous les ports."),
    "talk.thieves_tides.rumor.3": ("They say pirate ships are hunting you.", "On raconte que des navires pirates te traquent."),
    "talk.thieves_tides.rumor.4": ("The pirate captains have sworn your death.", "Les capitaines pirates ont juré ta mort."),
    "talk.thieves_tides.rumor.5": ("Every pirate on the seas wants your head!", "Tous les pirates des mers veulent ta tête !"),
    "contract.thieves_tides.raiders": ("Coast Guard", "Garde-côte"),
    "contract.thieves_tides.raiders.desc": ("Kill 15 pirate raiders (special contract: Friend of the Navy)", "Tuer 15 pillards pirates (contrat spécial : Ami de la Marine)"),
    "contract.thieves_tides.flotilla": ("Break the Flotilla", "Briser la flottille"),
    "contract.thieves_tides.flotilla.desc": ("Sink or capture 3 pirate ships (special contract: Privateer)", "Couler ou capturer 3 navires pirates (contrat spécial : Corsaire)"),
    "contract.thieves_tides.warship": ("The Black Leviathan", "Le Léviathan noir"),
    "contract.thieves_tides.warship.desc": ("Sink or capture a pirate man-of-war (special contract: Hero of the Navy)", "Couler ou capturer un vaisseau de ligne pirate (contrat spécial : Héros de la Marine)"),
    "advancements.thieves_tides.privateer.title": ("Letter of Marque", "Lettre de marque"),
    "advancements.thieves_tides.privateer.description": ("Become a Privateer of the Crown", "Deviens Corsaire de la Couronne"),
    "advancements.thieves_tides.navy_hero.title": ("Hero of the Navy", "Héros de la Marine"),
    "advancements.thieves_tides.navy_hero.description": ("Reach the highest standing with the Navy", "Atteins la plus haute réputation auprès de la Marine"),
    "commands.thieves_tides.raid.emissary": ("A pirate emissary is on his way with the ransom offer (/tides raid direct for a raid at once)", "Un émissaire pirate arrive avec l'offre de rançon (/tides raid direct pour un raid immédiat)"),
    "commands.thieves_tides.fort.level": ("The fort's works begin (a few seconds per level)", "Les travaux du fort commencent (quelques secondes par niveau)"),
    "commands.thieves_tides.fort.raid": ("The pirates attack the fort within 5 seconds", "Les pirates attaquent le fort d'ici 5 secondes"),
    "commands.thieves_tides.fort.none": ("No fort within 96 blocks that can do that (open the officer's desk once, and the level must be higher than now)", "Aucun fort à moins de 96 blocs ne peut faire ça (ouvre une fois le bureau de l'officier, et le niveau doit être plus haut qu'actuellement)"),
    "entity.thieves_tides.emissary": ("Pirate Emissary", "Émissaire pirate"),
    "message.thieves_tides.emissary_coming": ("A pirate under a white flag is coming your way... he wants to talk.", "Un pirate sous drapeau blanc vient vers toi... il veut parlementer."),
    "message.thieves_tides.ransom.offer": ("The captain will spare you for %s doubloons. You have one minute.", "Le capitaine vous épargnera contre %s doublons. Vous avez une minute."),
    "message.thieves_tides.ransom.pay_button": ("[Pay %s doubloons]", "[Payer %s doublons]"),
    "message.thieves_tides.ransom.pay_hover": ("Hand over %s doubloons: no raid, and the pirates hold a little less against you", "Donner %s doublons : pas de raid, et les pirates t'en veulent un peu moins"),
    "message.thieves_tides.ransom.refuse_button": ("[Refuse]", "[Refuser]"),
    "message.thieves_tides.ransom.refuse_hover": ("The raid comes at once, but if you repel it you get their loot", "Le raid arrive tout de suite, mais si tu le repousses, tu gagnes leur butin"),
    "message.thieves_tides.ransom.hurry": ("15 seconds left to answer the emissary!", "Plus que 15 secondes pour répondre à l'émissaire !"),
    "message.thieves_tides.ransom.none": ("No pirate emissary is waiting for an answer.", "Aucun émissaire pirate n'attend de réponse."),
    "message.thieves_tides.ransom.poor": ("Not enough doubloons: %s needed, you have %s.", "Pas assez de doublons : il en faut %s, tu en as %s."),
    "message.thieves_tides.ransom.paid": ("%s paid the %s doubloons. The pirates leave... for now.", "%s a payé les %s doublons. Les pirates s'en vont... pour cette fois."),
    "message.thieves_tides.ransom.refused": ("☠ No deal! The pirates are coming!", "☠ Pas d'accord ! Les pirates arrivent !"),
    "message.thieves_tides.ransom.lost": ("☠ The emissary never made it back: the pirates attack!", "☠ L'émissaire n'est jamais revenu : les pirates attaquent !"),
    "message.thieves_tides.ransom.killed": ("☠ You killed the messenger! The pirates are coming for revenge!", "☠ Tu as tué le messager ! Les pirates viennent se venger !"),
    "message.thieves_tides.raid_group": ("☠ The pirates are coming for %s's crew, and you are part of it! (combined grudge: %s)", "☠ Les pirates viennent pour l'équipage de %s, et tu en fais partie ! (rancune cumulée : %s)"),
    "message.thieves_tides.raid_group_leader": ("☠ A raid against your crew of %s players (combined grudge: %s)", "☠ Un raid contre ton équipage de %s joueurs (rancune cumulée : %s)"),
    "message.thieves_tides.raid_lost": ("The raid is lost: the pirates plunder at will.", "Le raid est perdu : les pirates pillent à leur guise."),
    "message.thieves_tides.raid_reward": ("⚓ Raid repelled! The pirates left a chest of loot behind (%s %s %s). The Navy has heard of your courage.", "⚓ Raid repoussé ! Les pirates ont laissé un coffre de butin (%s %s %s). La Marine a entendu parler de ton courage."),
    "message.thieves_tides.raid_reward_bags": ("⚓ Raid repelled! You take what the pirates left behind. The Navy has heard of your courage.", "⚓ Raid repoussé ! Tu récupères ce que les pirates ont laissé. La Marine a entendu parler de ton courage."),
    "gui.thieves_tides.fort": ("Officer's Desk — Navy Fort", "Bureau de l'officier — Fort de la Marine"),
    "gui.thieves_tides.fort.trade": ("Trade", "Commerce"),
    "gui.thieves_tides.fort.take": ("Take charge of the fort", "Prendre la défense"),
    "gui.thieves_tides.fort.take.tip": ("You become the fort's commander: the pirates will raid it on a schedule, harder every time. Between raids, upgrade it here.",
                                        "Tu deviens le commandant du fort : les pirates l'attaqueront à intervalles réguliers, de plus en plus fort. Entre deux raids, améliore-le ici."),
    "gui.thieves_tides.fort.take.held": ("%s already commands this fort.", "%s commande déjà ce fort."),
    "gui.thieves_tides.fort.release": ("Abandon the fort", "Abandonner le fort"),
    "gui.thieves_tides.fort.release.tip": ("No more raids on this fort. Its upgrades stay.", "Plus de raids sur ce fort. Ses améliorations restent."),
    "gui.thieves_tides.fort.upgrade": ("Enlarge the fort (%s doubloons)", "Agrandir le fort (%s doublons)"),
    "gui.thieves_tides.fort.max": ("Maximum level", "Niveau maximum"),
    "gui.thieves_tides.fort.only_warden": ("Only the fort's commander can order works.", "Seul le commandant du fort peut ordonner des travaux."),
    "gui.thieves_tides.fort.during_raid": ("Not during a raid!", "Pas pendant un raid !"),
    "gui.thieves_tides.fort.poor": ("You only have %s doubloons.", "Tu n'as que %s doublons."),
    "gui.thieves_tides.fort.repair": ("Repair (%s doubloons)", "Réparer (%s doublons)"),
    "gui.thieves_tides.fort.repair.tip": ("Puts back what the fort lost, as it stands at its level: walls, floors, towers, guns. Nothing else.", "Remet ce que le fort a perdu, tel qu'il est à son niveau : murs, sols, tours, canons. Rien d'autre."),
    "gui.thieves_tides.fort.status": ("Status: %s", "Statut : %s"),
    "gui.thieves_tides.fort.status.navy": ("held by the Navy", "tenu par la Marine"),
    "gui.thieves_tides.fort.status.raid": ("⚔ under attack!", "⚔ attaqué !"),
    "gui.thieves_tides.fort.status.fallen": ("in pirate hands", "aux mains des pirates"),
    "gui.thieves_tides.fort.warden": ("Commander: %s", "Commandant : %s"),
    "gui.thieves_tides.fort.warden.none": ("Commander: nobody (take charge!)", "Commandant : personne (prends-en la défense !)"),
    "gui.thieves_tides.fort.threat": ("Threat: level %s/%s (about %s pirates)", "Menace : niveau %s/%s (environ %s pirates)"),
    "gui.thieves_tides.fort.next": ("Next raid: %s", "Prochain raid : %s"),
    "gui.thieves_tides.fort.next.now": ("under way!", "en cours !"),
    "gui.thieves_tides.fort.next.due": ("as soon as you are at the fort", "dès que tu es au fort"),
    "gui.thieves_tides.fort.repelled": ("Raids repelled: %s", "Raids repoussés : %s"),
    "gui.thieves_tides.fort.strength": ("Fort strength: %s — next raid: %s", "Force du fort : %s — prochain raid : %s"),
    "gui.thieves_tides.fort.ready": ("The fort should hold.", "Le fort devrait tenir."),
    "gui.thieves_tides.fort.weak": ("The fort is weaker than the next raid: upgrade it!", "Le fort est plus faible que le prochain raid : améliore-le !"),
    "gui.thieves_tides.fort.standing": ("Your standing: %s (%s)", "Ta réputation : %s (%s)"),
    "gui.thieves_tides.fort.grudge": ("Pirates' grudge: %s/100 (%s)", "Rancune des pirates : %s/100 (%s)"),
    "gui.thieves_tides.fort.purse": ("Your doubloons: %s", "Tes doublons : %s"),
    "message.thieves_tides.fort.taken": ("%s already commands this fort.", "%s commande déjà ce fort."),
    "message.thieves_tides.fort.distrust": ("\"The Navy doesn't hand its forts to suspects.\"", "« La Marine ne confie pas ses forts à des suspects. »"),
    "message.thieves_tides.fort.already": ("You already command the fort at %s, %s. Abandon it first.", "Tu commandes déjà le fort en %s, %s. Abandonne-le d'abord."),
    "message.thieves_tides.fort.took": ("⚓ You command this fort now. The pirates won't wait long: about %s minutes before the first raid.", "⚓ Ce fort est sous ton commandement. Les pirates ne tarderont pas : environ %s minutes avant le premier raid."),
    "message.thieves_tides.fort.released": ("You gave up the command of the fort.", "Tu as quitté le commandement du fort."),
    "message.thieves_tides.fort.not_warden": ("Only the fort's commander can order works.", "Seul le commandant du fort peut ordonner des travaux."),
    "message.thieves_tides.fort.busy": ("Not during a raid!", "Pas pendant un raid !"),
    "message.thieves_tides.fort.repaired": ("⚒ Repairs done: the fort stands at %s%%.", "⚒ Réparations terminées : le fort est intact à %s %%."),
    "message.thieves_tides.fort.lost_items": ("⚒ What stood in the way of the works has been put aside by the officer's desk.",
                                             "⚒ Ce qui gênait le chantier a été déposé près du bureau de l'officier."),
    "message.thieves_tides.fort.guns_mounted": ("⚒ %s new guns are mounted on the walls.", "⚒ %s nouveaux canons sont montés sur les murailles."),
    "message.thieves_tides.table.no_fort": ("This table belongs to no fort.", "Cette table n'appartient à aucun fort."),
    "message.thieves_tides.table.bought": ("⚓ War table: %s, rank %s.", "⚓ Table de commandement : %s, rang %s."),
    "gui.thieves_tides.fort.integrity": ("Integrity: %s%%", "Intégrité : %s %%"),
    "gui.thieves_tides.table": ("War Table", "Table de commandement"),
    "gui.thieves_tides.table.fort": ("Legendary fortress (level %s)", "Forteresse légendaire (niveau %s)"),
    "gui.thieves_tides.table.gun_count": ("Guns: %s/%s standing, %s served", "Canons : %s/%s debout, %s servis"),
    "gui.thieves_tides.table.fire.manned": ("A gun fires only with a sailor beside it.", "Un canon ne tire qu'avec un marin à côté."),
    "gui.thieves_tides.table.fire.auto.1": ("Unserved guns fire by themselves, slowly.", "Les canons sans servant tirent seuls, lentement."),
    "gui.thieves_tides.table.fire.auto.2": ("Every gun fires by itself, at full rate.", "Tous les canons tirent seuls, à pleine cadence."),
    "gui.thieves_tides.table.garrison": ("Garrison: %s/%s sailors, %s/%s hired", "Garnison : %s/%s marins, %s/%s recrues"),
    "gui.thieves_tides.table.beds": ("%s beds for the wounded", "%s lits pour les blessés"),
    "gui.thieves_tides.table.bonus": ("Endgame raids won: %s/%s", "Assauts finaux gagnés : %s/%s"),
    "gui.thieves_tides.table.rewards": ("%s reward(s) waiting at the officer", "%s récompense(s) chez l'officier"),
    "gui.thieves_tides.table.upgrades": ("Improvements", "Améliorations"),
    "gui.thieves_tides.table.maxed": ("Complete", "Terminé"),
    "gui.thieves_tides.table.buy": ("%s doubloons", "%s doublons"),
    "gui.thieves_tides.table.guns": ("More artillery", "Artillerie supplémentaire"),
    "gui.thieves_tides.table.guns.now.0": ("The guns of the plan.", "Les canons du plan."),
    "gui.thieves_tides.table.guns.now.1": ("7 more guns on the walls.", "7 canons de plus sur les murailles."),
    "gui.thieves_tides.table.guns.now.2": ("14 more guns on the walls.", "14 canons de plus sur les murailles."),
    "gui.thieves_tides.table.guns.tip.1": ("Rank I: 7 guns mounted on the walls, every side covered.", "Rang I : 7 canons montés sur les murailles, de tous les côtés."),
    "gui.thieves_tides.table.guns.tip.2": ("Rank II: 7 more guns on the outer wall and the inner one.", "Rang II : 7 canons de plus sur l'enceinte extérieure et intérieure."),
    "gui.thieves_tides.table.auto": ("Automatic fire", "Tir automatique"),
    "gui.thieves_tides.table.auto.now.0": ("Guns need a sailor.", "Les canons ont besoin d'un marin."),
    "gui.thieves_tides.table.auto.now.1": ("Unserved guns fire slowly.", "Sans servant : tir lent."),
    "gui.thieves_tides.table.auto.now.2": ("Every gun fires at full rate.", "Tous les canons à pleine cadence."),
    "gui.thieves_tides.table.auto.tip.1": ("Rank I: guns with no sailor beside them fire by themselves, at half rate.",
                                          "Rang I : les canons sans marin à côté tirent seuls, à demi-cadence."),
    "gui.thieves_tides.table.auto.tip.2": ("Rank II: every gun of the fort fires by itself at full rate on pirates and their ships.",
                                          "Rang II : tous les canons du fort tirent seuls, à pleine cadence, sur les pirates et leurs navires."),
    "gui.thieves_tides.table.walls": ("Reinforced walls", "Remparts renforcés"),
    "gui.thieves_tides.table.walls.now.0": ("Round shot breaks masonry easily.", "Les boulets brisent facilement la maçonnerie."),
    "gui.thieves_tides.table.walls.now.1": ("Walls twice as hard.", "Murailles deux fois plus dures."),
    "gui.thieves_tides.table.walls.now.2": ("Walls nearly four times as hard.", "Murailles presque quatre fois plus dures."),
    "gui.thieves_tides.table.walls.tip.1": ("Rank I: the fort's masonry stands twice as well against round shot.",
                                           "Rang I : la maçonnerie du fort résiste deux fois mieux aux boulets."),
    "gui.thieves_tides.table.walls.tip.2": ("Rank II: nearly four times as well: breaches become rare.",
                                           "Rang II : presque quatre fois mieux : les brèches deviennent rares."),
    "gui.thieves_tides.table.drill": ("Seasoned garrison", "Garnison aguerrie"),
    "gui.thieves_tides.table.drill.now.0": ("Sailors as they come.", "Des marins ordinaires."),
    "gui.thieves_tides.table.drill.now.1": ("+25% health and blows.", "+25 % de vie et de dégâts."),
    "gui.thieves_tides.table.drill.now.2": ("+50% health and blows.", "+50 % de vie et de dégâts."),
    "gui.thieves_tides.table.drill.tip.1": ("Rank I: every sailor of the fort gets 25% more health and hits 25% harder.",
                                           "Rang I : chaque marin du fort a 25 % de vie en plus et frappe 25 % plus fort."),
    "gui.thieves_tides.table.drill.tip.2": ("Rank II: 50% more health and damage.", "Rang II : 50 % de vie et de dégâts en plus."),
    "gui.thieves_tides.table.infirmary": ("Infirmary", "Infirmerie"),
    "gui.thieves_tides.table.infirmary.now.0": ("The wounded heal in bed.", "Les blessés guérissent au lit."),
    "gui.thieves_tides.table.infirmary.now.1": ("Healing in bed x2.", "Soins au lit x2."),
    "gui.thieves_tides.table.infirmary.now.2": ("Healing in bed x3.", "Soins au lit x3."),
    "gui.thieves_tides.table.infirmary.tip.1": ("Rank I: the wounded heal twice as fast in the fort's beds.",
                                               "Rang I : les blessés guérissent deux fois plus vite dans les lits du fort."),
    "gui.thieves_tides.table.infirmary.tip.2": ("Rank II: three times as fast.", "Rang II : trois fois plus vite."),
    "message.thieves_tides.fort.sails": ("⚓ Lookout: pirate sails on the horizon! A raid on the fort in one minute.", "⚓ Vigie : voiles pirates à l'horizon ! Raid sur le fort dans une minute."),
    "message.thieves_tides.fort.ship": ("☠ %s is coming to bombard the fort!", "☠ Le %s vient bombarder le fort !"),
    "message.thieves_tides.fort.raid": ("☠ The pirates attack the fort! (threat %s) Protect the officer!", "☠ Les pirates attaquent le fort ! (menace %s) Protège l'officier !"),
    "message.thieves_tides.fort.repelled": ("⚓ Raid repelled! (%s so far) The pirates will come back stronger: threat %s.",
                                          "⚓ Raid repoussé ! (%s au total) Les pirates reviendront plus forts : menace %s."),
    "message.thieves_tides.fort.reward_waiting": ("⚓ The officer keeps your share of the spoils: come and see him at his desk.",
                                                 "⚓ L'officier garde ta part du butin : viens le voir à son bureau."),
    "message.thieves_tides.fort.reward_given": ("⚓ The officer hands you the spoils of %s raid(s) repelled. Well fought!",
                                               "⚓ L'officier te remet le butin de %s raid(s) repoussé(s). Bien combattu !"),
    "message.thieves_tides.fort.bonus.start": ("☠ %s! A whole fleet attacks the fort!", "☠ %s ! Toute une flotte attaque le fort !"),
    "message.thieves_tides.fort.bonus.won": ("⚓ %s is beaten! The officer keeps a royal reward for you.", "⚓ %s : victoire ! L'officier te garde une récompense royale."),
    "message.thieves_tides.fort.bonus.open": ("⚓ A new challenge awaits at the officer's desk: %s.", "⚓ Un nouveau défi t'attend au bureau de l'officier : %s."),
    "message.thieves_tides.fort.bonus.locked": ("Not yet: repel a raid at threat 10 first (then each endgame raid in turn).",
                                               "Pas encore : repousse d'abord un raid de menace 10 (puis chaque assaut final dans l'ordre)."),
    "message.thieves_tides.fort.recruit_full": ("The barracks are full: %s hired sailors at most.", "La caserne est pleine : %s marins recrutés au plus."),
    "message.thieves_tides.fort.recruited": ("⚓ A %s joins the garrison.", "⚓ Nouveau venu dans la garnison : %s."),
    "gui.thieves_tides.fort.hire": ("Hire sailors (%s/%s)", "Recruter (%s/%s)"),
    "gui.thieves_tides.fort.hire.swordsman": ("Swordsman (%s)", "Sabreur (%s)"),
    "gui.thieves_tides.fort.hire.swordsman.tip": ("A Navy swordsman joins the garrison, besides its regular sailors. %s doubloons.",
                                                 "Un sabreur de la Marine rejoint la garnison, en plus des marins réguliers. %s doublons."),
    "gui.thieves_tides.fort.hire.rifleman": ("Rifleman (%s)", "Fusilier (%s)"),
    "gui.thieves_tides.fort.hire.rifleman.tip": ("A Navy rifleman joins the garrison: he serves the guns first. %s doubloons.",
                                                "Un fusilier de la Marine rejoint la garnison : il sert les canons en priorité. %s doublons."),
    "gui.thieves_tides.fort.hire.officer": ("Officer (%s)", "Officier (%s)"),
    "gui.thieves_tides.fort.hire.officer.tip": ("A second officer, a fine duellist, to stand by the commander. %s doubloons.",
                                               "Un officier en second, fin duelliste, aux côtés du commandant. %s doublons."),
    "gui.thieves_tides.fort.hire.commander": ("Commander (%s)", "Commandant (%s)"),
    "gui.thieves_tides.fort.hire.commander.tip": ("A Navy commander, the deadliest blade of the fleet. %s doubloons.",
                                                 "Un commandant de la Marine, la lame la plus redoutable de la flotte. %s doublons."),
    "gui.thieves_tides.fort.bonus": ("Endgame raid %s", "Assaut final n°%s"),
    "gui.thieves_tides.fort.bonus.locked": ("Endgame raids: locked", "Assauts finaux : verrouillés"),
    "gui.thieves_tides.fort.bonus.locked.tip": ("Repel a raid at threat 10 to open the first endgame raid.",
                                               "Repousse un raid de menace 10 pour ouvrir le premier assaut final."),
    "fort.thieves_tides.bonus.1": ("The Scarlet Flotilla", "La Flottille écarlate"),
    "fort.thieves_tides.bonus.1.desc": ("A brig and a frigate lay siege to the fort while twenty pirates storm it by land. Rich spoils.",
                                       "Un brick et une frégate assiègent le fort pendant que vingt pirates le prennent d'assaut par la terre. Butin riche."),
    "fort.thieves_tides.bonus.2": ("The Brethren's Armada", "L'Armada des Frères de la Côte"),
    "fort.thieves_tides.bonus.2.desc": ("Four ships pound the walls and forty pirates, a Grand Corsair among them, come up by land. Richer spoils.",
                                       "Quatre navires pilonnent les murailles et quarante pirates, dont un Grand Corsaire, montent par la terre. Butin plus riche encore."),
    "fort.thieves_tides.bonus.3": ("Wrath of the Grand Corsairs", "La Colère des Grands Corsaires"),
    "fort.thieves_tides.bonus.3.desc": ("Two Grand Corsair warships, three brigs and two sloops, and fifty pirates ashore. The greatest battle of the seas, the greatest spoils.",
                                       "Deux vaisseaux de Grand Corsaire, trois bricks et deux sloops, et cinquante pirates à terre. La plus grande bataille des mers, le plus grand butin."),
    "advancements.thieves_tides.fort_bonus_1.title": ("Scarlet Tide", "Marée écarlate"),
    "advancements.thieves_tides.fort_bonus_1.description": ("Repel the Scarlet Flotilla from your fort", "Repousse la Flottille écarlate de ton fort"),
    "advancements.thieves_tides.fort_bonus_2.title": ("Breaker of Armadas", "Briseur d'armadas"),
    "advancements.thieves_tides.fort_bonus_2.description": ("Repel the Brethren's Armada from your fort", "Repousse l'Armada des Frères de la Côte de ton fort"),
    "advancements.thieves_tides.fort_bonus_3.title": ("Lord of the Seven Seas", "Seigneur des sept mers"),
    "advancements.thieves_tides.fort_bonus_3.description": ("Survive the Wrath of the Grand Corsairs", "Survis à la Colère des Grands Corsaires"),
    "message.thieves_tides.fort.fallen": ("☠ The officer has fallen: the fort is in pirate hands, its guns fire at will! Kill the pirate chief at the officer's desk to take it back.", "☠ L'officier est tombé : le fort est aux mains des pirates et ses canons tirent à vue ! Tue le chef pirate, au bureau de l'officier, pour le reprendre."),
    "message.thieves_tides.fort.pirates_mended": ("☠ The pirates have mended the fort: the black flag flies over its walls.", "☠ Les pirates ont remis le fort en état : le pavillon noir flotte sur ses murailles."),
    "message.thieves_tides.fort.retake_reward": ("⚓ The Navy is in your debt: the new officer has your reward at his desk.", "⚓ La Marine t'est redevable : le nouvel officier t'attend à son bureau avec ta récompense."),
    "message.thieves_tides.fort.retaken": ("⚓ The fort is taken back! The Navy flag flies again and a new officer takes his post.", "⚓ Le fort est repris ! Le pavillon de la Marine flotte de nouveau et un nouvel officier prend son poste."),
    "advancements.thieves_tides.fort_warden.title": ("Commander of the Fort", "Commandant du fort"),
    "advancements.thieves_tides.fort_warden.description": ("Take charge of the defence of a Navy fort", "Prends en charge la défense d'un fort de la Marine"),
    "advancements.thieves_tides.fort_defended.title": ("Hold the Line!", "Tenez la ligne !"),
    "advancements.thieves_tides.fort_defended.description": ("Repel a pirate raid on a Navy fort", "Repousse un raid pirate contre un fort de la Marine"),
    "advancements.thieves_tides.fort_retaken.title": ("The Flag Flies Again", "Le pavillon flotte de nouveau"),
    "advancements.thieves_tides.fort_retaken.description": ("Take back a fort that fell to the pirates", "Reprends un fort tombé aux mains des pirates"),
    "advancements.thieves_tides.fortress.title": ("Impregnable", "Imprenable"),
    "advancements.thieves_tides.fortress.description": ("Raise a Navy fort to its tenth level: the legendary fortress", "Élève un fort de la Marine à son dixième niveau : la forteresse légendaire"),
    "fort.thieves_tides.level.1": ('Outpost', 'Avant-poste'),
    "fort.thieves_tides.level.1.desc": ("A log palisade, two watchtowers, the officer's hut, two guns.", "Une palissade de rondins, deux tours de guet, la cabane de l'officier, deux canons."),
    "fort.thieves_tides.level.1.short": ('Palisade, watchtowers, two guns', 'Palissade, tours de guet, deux canons'),
    "fort.thieves_tides.level.2": ('Stockade', 'Palissade renforcée'),
    "fort.thieves_tides.level.2.desc": ('A wall-walk behind the palisade, a third tower on the west, a supply shed, a gun on the north tower.', "Un chemin de ronde derrière la palissade, une troisième tour à l'ouest, un abri à provisions, un canon sur la tour nord."),
    "fort.thieves_tides.level.2.short": ('Wall-walk, third tower, 4 guns', 'Chemin de ronde, 3e tour, 4 canons'),
    "fort.thieves_tides.level.3": ('Redoubt', 'Fortin'),
    "fort.thieves_tides.level.3.desc": ('Stone curtain walls replace the palisade: corner towers, a gatehouse with a portcullis, four guns on the sea wall.', "Des courtines de pierre remplacent la palissade : tours d'angle, porte fortifiée avec herse, quatre canons sur le rempart côté mer."),
    "fort.thieves_tides.level.3.short": ('Stone walls, towers, gatehouse, 6 guns', 'Murs de pierre, tours, porte fortifiée, 6 canons'),
    "fort.thieves_tides.level.4": ('Fortlet', 'Fortin et commanderie'),
    "fort.thieves_tides.level.4.desc": ("The commandery (stone and timber, the officer's new post), barracks along the west wall, a well.", "La commanderie (pierre et colombages, nouveau bureau de l'officier), une caserne contre le mur ouest, un puits."),
    "fort.thieves_tides.level.4.short": ('Commandery, barracks, well, 8 guns', 'Commanderie, caserne, puits, 8 canons'),
    "fort.thieves_tides.level.5": ('Fortress', 'Forteresse'),
    "fort.thieves_tides.level.5.desc": ('Two artillery bastions out on the sea front, higher walls with buttresses, a paved courtyard, a stable.', "Deux bastions d'artillerie avancés côté mer, des remparts surélevés à contreforts, une cour pavée, une écurie."),
    "fort.thieves_tides.level.5.short": ('Two bastions, higher walls, 14 guns', 'Deux bastions, remparts plus hauts, 14 canons'),
    "fort.thieves_tides.level.6": ('Stronghold', 'Place forte'),
    "fort.thieves_tides.level.6.desc": ('The towers rise and get slate roofs, a new west tower, a timber hoarding over the gate, banners.', "Les tours s'élèvent et reçoivent des toits d'ardoise, une nouvelle tour à l'ouest, des hourds au-dessus de la porte, des bannières."),
    "fort.thieves_tides.level.6.short": ('Roofed towers, banners, 16 guns', 'Tours à toits, bannières, 16 canons'),
    "fort.thieves_tides.level.7": ('Citadel', 'Citadelle'),
    "fort.thieves_tides.level.7.desc": ('A second, outer enceinte with turrets and a barbican, the great north-east tower, inner walls raised to seven blocks.', 'Une seconde enceinte extérieure avec tourelles et barbacane, la grande tour nord-est, des remparts intérieurs portés à sept blocs.'),
    "fort.thieves_tides.level.7.short": ('Outer wall, barbican, great tower, 23 guns', 'Seconde enceinte, barbacane, grande tour, 23 canons'),
    "fort.thieves_tides.level.8": ('Great Citadel', 'Grande citadelle'),
    "fort.thieves_tides.level.8.desc": ('The outer bailey fills up: an armoury, a warehouse, a training yard, more guns on the outer wall.', "La basse-cour se remplit : une armurerie, un entrepôt, une cour d'entraînement, plus de canons sur l'enceinte extérieure."),
    "fort.thieves_tides.level.8.short": ('Armoury, warehouse, 27 guns', 'Armurerie, entrepôt, 27 canons'),
    "fort.thieves_tides.level.9": ('Bastioned Citadel', 'Citadelle à bastions'),
    "fort.thieves_tides.level.9.desc": ('Artillery bastions on the landward corners, a beacon tower over the sea.', "Des bastions d'artillerie sur les angles côté terre, une tour-phare au-dessus de la mer."),
    "fort.thieves_tides.level.9.short": ('Sea bastions, beacon tower, 32 guns', 'Bastions avancés, tour-phare, 32 canons'),
    "fort.thieves_tides.level.10": ('Legendary Fortress', 'Forteresse légendaire'),
    "fort.thieves_tides.level.10.desc": ("The keep rises in the inner ward with its four turrets (the officer's great hall), a grand gatehouse, banners all along the walls.", "Le donjon s'élève au cœur de la cour avec ses quatre tourelles (la grande salle de l'officier), une grande porte fortifiée, des bannières tout le long des remparts."),
    "fort.thieves_tides.level.10.short": ('The keep and the grand gatehouse, 34 guns', 'Le donjon et la grande porte, 34 canons'),
    "gui.thieves_tides.fort.level": ("Fort level %s/%s: %s", "Fort niveau %s/%s : %s"),
    "gui.thieves_tides.fort.defence": ("%s guns, %s sailors in the garrison", "%s canons, %s marins en garnison"),
    "gui.thieves_tides.fort.next_level": ("Next: level %s, %s", "Suivant : niveau %s, %s"),
    "gui.thieves_tides.fort.works_soon": ("⚒ Works for level %s start shortly.", "⚒ Les travaux du niveau %s commencent bientôt."),
    "gui.thieves_tides.fort.works_now": ("⚒ Works under way: %s%%", "⚒ Travaux en cours : %s %%"),
    "gui.thieves_tides.fort.max.tip": ("The fort can grow no more: it is a legend.", "Le fort ne peut plus grandir : c'est une légende."),
    "gui.thieves_tides.fort.in_works": ("Works are already under way.", "Des travaux sont déjà en cours."),
    "gui.thieves_tides.fort.need_rank": ("The Navy only grants this to a %s.", "La Marine n'accorde cela qu'à un %s."),
    "message.thieves_tides.fort.renovate": ("⚓ \"This old fort is a shame. The Navy will rebuild it to the new plans.\"", "⚓ « Ce vieux fort fait honte. La Marine va le reconstruire selon les nouveaux plans. »"),
    "message.thieves_tides.fort.building": ("Works are already under way: wait until they are done.", "Des travaux sont déjà en cours : attends qu'ils soient finis."),
    "message.thieves_tides.fort.rank": ("\"The Navy only grants such works to a %s.\"", "« La Marine n'accorde de tels travaux qu'à un %s. »"),
    "message.thieves_tides.fort.works": ("⚒ Ordered: %s (level %s). The works start right away.", "⚒ Commandé : %s (niveau %s). Les travaux commencent tout de suite."),
    "message.thieves_tides.fort.works_start": ("⚒ Works begin on the fort: %s.", "⚒ Les travaux commencent au fort : %s."),
    "message.thieves_tides.fort.built": ("⚓ The works are done: the fort is now a %s (level %s)!", "⚓ Les travaux sont finis : le fort est maintenant : %s (niveau %s) !"),
    "message.thieves_tides.fort.repairing": ("⚒ The repairs begin.", "⚒ Les réparations commencent."),
    "advancements.thieves_tides.navy_fort.title": ("By Order of the Crown", "Au nom de la Couronne"),
    "advancements.thieves_tides.navy_fort.description": ("Find a navy fort", "Trouve un fort de la marine"),
    "advancements.thieves_tides.first_shot.title": ("Powder and Shot", "Poudre et plomb"),
    "advancements.thieves_tides.first_shot.description": ("Fire a flintlock pistol or a musket", "Tire au pistolet à silex ou au mousquet"),
    "advancements.thieves_tides.sharpshooter.title": ("Eagle Eye", "Œil de faucon"),
    "advancements.thieves_tides.sharpshooter.description": ("Kill a creature with a musket ball from 25 blocks or more", "Tue une créature d'une balle de mousquet à 25 blocs ou plus"),
    "advancements.thieves_tides.broadside.title": ("Fire in the Hole!", "Feu à volonté !"),
    "advancements.thieves_tides.broadside.description": ("Fire a cannon you are manning", "Fais feu avec un canon que tu sers"),
    "advancements.thieves_tides.pieces_of_eight.title": ("Pieces of Eight", "Pièces de huit"),
    "advancements.thieves_tides.pieces_of_eight.description": ("Get your hands on a doubloon", "Mets la main sur un doublon"),
    "advancements.thieves_tides.weathered_raid.title": ("Weathered the Storm", "Tempête essuyée"),
    "advancements.thieves_tides.weathered_raid.description": ("Survive a pirate raid sent after you", "Survis à un raid pirate lancé contre toi"),
    "advancements.thieves_tides.strongest_raid.title": ("The Greatest Storm", "La plus grande des tempêtes"),
    "advancements.thieves_tides.strongest_raid.description": ("Survive the strongest pirate raid: the one sent at the highest grudge (level 5), led by a Grand Corsair",
                                                              "Survis au raid pirate le plus fort : celui lancé quand leur rancune est au maximum (niveau 5), mené par un Grand Corsaire"),
    "advancements.thieves_tides.aboard.title": ("Permission to Come Aboard", "Permission de monter à bord"),
    "advancements.thieves_tides.aboard.description": ("Set foot on a ship of the Navy, of the pirates or of a merchant", "Monte sur un navire de la Marine, des pirates ou d'un marchand"),
    "advancements.thieves_tides.pirate_helm.title": ("Under the Black Flag", "Sous le pavillon noir"),
    "advancements.thieves_tides.pirate_helm.description": ("Take command of a captured pirate ship and sail her", "Prends le commandement d'un navire pirate capturé et lève l'ancre"),
    "advancements.thieves_tides.at_the_helm.title": ("Captain on Deck", "Capitaine sur le pont"),
    "advancements.thieves_tides.at_the_helm.description": ("Take the helm of your own ship and set sail", "Prends la barre de ton propre navire et lève l'ancre"),
    "advancements.thieves_tides.gun_crew.title": ("Gun Crew", "Servants de pièce"),
    "advancements.thieves_tides.gun_crew.description": ("Sail with a shipmate manning one of your guns", "Navigue avec un camarade aux canons de ton navire"),
    "advancements.thieves_tides.floating_fortress.title": ("Floating Fortress", "Forteresse flottante"),
    "advancements.thieves_tides.floating_fortress.description": ("Set sail with turrets mounted on your decks", "Lève l'ancre avec des tourelles montées sur tes ponts"),
    "advancements.thieves_tides.ship_of_the_line.title": ("Ship of the Line", "Vaisseau de ligne"),
    "advancements.thieves_tides.ship_of_the_line.description": ("Capture one of the great warships", "Capture l'un des grands navires de guerre"),
    "advancements.thieves_tides.bounty_hunter.title": ("Bounty Hunter", "Chasseur de primes"),
    "advancements.thieves_tides.bounty_hunter.description": ("Bring the medallion of a wanted captain to the Navy", "Rapporte à la Marine le médaillon d'un capitaine recherché"),
    "advancements.thieves_tides.contract.title": ("In the King's Service", "Au service de la Couronne"),
    "advancements.thieves_tides.contract.description": ("Fulfil a contract for the Navy", "Remplis un contrat pour la Marine"),
    "advancements.thieves_tides.corsair_slayer.title": ("Terror of the Seas", "Terreur des mers"),
    "advancements.thieves_tides.corsair_slayer.description": ("Defeat a Grand Corsair", "Bats un Grand Corsaire"),
}
# ------------------------------------------------------------------ Tortuga, the pirates' reputation, Copix (24/11)
L.update({
    "entity.thieves_tides.copix": ("Copix the Exterminator", "Copix L'exterminateur"),
    "entity.thieves_tides.tortuga_trader": ("Tortuga Trader", "Marchand de Tortuga"),
    "entity.thieves_tides.tortuga_trader.gunsmith": ("Gunsmith of Tortuga", "Armurier de Tortuga"),
    "entity.thieves_tides.tortuga_trader.tavern": ("Keeper of the Black Rum", "Tavernier du Rhum Noir"),
    "entity.thieves_tides.tortuga_trader.fence": ("Fence of Tortuga", "Receleur de Tortuga"),
    "entity.thieves_tides.tortuga_trader.cartographer": ("Cartographer of Tortuga", "Cartographe de Tortuga"),
    "item.thieves_tides.copix_spawn_egg": ("Copix Spawn Egg", "Œuf d'apparition de Copix"),
    "item.thieves_tides.tortuga_trader_spawn_egg": ("Tortuga Trader Spawn Egg", "Œuf d'apparition de marchand de Tortuga"),
    "item.thieves_tides.tortuga_map": ("Map to Tortuga", "Carte de Tortuga"),
    "item.thieves_tides.copix_saber": ("Blade of Copix the Exterminator", "Lame de Copix L'exterminateur"),
    "block.thieves_tides.treasure_pile": ("Pile of Doubloons", "Tas de doublons"),
    "gui.thieves_tides.copix_shop": ("Copix's Wares", "Marchandises de Copix"),
    "pirate_standing.thieves_tides.enemy": ("Enemy of the Brethren", "Ennemi des Frères"),
    "pirate_standing.thieves_tides.stranger": ("Stranger", "Inconnu"),
    "pirate_standing.thieves_tides.deckhand": ("Deckhand", "Matelot"),
    "pirate_standing.thieves_tides.brother": ("Brother of the Coast", "Frère de la Côte"),
    "pirate_standing.thieves_tides.legend": ("Legend of Tortuga", "Légende de Tortuga"),
    "message.thieves_tides.pirate_rep.up": ("☠ The Brethren of the Coast now call you: %s", "☠ Les Frères de la Côte t'appellent désormais : %s"),
    "message.thieves_tides.pirate_rep.down": ("☠ Your name has fallen among the pirates: %s", "☠ Ton nom a chuté chez les pirates : %s"),
    "message.thieves_tides.tortuga.prices": ("Pirate standing: %s (prices %s%%)", "Réputation pirate : %s (prix %s %%)"),
    "message.thieves_tides.tortuga.map_dropped": ("The pirate carried a map... a red cross on an island: Tortuga!", "Le pirate portait une carte… une croix rouge sur une île : Tortuga !"),
    "message.thieves_tides.tortuga.map_navy": ("⚓ \"Ten raids held. You've earned this: the map to their den, Tortuga. Bring us the head of Copix.\"", "⚓ « Dix raids tenus. Tu l'as mérité : la carte de leur repaire, Tortuga. Rapporte-nous la tête de Copix. »"),
    "message.thieves_tides.fort.revoked": ("⚓ \"An outlaw has no command in the Navy. The fort is taken from you.\"", "⚓ « Un hors-la-loi ne commande rien dans la Marine. Le fort t'est retiré. »"),
    "message.thieves_tides.copix.slain": ("☠ Copix the Exterminator has fallen! The pirates forget your name; the Navy hails you as a hero.", "☠ Copix L'exterminateur est tombé ! Les pirates oublient ton nom ; la Marine t'acclame en héros."),
    "message.thieves_tides.copix.sea_lord": ("Far out at sea, the Lord of the Seas has lost his right hand... and he knows who took it.", "Au loin sur les flots, le Seigneur des Mers a perdu son bras droit… et il sait qui le lui a pris."),
    "message.thieves_tides.copix.back": ("A one-armed giant walks Tortuga's docks again: Copix is back.", "Un géant manchot arpente de nouveau les quais de Tortuga : Copix est de retour."),
    "talk.thieves_tides.tortuga.refuse.enemy": ("You've pirate blood on your hands. Here you'll get steel, not trade.", "T'as du sang de pirate sur les mains. Ici tu auras de l'acier, pas du commerce."),
    "talk.thieves_tides.tortuga.refuse.stranger": ("Don't know you. Rob a merchant or sink a Navy ship, then come back.", "Je te connais pas. Pille un marchand ou coule un navire de la Marine, et reviens."),
    "talk.thieves_tides.copix.deckhand": ("A new deckhand in my port. Spend your doubloons and keep your blade sheathed.", "Un nouveau matelot dans mon port. Dépense tes doublons et garde ta lame au fourreau."),
    "talk.thieves_tides.copix.brother": ("Brother of the Coast! My wares are yours, at a brother's price.", "Frère de la Côte ! Mes marchandises sont à toi, au prix d'un frère."),
    "talk.thieves_tides.copix.legend": ("A legend in my hall. The Lord of the Seas will hear of you.", "Une légende dans ma salle. Le Seigneur des Mers entendra parler de toi."),
    "talk.thieves_tides.copix.enemy": ("You have the blood of my people on your hands. Talk fast, before I change my mind.", "T'as le sang de mes gens sur les mains. Parle vite, avant que je change d'avis."),
    "talk.thieves_tides.copix.stranger": ("A stranger in my hall... Tortuga doesn't know your name yet. Earn it, then we'll talk trade.", "Un inconnu dans ma salle… Tortuga ne connaît pas encore ton nom. Gagne-le, et on parlera commerce."),
    "talk.thieves_tides.copix.story.1": ("Sit, sit. You stand in the hall of Copix the Exterminator, master of Tortuga. Every keg of rum, every stolen sail, every doubloon that changes hands in this cove pays its share to me.",
                                         "Assieds-toi. Tu es dans la salle de Copix L'exterminateur, maître de Tortuga. Chaque tonneau de rhum, chaque voile volée, chaque doublon qui change de main dans cette crique me verse sa part."),
    "talk.thieves_tides.copix.story.2": ("This? The Navy took my left arm at the Burning Reef. An admiral's grapeshot. They fished me out of the sea more dead than alive, and I barely pulled through. That admiral still sails the seas somewhere... One day our wakes will cross again. I keep my blade in the hand I have left.", "Ça ? La Marine m'a pris le bras gauche au Récif Ardent. La mitraille d'un amiral. On m'a repêché plus mort que vif, et j'en ai réchappé de justesse. Cet amiral rôde toujours quelque part sur les mers… Un jour, nos sillages se croiseront de nouveau. Je garde ma lame dans la main qui me reste."),
    "talk.thieves_tides.copix.story.3": ("I am the right hand of the Lord of the Seas. He rules the deep water; I rule the land the sea forgot. When he calls, the black sails of Tortuga answer.",
                                         "Je suis le bras droit du Seigneur des Mers. Lui règne sur les eaux profondes ; moi, sur la terre que la mer a oubliée. Quand il appelle, les voiles noires de Tortuga répondent."),
    "talk.thieves_tides.copix.story.4": ('Tortuga was a bare reef when I came. Now: a harbour, a market, a cabaret where the piano never sleeps, and towers on every ridge. Even the Navy dares not come near this island: they know what it would cost them. Their captains give it a wide berth.', "Tortuga n'était qu'un récif nu quand je suis arrivé. Maintenant : un port, un marché, un cabaret où le piano ne dort jamais, et des tours sur chaque crête. Même la Marine n'ose pas approcher de cette île : elle sait ce que ça lui coûterait. Ses capitaines passent au large."),
    "talk.thieves_tides.copix.story.5": ("The Navy hunts us; I pay those who hunt them. Sailors, blades, officers, a commander's head, a whole warship sent to the bottom. Take a contract, do the deed, and I pay in doubloons. The Brethren will remember your name.",
                                         "La Marine nous chasse ; je paie ceux qui la chassent. Des marins, des lames, des officiers, la tête d'un commandant, un navire de guerre entier envoyé par le fond. Prends un contrat, fais le travail, et je paie en doublons. Les Frères se souviendront de ton nom."),
    "talk.thieves_tides.copix.story.6": ("One more thing, friend. In my port we trade, we drink, we sing. But draw your blade on me... and you'll learn why they call me the Exterminator.",
                                         "Une dernière chose, l'ami. Dans mon port, on commerce, on boit, on chante. Mais sors ta lame contre moi… et tu apprendras pourquoi on m'appelle L'exterminateur."),
    "talk.thieves_tides.copix.challenged": ("So be it. Steel, then!", "Soit. Place à l'acier !"),
    "talk.thieves_tides.copix.fury": ("You've drawn my blood... NOW you'll see the Exterminator!", "Tu as fait couler mon sang… MAINTENANT tu vas voir L'exterminateur !"),
    "gui.thieves_tides.copix.tab.talk": ("Talk", "Parler"),
    "gui.thieves_tides.copix.tab.trade": ("Trade", "Commerce"),
    "gui.thieves_tides.copix.tab.jobs": ("Contracts", "Contrats"),
    "gui.thieves_tides.copix.tab.duel": ("Challenge", "Défier"),
    "gui.thieves_tides.copix.story_title.0": ("Welcome", "Bienvenue"),
    "gui.thieves_tides.copix.story_title.1": ("The Master of Tortuga", "Le maître de Tortuga"),
    "gui.thieves_tides.copix.story_title.2": ("The Lost Arm", "Le bras perdu"),
    "gui.thieves_tides.copix.story_title.3": ("The Right Hand", "Le bras droit"),
    "gui.thieves_tides.copix.story_title.4": ("The Pirate Port", "Le port pirate"),
    "gui.thieves_tides.copix.story_title.5": ("Contracts", "Les contrats"),
    "gui.thieves_tides.copix.story_title.6": ("A Word of Warning", "Un avertissement"),
    "gui.thieves_tides.copix.open_trade": ("See his wares", "Voir ses marchandises"),
    "gui.thieves_tides.copix.trade_text": ("Rum, powder, maps of buried gold, blades and stolen finery: the best of what the Brethren take at sea ends up in Copix's hold.",
                                           "Rhum, poudre, cartes de trésors enfouis, lames et parures volées : le meilleur de ce que les Frères prennent en mer finit dans la cale de Copix."),
    "gui.thieves_tides.copix.trade_refused": ("Copix only trades with friends of the Brethren (Deckhand or better). Fight the Navy, rob merchants, or take his contracts.",
                                              "Copix ne commerce qu'avec les amis des Frères (Matelot ou mieux). Combats la Marine, pille les marchands, ou prends ses contrats."),
    "gui.thieves_tides.copix.standing": ("Pirate standing: %s — %s", "Réputation pirate : %s — %s"),
    "gui.thieves_tides.copix.prices": ("His prices for you: %s%%", "Ses prix pour toi : %s %%"),
    "gui.thieves_tides.copix.jobs_count": ("%s / %s taken", "%s / %s pris"),
    "gui.thieves_tides.copix.job.sailors": ("12 Navy sailors", "12 marins de la Marine"),
    "gui.thieves_tides.copix.job.blades": ("6 Navy swordsmen", "6 bretteurs de la Marine"),
    "gui.thieves_tides.copix.job.officers": ("3 Navy officers", "3 officiers de la Marine"),
    "gui.thieves_tides.copix.job.commander": ("A Navy commander", "Un commandant de la Marine"),
    "gui.thieves_tides.copix.job.merchants": ("6 merchants", "6 marchands"),
    "gui.thieves_tides.copix.job.warship": ("Sink a Navy ship", "Couler un navire de la Marine"),
    "gui.thieves_tides.copix.pay": ("%s doubloons, +%s standing", "%s doublons, +%s réputation"),
    "gui.thieves_tides.copix.take": ("Take", "Prendre"),
    "gui.thieves_tides.copix.claim": ("Get paid", "Toucher"),
    "gui.thieves_tides.copix.drop": ("Give up", "Abandonner"),
    "gui.thieves_tides.copix.duel_text": ("Challenge Copix to a duel in his own hall. He fights with one arm and four bottles of rum, and he does not forgive. Kill him and the pirates forget your name; the Navy will hail you as a hero.",
                                          "Défie Copix en duel dans sa propre salle. Il se bat d'un seul bras avec quatre bouteilles de rhum, et il ne pardonne pas. Tue-le et les pirates oublient ton nom ; la Marine t'acclamera en héros."),
    "gui.thieves_tides.copix.duel_sure": ("Are you sure? There is no going back once the blade is drawn.", "Tu es sûr ? Il n'y a pas de retour en arrière une fois la lame tirée."),
    "gui.thieves_tides.copix.challenge": ("Draw your blade", "Tirer ta lame"),
    "gui.thieves_tides.copix.challenge_yes": ("To the death!", "À mort !"),
    "gui.thieves_tides.copix.challenge_no": ("Not today", "Pas aujourd'hui"),
    "message.thieves_tides.copix.paid": ("☠ Copix pays you %s doubloons: %s", "☠ Copix te paie %s doublons : %s"),
    "message.thieves_tides.copix.job_done": ("☠ Contract done: %s. Go and see Copix to get paid.", "☠ Contrat rempli : %s. Va voir Copix pour être payé."),
    "message.thieves_tides.copix.job_progress": ("☠ %s: %s / %s", "☠ %s : %s / %s"),
    "gui.thieves_tides.logbook.brethren.jobs": ("Talk to Copix: his contracts pay doubloons and standing for hunting the Navy (3 at a time).",
                                                "Parle à Copix : ses contrats paient doublons et réputation pour chasser la Marine (3 à la fois)."),
    "block.thieves_tides.rum_barrel": ("Rum Barrel", "Tonneau de rhum"),
    "block.thieves_tides.rope_coil": ("Coil of Rope", "Rouleau de cordage"),
    "block.thieves_tides.hanging_cage": ("Gibbet Cage", "Cage de gibet"),
    "block.thieves_tides.fishing_net": ("Fishing Net", "Filet de pêche"),
    "block.thieves_tides.bounty_poster": ("Bounty Poster", "Affiche de prime"),
    "block.thieves_tides.piano": ("Grand Piano", "Piano à queue"),
    "message.thieves_tides.piano": ("♫ Drunken Sailor rings out from the piano...", "♫ Drunken Sailor résonne au piano…"),
    "block.thieves_tides.tavern_table": ('Tavern Table', 'Table de taverne'),
    "block.thieves_tides.tavern_chair": ('Tavern Chair', 'Chaise de taverne'),
    "block.thieves_tides.bar_stool": ('Bar Stool', 'Tabouret de bar'),
    "block.thieves_tides.tavern_bench": ('Tavern Bench', 'Banc de taverne'),
    "entity.thieves_tides.cabaret_artist": ('Cabaret Artist', 'Artiste du cabaret'),
    "entity.thieves_tides.seat": ('Seat', 'Siège'),
    "subtitles.thieves_tides.music": ('Music plays', 'De la musique joue'),
    "subtitles.thieves_tides.lord_music": ("The Lord's ship sings in the dark", 'Le navire du Seigneur chante dans le noir'),
    "gui.thieves_tides.piano": ('The Grand Piano', 'Le piano à queue'),
    "gui.thieves_tides.piano.stop": ('Silence', 'Silence'),
    "message.thieves_tides.piano.playing": ('♫ The piano strikes up: %s', '♫ Le piano entonne : %s'),
    "song.thieves_tides.piano.0": ('Drunken Sailor', 'Drunken Sailor'),
    "song.thieves_tides.piano.1": ('Cabaret No. 1', 'Cabaret n°1'),
    "song.thieves_tides.piano.2": ('In Da Club', 'In Da Club'),
    "song.thieves_tides.piano.3": ('Mood', 'Mood'),
    "song.thieves_tides.piano.4": ('Greensleeves', 'Greensleeves'),
    "song.thieves_tides.singer.0": ('Dernière Danse', 'Dernière Danse'),
    "song.thieves_tides.singer.1": ('Think U The Shit', 'Think U The Shit'),
    "song.thieves_tides.singer.2": ('7 rings', '7 rings'),
    "song.thieves_tides.singer.3": ('BB Bringue', 'BB Bringue'),
    "song.thieves_tides.singer.4": ('P.I.B', 'P.I.B'),
    "gui.thieves_tides.artist": ('The Cabaret', 'Le cabaret'),
    "gui.thieves_tides.artist.singer": ('A Singer of the Drunken Siren', 'Chanteuse de la Sirène Ivre'),
    "gui.thieves_tides.artist.dancer": ('A Dancer of the Drunken Siren', 'Danseuse de la Sirène Ivre'),
    "gui.thieves_tides.artist.choose": ('Choose a song (%s doubloons)', 'Choisir une chanson (%s doublons)'),
    "gui.thieves_tides.artist.pay": ('Pay %s doubloons', 'Payer %s doublons'),
    "gui.thieves_tides.artist.price": ('Her price: %s doubloons.', 'Son prix : %s doublons.'),
    "gui.thieves_tides.artist.purse": ('In your purse: %s doubloons.', 'Dans ta bourse : %s doublons.'),
    "gui.thieves_tides.artist.busy": ('She is with another guest.', 'Elle est avec un autre client.'),
    "gui.thieves_tides.artist.songs": ('Which song shall she sing for you? You pay when you choose.', 'Quelle chanson doit-elle te chanter ? Tu paies en choisissant.'),
    "talk.thieves_tides.artist.offer_singer": ('A song, sailor? Up in my room, just for you, with the sea in the window. Pick the one you like, I sing them all.', 'Une chanson, matelot ? Là-haut, dans ma salle, rien que pour toi, avec la mer à la fenêtre. Choisis celle que tu veux, je les chante toutes.'),
    "talk.thieves_tides.artist.offer_dancer": ("You look like a man who's crossed the sea. Come up, sit down, and I'll dance for you: half a minute of fire.", "T'as l'air d'un homme qui a traversé la mer. Monte, assieds-toi, et je danse pour toi : une demi-minute de feu."),
    "talk.thieves_tides.artist.follow": ('This way, follow me!', 'Par ici, suis-moi !'),
    "talk.thieves_tides.artist.rooms_full": ('All the rooms are taken, come back in a moment.', 'Toutes les salles sont prises, reviens dans un moment.'),
    "talk.thieves_tides.artist.too_poor": ('%s doubloons, sailor. Come back when your purse is heavier.', '%s doublons, matelot. Reviens quand ta bourse sera plus lourde.'),
    "talk.thieves_tides.artist.lead_singer": ("Come, follow me upstairs: you'll have the best seat in the house.", "Viens, suis-moi à l'étage : tu auras la meilleure place."),
    "talk.thieves_tides.artist.lead_dancer": ('Follow me upstairs... and keep up!', "Suis-moi à l'étage… et ne traîne pas !"),
    "talk.thieves_tides.artist.this_way": ('This way, up the stairs!', "Par ici, l'escalier !"),
    "talk.thieves_tides.artist.come_in": ('Come in, sit down.', 'Entre, assieds-toi.'),
    "talk.thieves_tides.artist.left": ('Leaving already? Too bad for you.', 'Tu pars déjà ? Tant pis pour toi.'),
    "talk.thieves_tides.artist.thanks_song": ('That one was for you. Come back and see me, sailor.', "Celle-là, c'était pour toi. Reviens me voir, matelot."),
    "talk.thieves_tides.artist.thanks_dance": ('Phew! Hot enough for you? Come back when you like.', 'Ouf ! Assez chaud pour toi ? Reviens quand tu veux.'),
    "talk.thieves_tides.artist.begin_song": ('Listen... (%s)', 'Écoute… (%s)'),
    "talk.thieves_tides.artist.begin_dance": ('Music!', 'Musique !'),
    "talk.thieves_tides.artist.busy": ("I'm with someone, sailor. Wait your turn.", "Je suis avec quelqu'un, matelot. Attends ton tour."),
    "talk.thieves_tides.artist.stopped": ('As you wish. Another time, then.', 'Comme tu veux. Une autre fois, alors.'),
    "gui.thieves_tides.artist.stop_q": ('Shall she stop and go back down to the hall?', "Veux-tu qu'elle s'arrête et redescende dans la salle ?"),
    "gui.thieves_tides.artist.stop": ("That's enough, stop", 'Ça suffit, arrête'),
    "gui.thieves_tides.artist.go_on": ('Carry on', 'Continue'),
    "talk.thieves_tides.prisoner.0": ('Water... just a little water, sailor.', "De l'eau... juste un peu d'eau, matelot."),
    "talk.thieves_tides.prisoner.1": ('We were caught in the fog off the island. The whole crew... gone.', "On s'est fait prendre dans la brume au large de l'île. Tout l'équipage... disparu."),
    "talk.thieves_tides.prisoner.2": ("Don't look at me like that. The Admiral will come for us.", "Me regarde pas comme ça. L'Amiral viendra nous chercher."),
    "talk.thieves_tides.prisoner.officer.0": ('You are no pirate, I can see it. Get word to the nearest fort: they will pay you.', "Tu n'es pas un pirate, ça se voit. Préviens le fort le plus proche : ils te paieront."),
    "talk.thieves_tides.prisoner.officer.1": ('Copix keeps us alive to bargain with the Navy. He will be disappointed.', 'Copix nous garde en vie pour marchander avec la Marine. Il va être déçu.'),
    "talk.thieves_tides.prisoner.officer.2": ("Officer of His Majesty's Navy. I will not beg a pirate's friend.", 'Officier de la Marine royale. Je ne supplierai pas un ami des pirates.'),
    "entity.thieves_tides.sea_lord": ('Lord of the Seas', 'Seigneur des Mers'),
    "item.thieves_tides.sea_lord_spawn_egg": ('Lord of the Seas Spawn Egg', "Œuf d'apparition du Seigneur des Mers"),
    "entity.thieves_tides.water_blade": ('Water Blade', "Lame d'eau"),
    "entity.thieves_tides.thrown_keg": ('Rum Barrel', 'Tonneau de rhum'),
    "commands.thieves_tides.sealord.spawned": ('The Lord of the Seas stands before you (calm: /tides sealord calm off to let him fight).', "Le Seigneur des Mers se dresse devant toi (calme : /tides sealord calm off pour qu'il se batte)."),
    "commands.thieves_tides.sealord.none": ('No Lord of the Seas within 64 blocks.', 'Aucun Seigneur des Mers à moins de 64 blocs.'),
    "commands.thieves_tides.sealord.done": ('Done.', "C'est fait."),
    # the bosses' lines in a fight (BossSpeech): when it starts, taunts now and then, at some shares of their life,
    # when they kill a player, when they fall
    "speech.thieves_tides.sea_lord.engage": ("Another fool who thinks he can stand against the Lord of the Seas.", "Encore un fou qui croit pouvoir tenir tête au Seigneur des Mers."),
    "speech.thieves_tides.sea_lord.taunt.0": ("You are no match for me.", "Tu ne fais pas le poids."),
    "speech.thieves_tides.sea_lord.taunt.1": ("I have seen your kind before. They all sleep at the bottom of the sea.", "J'en ai vu d'autres, des comme toi. Ils dorment tous au fond de l'océan."),
    "speech.thieves_tides.sea_lord.taunt.2": ("I have conquered every shore of this world. What are you?", "J'ai conquis toute la surface de cette terre. Et toi, qu'es-tu ?"),
    "speech.thieves_tides.sea_lord.taunt.3": ("Kneel, and the sea may yet spare your bones.", "À genoux, et la mer épargnera peut-être tes os."),
    "speech.thieves_tides.sea_lord.taunt.4": ("Every tide in this world answers to me.", "Chaque marée de ce monde m'obéit."),
    "speech.thieves_tides.sea_lord.life75": ("Not bad... but the waves have not even begun to rise.", "Pas mal... Mais les vagues n'ont même pas commencé à se lever."),
    "speech.thieves_tides.sea_lord.life50": ("Enough! Let the sea swallow you whole!", "Assez joué ! Que la mer t'engloutisse !"),
    "speech.thieves_tides.sea_lord.life30": ("Only one man on this earth ever stood his ground before me: the Golden Knight. You are not him.", "Un seul homme sur cette terre m'a tenu tête : le Chevalier doré. Tu n'es pas lui."),
    "speech.thieves_tides.sea_lord.life15": ("Impossible... the Lord of the Seas does not fall to a gnat!", "Impossible... Le Seigneur des Mers ne tombe pas devant un moucheron !"),
    "speech.thieves_tides.sea_lord.kill": ("One more for the abyss.", "Un de plus pour les abysses."),
    "speech.thieves_tides.sea_lord.death": ("The sea... takes me back... Tell the Golden Knight... he is alone now...", "La mer... me reprend... Dis au Chevalier doré... qu'il est seul, désormais..."),
    # ---------------- an audience with the Admiral (client/AdmiralScreen), his orders (AdmiralJobs), the handcuffs
    "talk.thieves_tides.admiral.refused": ("You dare come before me? Out of my sight, before I change my mind and have you thrown in a cell below.", "Tu oses te présenter devant moi ? Hors de ma vue, avant que je change d'avis et te fasse jeter dans une cellule en bas."),
    "talk.thieves_tides.admiral.outlaw": ("A pirate in my office. Speak quickly.", "Un pirate dans mon bureau. Parle vite."),
    "talk.thieves_tides.admiral.suspect": ("Your name comes up in too many reports. Watch yourself.", "Ton nom revient dans trop de rapports. Tiens-toi à carreau."),
    "talk.thieves_tides.admiral.stranger": ("At ease. I do not know you yet, but my officers say you have not raised a blade against the Navy. That is a beginning. Pirates cross my waters every day: if you have a steady hand, I have work for you.", "Repos. Je ne te connais pas encore, mais mes officiers disent que tu n'as jamais levé la lame contre la Marine. C'est un début. Des pirates traversent mes eaux chaque jour : si tu as la main sûre, j'ai du travail pour toi."),
    "talk.thieves_tides.admiral.ally": ("Ah, you again. The reports speak well of you. The sea is a little cleaner since you started sailing it. Sit, if you can find a chair your size.", "Ah, te revoilà. Les rapports parlent bien de toi. La mer est un peu plus propre depuis que tu la navigues. Assieds-toi, si tu trouves une chaise à ta taille."),
    "talk.thieves_tides.admiral.privateer": ("My privateer. Half the Navy would not dare do what you do. I sign your letters of marque with pleasure: every pirate you sink is one less I have to burn.", "Mon corsaire. La moitié de la Marine n'oserait pas faire ce que tu fais. Je signe tes lettres de marque avec plaisir : chaque pirate que tu coules, c'est un de moins que j'aurai à brûler."),
    "talk.thieves_tides.admiral.hero": ("The hero of the Navy, in my office. They sing your name in every fort from here to the ice. If the day comes when I can no longer hold this rock, I would want it to be you who holds it.", "Le héros de la Marine, dans mon bureau. On chante ton nom dans chaque fort d'ici jusqu'aux glaces. Si un jour je ne peux plus tenir ce roc, je voudrais que ce soit toi qui le tiennes."),
    "talk.thieves_tides.admiral.story.1": ("I am the Admiral of the Navy. My men call me the Mad Dog, when they think I cannot hear them. I keep the name: a dog does not let go once it has bitten. My justice is absolute. A pirate is a pirate, whatever flag he hides behind.", "Je suis l'Amiral de la Marine. Mes hommes m'appellent le Chien fou, quand ils croient que je ne les entends pas. Je garde le surnom : un chien ne lâche pas, une fois qu'il a mordu. Ma justice est absolue. Un pirate reste un pirate, quel que soit le pavillon derrière lequel il se cache."),
    "talk.thieves_tides.admiral.story.2": ("The Burning Reef. Copix's fleet, caught in the strait at dawn. I set the reef ablaze and my grapeshot took his left arm. He fell into the sea and I believed him dead. The sea gave him back. Now he rules Tortuga, and every doubloon of that cursed island pays for the next ship they take from us. I never finish a job halfway.", "Le Récif Ardent. La flotte de Copix, prise dans le détroit à l'aube. J'ai embrasé le récif et ma mitraille lui a arraché le bras gauche. Il est tombé à la mer, je l'ai cru mort. La mer l'a recraché. Aujourd'hui il règne sur Tortuga, et chaque doublon de cette île maudite paie le prochain navire qu'ils nous prennent. Je ne laisse jamais un travail à moitié fait."),
    "talk.thieves_tides.admiral.story.3": ("Above Copix there is the Lord of the Seas. He boasts he has conquered every shore of this world. He is wrong. The land belongs to the Navy, and the Navy belongs to no one. Only one man ever stood before him and came back: the Golden Knight. Even I have only heard his name in whispers.", "Au-dessus de Copix, il y a le Seigneur des Mers. Il se vante d'avoir conquis toute la surface de cette terre. Il se trompe. La terre appartient à la Marine, et la Marine n'appartient à personne. Un seul homme lui a tenu tête et en est revenu : le Chevalier doré. Même moi, je n'ai entendu son nom qu'en murmures."),
    "talk.thieves_tides.admiral.story.4": ("You are standing on my rock. Two hundred blocks of open water all around: no ship comes near without my gunners seeing her. Below the waves, the prison: the deeper the cell, the worse the pirate. At the very bottom, the corsairs. And behind the netherite door... a beast we brought back from a Behemoth Moon. Do not feed it.", "Tu es sur mon roc. Deux cents blocs d'eau libre tout autour : aucun navire n'approche sans que mes canonniers le voient. Sous les vagues, la prison : plus la cellule est profonde, pire est le pirate. Tout au fond, les corsaires. Et derrière la porte de netherite... une bête que nous avons ramenée d'une Lune du Béhémoth. Ne la nourris pas."),
    "talk.thieves_tides.admiral.story.5": ("My orders are simple. Finish what I started at the Burning Reef. Send pirate ships to the bottom. Bring me pirates alive: weaken them, put the cuffs on, and walk them to me or to any of my officers. And if you meet a Grand Corsair, do not try to cuff him: kill him.", "Mes ordres sont simples. Finis ce que j'ai commencé au Récif Ardent. Envoie des navires pirates par le fond. Ramène-moi des pirates vivants : affaiblis-les, passe-leur les menottes, et conduis-les jusqu'à moi ou à n'importe lequel de mes officiers. Et si tu croises un Grand Corsaire, n'essaie pas de le menotter : tue-le."),
    "talk.thieves_tides.admiral.story.6": ("One last thing. My men are wounded, they rest, they go back to their posts. My guns never sleep. Raise your blade against the Navy, even once, and you will learn why the reef still burns.", "Une dernière chose. Mes hommes sont blessés, ils se reposent, ils retournent à leur poste. Mes canons ne dorment jamais. Lève ta lame contre la Marine, ne serait-ce qu'une fois, et tu apprendras pourquoi le récif brûle encore."),
    "gui.thieves_tides.admiral.tab.talk": ("Audience", "Audience"),
    "gui.thieves_tides.admiral.tab.orders": ("Orders", "Ordres"),
    "gui.thieves_tides.admiral.story_title.0": ("At Ease", "Repos"),
    "gui.thieves_tides.admiral.story_title.1": ("The Mad Dog", "Le Chien fou"),
    "gui.thieves_tides.admiral.story_title.2": ("The Burning Reef", "Le Récif Ardent"),
    "gui.thieves_tides.admiral.story_title.3": ("The Lord of the Seas", "Le Seigneur des Mers"),
    "gui.thieves_tides.admiral.story_title.4": ("The Admiral's Rock", "Le Roc de l'Amiral"),
    "gui.thieves_tides.admiral.story_title.5": ("Orders", "Les ordres"),
    "gui.thieves_tides.admiral.story_title.6": ("A Warning", "Un avertissement"),
    "gui.thieves_tides.admiral.job.copix": ("Kill Copix the Exterminator", "Tuer Copix l'Exterminateur"),
    "gui.thieves_tides.admiral.job.ships": ("Sink 3 pirate ships", "Couler 3 navires pirates"),
    "gui.thieves_tides.admiral.job.captures": ("Bring 5 pirates alive", "Ramener 5 pirates vivants"),
    "gui.thieves_tides.admiral.job.corsair": ("Kill a Grand Corsair", "Tuer un Grand Corsaire"),
    "gui.thieves_tides.admiral.hint.copix": ("Finish what he started at the Burning Reef", "Finir ce qu'il a commencé au Récif Ardent"),
    "gui.thieves_tides.admiral.hint.ships": ("Any pirate ship, as long as it sinks", "N'importe quel navire pirate, tant qu'il coule"),
    "gui.thieves_tides.admiral.hint.captures": ("Handcuffs given; hand them to an officer", "Menottes fournies ; livre-les à un officier"),
    "gui.thieves_tides.admiral.hint.corsair": ("They are too strong to be cuffed", "Trop forts pour être menottés"),
    "gui.thieves_tides.admiral.done_times": ("Done %s time(s)", "Accompli %s fois"),
    "gui.thieves_tides.admiral.pay": ("%s doubloons, +%s Navy standing", "%s doublons, +%s réputation Marine"),
    "gui.thieves_tides.admiral.take": ("Accept", "Accepter"),
    "gui.thieves_tides.admiral.claim": ("Report", "Rendre compte"),
    "gui.thieves_tides.admiral.drop": ("Give up", "Abandonner"),
    "message.thieves_tides.admiral.paid": ("⚓ The Admiral pays you %s doubloons: %s", "⚓ L'Amiral te verse %s doublons : %s"),
    "message.thieves_tides.admiral.job_done": ("⚓ Order carried out: %s. Report to the Admiral.", "⚓ Ordre exécuté : %s. Va rendre compte à l'Amiral."),
    "message.thieves_tides.admiral.job_progress": ("⚓ %s: %s / %s", "⚓ %s : %s / %s"),
    "item.thieves_tides.handcuffs": ("Handcuffs", "Menottes"),
    "item.thieves_tides.handcuffs.tip": ("Use on a pirate worn down to a third of his life", "S'utilise sur un pirate réduit au tiers de sa vie"),
    "message.thieves_tides.handcuffs.too_strong": ("Too strong to be bound: kill him.", "Trop fort pour être menotté : tue-le."),
    "message.thieves_tides.handcuffs.too_fresh": ("Still too strong: wear him down first.", "Encore trop vigoureux : affaiblis-le d'abord."),
    "message.thieves_tides.handcuffs.taken": ("%s is in irons. Bring him to a Navy officer.", "%s est aux fers. Conduis-le à un officier de la Marine."),
    "message.thieves_tides.handcuffs.delivered": ("%s is handed over to %s. +4 doubloons.", "%s est remis à %s. +4 doublons."),
    "advancements.thieves_tides.admiral_audience.title": ("An Audience", "Une audience"),
    "advancements.thieves_tides.admiral_audience.description": ("Speak with the Admiral", "Parle avec l'Amiral"),
    "advancements.thieves_tides.admiral_order.title": ("Under Orders", "Aux ordres"),
    "advancements.thieves_tides.admiral_order.description": ("Carry out one of the Admiral's orders", "Exécute un des ordres de l'Amiral"),
    "advancements.thieves_tides.admiral_copix.title": ("The Burning Reef, Finished", "Le Récif Ardent, achevé"),
    "advancements.thieves_tides.admiral_copix.description": ("Finish what the Admiral started: report Copix's death to him", "Finis ce que l'Amiral a commencé : rends-lui compte de la mort de Copix"),
    "advancements.thieves_tides.admiral_all_orders.title": ("The Admiral's Right Hand", "Le bras droit de l'Amiral"),
    "advancements.thieves_tides.admiral_all_orders.description": ("Carry out all four of the Admiral's orders", "Exécute les quatre ordres de l'Amiral"),
    "advancements.thieves_tides.handcuffs.title": ("In Irons", "Aux fers"),
    "advancements.thieves_tides.handcuffs.description": ("Take a pirate alive with handcuffs", "Capture un pirate vivant avec des menottes"),
    "advancements.thieves_tides.prisoner_delivered.title": ("Delivered", "Livré"),
    "advancements.thieves_tides.prisoner_delivered.description": ("Hand a captured pirate over to the Navy", "Remets un pirate capturé à la Marine"),
    "speech.thieves_tides.admiral.engage": ("A pirate. Your only place is at the end of my blade.", "Un pirate. Ta seule place est au bout de ma lame."),
    "speech.thieves_tides.admiral.taunt.0": ("Absolute justice knows no mercy.", "La justice absolue ne connaît pas la pitié."),
    "speech.thieves_tides.admiral.taunt.1": ("I took Copix's arm. I will take your head.", "J'ai pris le bras de Copix. Je prendrai ta tête."),
    "speech.thieves_tides.admiral.taunt.2": ("Run if you like. The ashes of the ones who ran are no different.", "Fuis si tu veux. Les cendres de ceux qui fuient ne sont pas différentes."),
    "speech.thieves_tides.admiral.taunt.3": ("A pirate's sins burn the same as his flesh.", "Les crimes d'un pirate brûlent comme sa chair."),
    "speech.thieves_tides.admiral.taunt.4": ("The Navy does not negotiate with vermin.", "La Marine ne négocie pas avec la vermine."),
    "speech.thieves_tides.admiral.life70": ("Still standing? Interesting. It will not last.", "Encore debout ? Intéressant. Ça ne durera pas."),
    "speech.thieves_tides.admiral.life40": ("You made me put out my cigar... Burn!", "Tu m'as obligé à jeter mon cigare... Brûle !"),
    "speech.thieves_tides.admiral.life20": ("I will not fall to vermin like you!", "Je ne tomberai pas face à de la vermine comme toi !"),
    "speech.thieves_tides.admiral.kill": ("Justice is done.", "Justice est faite."),
    "speech.thieves_tides.admiral.death": ("The Navy... will remember... your name...", "La Marine... n'oubliera pas... ton nom..."),
    "entity.thieves_tides.admiral": ('The Admiral, "Mad Dog"', "L'Amiral, « le Chien fou »"),
    "item.thieves_tides.admiral_spawn_egg": ('Admiral Spawn Egg', "Œuf d'apparition de l'Amiral"),
    "entity.thieves_tides.admiral_fire": ("Admiral's Fire", "Feu de l'Amiral"),
    "commands.thieves_tides.admiral.spawned": ('The Admiral stands before you (calm: /tides admiral calm off to let him fight).', "L'Amiral se dresse devant toi (calme : /tides admiral calm off pour qu'il se batte)."),
    "commands.thieves_tides.admiral.none": ('No Admiral within 64 blocks.', 'Aucun Amiral à moins de 64 blocs.'),
    "advancements.thieves_tides.navy_base.title": ("The Admiral's Rock", "Le Roc de l'Amiral"),
    "advancements.thieves_tides.navy_base.description": ("Find the Admiral's fortress, alone in the open sea", "Trouve la forteresse de l'Amiral, seule en pleine mer"),
    "advancements.thieves_tides.navy_base_prison.title": ("Below the Waves", "Sous les vagues"),
    "advancements.thieves_tides.navy_base_prison.description": ("Go down to the deepest floor of the Admiral's prison", "Descends au plus profond de la prison de l'Amiral"),
    # ---------------- (05/12) the life of the fortress: the prison's guards, the garrison's day
    "advancements.thieves_tides.admiral_inspection.title": ("Attention!", "Garde-à-vous !"),
    "advancements.thieves_tides.admiral_inspection.description": ("Be there when the Admiral inspects his fortress and his men salute him",
                                                                  "Sois là quand l'Amiral inspecte sa forteresse et que ses hommes le saluent"),
    # ---------------- (05/12) the enchantments of the seas
    "enchantment.thieves_tides.quick_reload": ("Quick Reload", "Rechargement rapide"),
    "enchantment.thieves_tides.quick_reload.desc": ("Pistols and muskets reload 20% faster per level.", "Les pistolets et mousquets rechargent 20 % plus vite par niveau."),
    "enchantment.thieves_tides.heavy_caliber": ("Heavy Caliber", "Gros calibre"),
    "enchantment.thieves_tides.heavy_caliber.desc": ("Pistol and musket balls deal 15% more damage per level.", "Les balles de pistolet et de mousquet infligent 15 % de dégâts en plus par niveau."),
    "enchantment.thieves_tides.piercing_ball": ("Piercing Ball", "Balle perforante"),
    "enchantment.thieves_tides.piercing_ball.desc": ("The ball goes through one more enemy per level.", "La balle traverse un ennemi de plus par niveau."),
    "enchantment.thieves_tides.grapeshot": ("Grapeshot", "Mitraille"),
    "enchantment.thieves_tides.grapeshot.desc": ("Fires five balls in a cone, each with a third of the damage.", "Tire cinq balles en cône, chacune avec un tiers des dégâts."),
    "enchantment.thieves_tides.lunge": ("Lunge", "Fente"),
    "enchantment.thieves_tides.lunge.desc": ("The Lunge key (G) throws you forward, striking everyone in your way. Further and more often with each level.",
                                             "La touche Fente (G) te projette en avant et frappe tous ceux sur ton passage. Plus loin et plus souvent à chaque niveau."),
    "enchantment.thieves_tides.plunder": ("Plunder", "Pillage"),
    "enchantment.thieves_tides.plunder.desc": ("Pirates and Navy men you kill with it may drop doubloons.", "Les pirates et les marins de la Marine tués avec peuvent lâcher des doublons."),
    "key.thieves_tides.lunge": ("Lunge (enchanted sword)", "Fente (épée enchantée)"),
    "advancements.thieves_tides.enchanted_shot.title": ("Custom Powder", "Poudre sur mesure"),
    "advancements.thieves_tides.enchanted_shot.description": ("Fire a pistol or a musket with an enchantment of the seas", "Tire avec un pistolet ou un mousquet portant un enchantement des mers"),
    "advancements.thieves_tides.lunge_hit.title": ("En Garde!", "En garde !"),
    "advancements.thieves_tides.lunge_hit.description": ("Strike an enemy with a lunge", "Frappe un ennemi d'une fente"),
    "advancements.thieves_tides.plunder.title": ("Spoils of War", "Butin de guerre"),
    "advancements.thieves_tides.plunder.description": ("Plunder doubloons from a fallen pirate or Navy man", "Récupère des doublons sur un pirate ou un marin tombé grâce à Pillage"),
    "enchantment.thieves_tides.broadside": ("Broadside", "Bordée"),
    "enchantment.thieves_tides.broadside.desc": ("Pistol only: fires two shots before reloading.", "Pistolet seulement : tire deux coups avant de recharger."),
    "enchantment.thieves_tides.sea_legs": ("Sea Legs", "Pied marin"),
    "enchantment.thieves_tides.sea_legs.desc": ("Boots: on a ship, no more knockback and you walk 25% faster.", "Bottes : sur un navire, plus aucun recul et tu marches 25 % plus vite."),
    "enchantment.thieves_tides.sea_wolf": ("Sea Wolf", "Loup de mer"),
    "enchantment.thieves_tides.sea_wolf.desc": ("Helmet: under water, you breathe and see in the dark.", "Casque : sous l'eau, tu respires et tu vois dans le noir."),
    "advancements.thieves_tides.broadside.title": ("Full Broadside", "Bordée complète"),
    "advancements.thieves_tides.broadside.description": ("Fire both shots of a Broadside pistol", "Tire les deux coups d'un pistolet Bordée"),
    "advancements.thieves_tides.sea_legs.title": ("Steady as She Goes", "Bien campé"),
    "advancements.thieves_tides.sea_legs.description": ("Take a blow on a ship without taking a step back, thanks to Sea Legs", "Encaisse un coup sur un navire sans reculer d'un pas, grâce à Pied marin"),
    "advancements.thieves_tides.sea_wolf.title": ("Old Sea Wolf", "Vieux loup de mer"),
    "advancements.thieves_tides.sea_wolf.description": ("Dive with a Sea Wolf helmet", "Plonge avec un casque Loup de mer"),
    "entity.thieves_tides.navy_warden": ("Prison Guard", "Gardien de prison"),
    "entity.thieves_tides.navy_warden.rank0": ("Prison Guard", "Gardien"),
    "entity.thieves_tides.navy_warden.rank1": ("Head Guard", "Gardien-chef"),
    "entity.thieves_tides.navy_warden.rank2": ("Master Jailer", "Maître geôlier"),
    "item.thieves_tides.navy_warden_spawn_egg": ("Prison Guard Spawn Egg", "Œuf d'apparition de gardien de prison"),
    "talk.thieves_tides.warden.0.0": ("First level of the Admiral's prison. I keep the deckhands and the gunners: rabble, but rabble that bites.",
                                      "Premier niveau de la prison de l'Amiral. Ici je garde les matelots et les canonniers : de la racaille, mais de la racaille qui mord."),
    "talk.thieves_tides.warden.0.1": ("You find it dangerous here? Down below it is worse. And the further down you go, the worse it gets.",
                                      "Tu trouves que c'est dangereux ici ? En bas, c'est encore plus dangereux. Et plus on descend, pire c'est."),
    "talk.thieves_tides.warden.0.2": ("Keep away from the bars. These ones spit, and they are the gentle ones.",
                                      "Ne t'approche pas des barreaux. Ceux-là crachent, et ce sont les plus gentils."),
    "talk.thieves_tides.warden.0.3": ("The stairs go down to the captains. Show your face to the Head Guard before you set foot there.",
                                      "L'escalier descend chez les capitaines. Présente-toi au Gardien-chef avant d'y mettre les pieds."),
    "talk.thieves_tides.warden.1.0": ("Second level: the captains. They have commanded ships, and behind bars they still know how to be obeyed.",
                                      "Deuxième niveau : les capitaines. Ils ont commandé des navires, et derrière les barreaux ils savent encore se faire obéir."),
    "talk.thieves_tides.warden.1.1": ("Up there they keep the small fry. Here we keep the ones who gave the orders. Down below... we keep what nobody else could.",
                                      "Là-haut, on garde le menu fretin. Ici, ceux qui donnaient les ordres. En bas... ce que personne d'autre n'a su garder."),
    "talk.thieves_tides.warden.1.2": ("I open no cell without the Admiral's written order. None.",
                                      "Je n'ouvre aucune cellule sans un ordre écrit de l'Amiral. Aucune."),
    "talk.thieves_tides.warden.1.3": ("If the first level frightened you, turn back now. The Master Jailer does not repeat himself.",
                                      "Si le premier niveau t'a fait peur, fais demi-tour. Le Maître geôlier ne répète jamais deux fois."),
    "talk.thieves_tides.warden.2.0": ("Third level. The deepest. Here sleep the Grand Corsairs... and the beast behind the netherite door.",
                                      "Troisième niveau. Le plus profond. Ici dorment les Grands Corsaires... et la bête derrière la porte de netherite."),
    "talk.thieves_tides.warden.2.1": ("Nobody escapes from here. Those who tried are feeding the fish.",
                                      "Personne ne s'évade d'ici. Ceux qui ont essayé nourrissent les poissons."),
    "talk.thieves_tides.warden.2.2": ("Below us there is only rock and the sea. You stand at the bottom of the Admiral's hell.",
                                      "Sous nos pieds, il n'y a plus que la roche et la mer. Tu es au fond de l'enfer de l'Amiral."),
    "talk.thieves_tides.warden.2.3": ("Thirty years I have kept these keys. Not one of them has ever left my belt.",
                                      "Trente ans que je garde ces clés. Pas une n'a jamais quitté ma ceinture."),
    "talk.thieves_tides.life.teach.0": ("A gun is loaded by the muzzle, gentlemen. Whoever loads it by the breech will answer to me.",
                                        "Un canon se charge par la gueule, messieurs. Celui qui le charge par la culasse aura affaire à moi."),
    "talk.thieves_tides.life.teach.1": ("Port is left, starboard is right. Write it down, and write it big.",
                                        "Bâbord, c'est à gauche ; tribord, c'est à droite. Notez-le, et notez-le en gros."),
    "talk.thieves_tides.life.teach.2": ("A pirate always runs before the wind. Take the wind from him, and you have him.",
                                        "Un pirate fuit toujours vent arrière. Prenez-lui le vent, et vous le tenez."),
    "talk.thieves_tides.life.teach.3": ("Who can tell me the range of a long gun? Nobody? Again tomorrow, then.",
                                        "Qui peut me donner la portée d'un canon long ? Personne ? On recommence demain, alors."),
    "talk.thieves_tides.life.teach.4": ("Eyes on the board! The sea forgives no inattention, and neither do I.",
                                        "Les yeux au tableau ! La mer ne pardonne aucune distraction, et moi non plus."),
    "talk.thieves_tides.life.teach.5": ("A star, a compass, a chart: with those three a sailor is never lost.",
                                        "Une étoile, un compas, une carte : avec ces trois-là, un marin n'est jamais perdu."),
    "talk.thieves_tides.life.teach.6": ("The Admiral took the Black Reef with two frigates. Study how, and you may take a third.",
                                        "L'Amiral a pris le Récif Noir avec deux frégates. Étudiez comment, et vous en prendrez peut-être une troisième."),
    "talk.thieves_tides.life.teach.7": ("Quiet at the back! Do you think the pirates will wait for you to finish chatting?",
                                        "Silence au fond ! Vous croyez que les pirates vont attendre que vous ayez fini de bavarder ?"),
    "talk.thieves_tides.life.cook.0": ("Soup's on! Whoever comes late eats what's left.", "À la soupe ! Le dernier arrivé mange les restes."),
    "talk.thieves_tides.life.cook.1": ("Who took the salt again?", "Qui a encore pris le sel ?"),
    "talk.thieves_tides.life.cook.2": ("Fish again today. Complain to the sea.", "Encore du poisson aujourd'hui. Plaignez-vous à la mer."),
    "talk.thieves_tides.life.cook.3": ("Out of my kitchen unless you are carrying wood!", "Hors de ma cuisine, à moins de porter du bois !"),
    "talk.thieves_tides.life.cook.4": ("The Admiral's dish first. Then the rest of you.", "Le plat de l'Amiral d'abord. Ensuite le reste d'entre vous."),
    "talk.thieves_tides.life.eat.0": ("Pass the bread, will you?", "Fais passer le pain, tu veux ?"),
    "talk.thieves_tides.life.eat.1": ("Still better than the biscuits on board.", "Toujours meilleur que les biscuits du bord."),
    "talk.thieves_tides.life.eat.2": ("They say the Admiral sank three pirate ships by himself last month.", "Il paraît que l'Amiral a coulé trois navires pirates à lui tout seul le mois dernier."),
    "talk.thieves_tides.life.eat.3": ("Guard duty on the walls tonight. Again.", "De garde sur les remparts ce soir. Encore."),
    "talk.thieves_tides.life.eat.4": ("Did you hear the beast down below last night?", "T'as entendu la bête, en bas, cette nuit ?"),
    "talk.thieves_tides.life.train.0": ("One, two! One, two!", "Une, deux ! Une, deux !"),
    "talk.thieves_tides.life.train.1": ("Keep your guard up, the pirates won't wait!", "Garde haute, les pirates ne t'attendront pas !"),
    "talk.thieves_tides.life.train.2": ("That dummy hits back harder than you.", "Ce mannequin frappe plus fort que toi."),
    "talk.thieves_tides.life.train.3": ("Again! Until your arm falls off!", "Encore ! Jusqu'à ce que le bras t'en tombe !"),
    "talk.thieves_tides.life.lounge.0": ("A calm sea today. Too calm.", "La mer est calme aujourd'hui. Trop calme."),
    "talk.thieves_tides.life.lounge.1": ("My leave is in three weeks. Three!", "Ma permission, c'est dans trois semaines. Trois !"),
    "talk.thieves_tides.life.lounge.2": ("Did you see the size of the guns on the new tower?", "T'as vu la taille des canons sur la nouvelle tour ?"),
    "talk.thieves_tides.life.lounge.3": ("If the Admiral catches us idling, we'll be scrubbing the decks till dawn.", "Si l'Amiral nous voit traîner, on récure les ponts jusqu'à l'aube."),
    "talk.thieves_tides.life.work.0": ("Hand me the tongs. No, the other ones.", "Passe-moi la pince. Non, l'autre."),
    "talk.thieves_tides.life.work.1": ("A hundred arrows before noon, the sergeant said.", "Cent flèches avant midi, a dit le sergent."),
    "talk.thieves_tides.life.work.2": ("This chart is wrong. The reef is two leagues further north.", "Cette carte est fausse. Le récif est deux lieues plus au nord."),
    "advancements.thieves_tides.navy_base_mess.title": ("Soup's On!", "À la soupe !"),
    "advancements.thieves_tides.navy_base_mess.description": ("Come by the mess hall of the Admiral's fortress while the garrison is eating",
                                                              "Passe au réfectoire de la forteresse de l'Amiral pendant le repas de la garnison"),
    "advancements.thieves_tides.navy_base_class.title": ("Front Row", "Au premier rang"),
    "advancements.thieves_tides.navy_base_class.description": ("Attend a lesson of the Navy's instructors in the Admiral's fortress",
                                                               "Assiste à une leçon des instructeurs de la Marine dans la forteresse de l'Amiral"),
    "advancements.thieves_tides.navy_base_wardens.title": ("All the Way Down", "Le tour des niveaux"),
    "advancements.thieves_tides.navy_base_wardens.description": ("Speak with the guards of all three levels of the Admiral's prison",
                                                                 "Parle aux gardiens des trois niveaux de la prison de l'Amiral"),
    "advancements.thieves_tides.admiral_seen.title": ('The Mad Dog', 'Le Chien fou'),
    "advancements.thieves_tides.admiral_seen.description": ('Be there when the Admiral draws his sword of fire', "Sois là quand l'Amiral dégaine son épée de feu"),
    "advancements.thieves_tides.admiral_duel.title": ('Steel Against Fire', 'Le fer contre le feu'),
    "advancements.thieves_tides.admiral_duel.description": ('Fight the Admiral', "Affronte l'Amiral"),
    "advancements.thieves_tides.admiral_inferno.title": ('Through the Circle of Fire', 'À travers le cercle de feu'),
    "advancements.thieves_tides.admiral_inferno.description": ("Survive the Admiral's Inferno Circle", "Survis au Cercle infernal de l'Amiral"),
    "advancements.thieves_tides.admiral_burned.title": ('Burnt to Ashes', 'Réduit en cendres'),
    "advancements.thieves_tides.admiral_burned.description": ('Be killed by the Admiral', "Fais-toi tuer par l'Amiral"),
    "advancements.thieves_tides.admiral_slain.title": ('The Mad Dog Is Put Down', 'Le Chien fou est abattu'),
    "advancements.thieves_tides.admiral_slain.description": ('Kill the Admiral', "Tue l'Amiral"),
    "block.thieves_tides.copix_throne": ("Copix's Throne", 'Trône de Copix'),
    "block.thieves_tides.admiral_seat": ("Admiral's Seat", "Siège de l'Amiral"),
    "block.thieves_tides.admiral_desk": ("Admiral's Desk", "Bureau de l'Amiral"),
    "advancements.thieves_tides.admiral_office.title": ("Change of Command", "Passation de commandement"),
    "advancements.thieves_tides.admiral_office.description": ("Take the Admiral's seat or his desk", "Prends le siège ou le bureau de l'Amiral"),
    "gui.thieves_tides.logbook.page1": ("⚓ The Navy's Esteem", "⚓ L'estime de la Marine"),
    "gui.thieves_tides.logbook.page2": ("☠ The Brethren of the Coast", "☠ Les Frères de la Côte"),
    "gui.thieves_tides.logbook.brethren": ("☠ The Brethren of the Coast", "☠ Les Frères de la Côte"),
    "gui.thieves_tides.logbook.pirate_rep": ("Pirate standing: %s — %s", "Réputation pirate : %s — %s"),
    "gui.thieves_tides.logbook.tortuga.open": ("Tortuga welcomes you: walk in and trade.", "Tortuga t'accueille : entre et commerce."),
    "gui.thieves_tides.logbook.tortuga.closed": ("Tortuga is closed to you (Deckhand needed).", "Tortuga t'est fermée (il faut être Matelot)."),
    "gui.thieves_tides.logbook.navy.gain": ("Gain: kill pirates (+1 to +10), defend a fort (+5 and more), contracts and medallions, retake a fallen fort (+15).",
                                            "Gagner : tuer des pirates (+1 à +10), défendre un fort (+5 et plus), contrats et médaillons, reprendre un fort tombé (+15)."),
    "gui.thieves_tides.logbook.navy.lose": ("Lose: hit a sailor or a merchant (-2), kill a sailor (-15) or a merchant (-10), lose your fort (-8).",
                                            "Perdre : frapper un marin ou un marchand (-2), tuer un marin (-15) ou un marchand (-10), perdre son fort (-8)."),
    "gui.thieves_tides.logbook.navy.ranks": ("Ranks: Outlaw (-100), Suspect (-39), Stranger (0), Ally (20), Privateer (45), Hero (75).",
                                             "Grades : Hors-la-loi (-100), Suspect (-39), Inconnu (0), Allié (20), Corsaire (45), Héros (75)."),
    "gui.thieves_tides.logbook.navy.outlaw": ("Outlaw: sailors and fort guns attack you on sight, the Navy won't trade and takes your fort away.",
                                              "Hors-la-loi : marins et canons des forts t'attaquent à vue, la Marine refuse de commercer et te retire ton fort."),
    "gui.thieves_tides.logbook.navy.suspect": ("Suspect or worse: no fort will be given to you.", "Suspect ou pire : aucun fort ne te sera confié."),
    "gui.thieves_tides.logbook.navy.time": ("A bad name fades by 1 point a day. Fastest way back: hunt pirates.",
                                            "Une mauvaise réputation remonte de 1 point par jour. Le plus rapide : chasser les pirates."),
    "gui.thieves_tides.logbook.navy.copix": ("Kill Copix the Exterminator: you become a Hero of the Navy at once.",
                                             "Tue Copix L'exterminateur : tu deviens aussitôt Héros de la Marine."),
    "gui.thieves_tides.logbook.brethren.gain": ("Gain: kill merchants (+6), sailors (+5), officers (+10), commanders (+15).",
                                                "Gagner : tuer des marchands (+6), des marins (+5), des officiers (+10), des commandants (+15)."),
    "gui.thieves_tides.logbook.brethren.lose": ("Lose: kill pirates (-2 to -40), worse still in Tortuga.", "Perdre : tuer des pirates (-2 à -40), pire encore à Tortuga."),
    "gui.thieves_tides.logbook.brethren.ranks": ("Ranks: Enemy (<0), Stranger (0), Deckhand (20), Brother of the Coast (50), Legend (80).",
                                                 "Grades : Ennemi (<0), Inconnu (0), Matelot (20), Frère de la Côte (50), Légende (80)."),
    "gui.thieves_tides.logbook.brethren.friend": ("Deckhand: Tortuga lets you in and trades (cheaper as you rise). Legend: pirates at sea leave you alone.",
                                                  "Matelot : Tortuga te laisse entrer et commercer (moins cher en montant). Légende : les pirates du large te laissent en paix."),
    "gui.thieves_tides.logbook.brethren.map": ("Map to Tortuga: carried by every 25th pirate you kill (%s/%s), or given by a fort officer after 10 raids.",
                                               "Carte de Tortuga : portée par chaque 25e pirate tué (%s/%s), ou offerte par l'officier d'un fort après 10 raids."),
    "gui.thieves_tides.logbook.brethren.copix": ("Kill Copix: your pirate standing goes back to zero. He returns 5 days later.",
                                                 "Tuer Copix remet ta réputation pirate à zéro. Il revient 5 jours plus tard."),
    "advancements.thieves_tides.tortuga.title": ("Tortuga!", "Tortuga !"),
    "advancements.thieves_tides.tortuga.description": ("Set foot in Tortuga, the den of the Brethren of the Coast", "Pose le pied à Tortuga, le repaire des Frères de la Côte"),
    "advancements.thieves_tides.brethren.title": ("Brother of the Coast", "Frère de la Côte"),
    "advancements.thieves_tides.brethren.description": ("Become a Brother of the Coast", "Deviens Frère de la Côte"),
    "advancements.thieves_tides.tortuga_legend.title": ("Legend of Tortuga", "Légende de Tortuga"),
    "advancements.thieves_tides.tortuga_legend.description": ("Reach the highest standing with the pirates", "Atteins la plus haute réputation auprès des pirates"),
    "advancements.thieves_tides.copix_slain.title": ("The Right Hand Falls", "Le bras droit est tombé"),
    "advancements.thieves_tides.copix_slain.description": ("Kill Copix the Exterminator, right hand of the Lord of the Seas", "Tue Copix L'exterminateur, bras droit du Seigneur des Mers"),
})
w(os.path.join(A, "lang", "en_us.json"), {k: v[0] for k, v in L.items()})
for code in ("fr_fr", "fr_ca"):
    w(os.path.join(A, "lang", code + ".json"), {k: v[1] for k, v in L.items()})

# ------------------------------------------------------------------ sounds
sounds = {}
for name, dist in (("cannon_fire", 64), ("pistol_shot", 28), ("musket_shot", 32), ("raid_horn", 80), ("war_drum", 32), ("ship_bell", 48)):
    sounds[name] = {"subtitle": "subtitles.thieves_tides." + name, "sounds": [{"name": M + name, "attenuation_distance": dist}]}
for name, path in ([("piano.song.%d" % i, "piano_%d" % i) for i in range(1, 5)] + [("singer.song.%d" % i, "singer_%d" % i) for i in range(5)]
                   + [("dance.song", "dance")]):
    sounds[name] = {"subtitle": "subtitles.thieves_tides.music", "sounds": [{"name": M + "music/" + path, "stream": True, "attenuation_distance": 28}]}
# the Lord's flagship: her dark music, heard all around her (tools/make_lord_music.py)
sounds["lord_ship.music"] = {"subtitle": "subtitles.thieves_tides.lord_music", "sounds": [{"name": M + "music/sea_lord_ship", "stream": True, "attenuation_distance": 112}]}
w(os.path.join(A, "sounds.json"), sounds)

# ------------------------------------------------------------------ recipes
R = os.path.join(D, "recipes")
shutil.rmtree(R, ignore_errors=True)


def shaped(name, pattern, key, result, count=1, cond=None, category="equipment"):
    r = {"type": "minecraft:crafting_shaped", "category": category, "pattern": pattern,
         "key": {k: ({"tag": v[1:]} if v.startswith("#") else {"item": v}) for k, v in key.items()}, "result": {"item": result, "count": count}}
    if cond:
        r = {"type": "forge:conditional", "recipes": [{"conditions": [{"type": "forge:mod_loaded", "modid": cond}], "recipe": r}]}
    w(os.path.join(R, name + ".json"), r)


shaped("pirate_saber", ["  I", " I ", "CS "], {"I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot", "S": "minecraft:stick"}, M + "pirate_saber")
shaped("pirate_saber_steel", ["  T", " T ", "CS "], {"T": "#forge:ingots/steel", "C": "#forge:ingots/brass", "S": "minecraft:stick"}, M + "pirate_saber", cond="create")
shaped("navy_cutlass", ["  D", " D ", "GS "], {"D": "minecraft:diamond", "G": "minecraft:gold_ingot", "S": "minecraft:stick"}, M + "navy_cutlass")
shaped("captain_saber", ["  D", "OD ", "SO "], {"D": "minecraft:diamond", "O": M + "doubloon", "S": M + "pirate_saber"}, M + "captain_saber")
shaped("great_saber", ["  D", "BD ", "CB "], {"D": "minecraft:diamond", "B": "minecraft:gold_block", "C": M + "navy_cutlass"}, M + "great_saber")
shaped("flintlock_pistol", ["IIF", " PT"], {"I": "minecraft:iron_ingot", "F": "minecraft:flint", "P": "#minecraft:planks", "T": "minecraft:tripwire_hook"}, M + "flintlock_pistol")
shaped("flintlock_pistol_brass", ["BBF", " PT"], {"B": "#forge:ingots/brass", "F": "minecraft:flint", "P": "#minecraft:planks", "T": "create:andesite_alloy"},
       M + "flintlock_pistol", cond="create")
shaped("musket", ["IIF", "IPT", " PP"], {"I": "minecraft:iron_ingot", "F": "minecraft:flint", "P": "#minecraft:planks", "T": "minecraft:tripwire_hook"}, M + "musket")
shaped("cannonball", ["NIN", "III", "NIN"], {"N": "minecraft:iron_nugget", "I": "minecraft:iron_ingot"}, M + "cannonball", 4)
# with Behemoth Moon: its basalt and the cloth of its Crescent people (added next to the iron ball, which stays as it is)
shaped("basalt_cannonball", ["CCC", "CBC", "CCC"], {"C": M + "cannonball", "B": "behemothmoon:fragment_de_basalte"}, M + "basalt_cannonball", 8, cond="behemothmoon")
shaped("crescent_sails", ["TTT", "CNC", "TTT"], {"T": "behemothmoon:toile_du_croissant", "C": "behemothmoon:cordage_du_croissant", "N": "behemothmoon:black_nickel_ingot"},
       M + "crescent_sails", cond="behemothmoon")
shaped("pirate_cannon", ["III", "LGL", "S S"], {"I": "minecraft:iron_block", "L": "#minecraft:logs", "G": "minecraft:gunpowder", "S": "#minecraft:wooden_slabs"}, M + "pirate_cannon")
shaped("pirate_cannon_steel", ["TTT", "LGL", "S S"], {"T": "#forge:storage_blocks/steel", "L": "#minecraft:logs", "G": "minecraft:gunpowder", "S": "#minecraft:wooden_slabs"},
       M + "pirate_cannon", 2, cond="mekanism")
# the tavern's and the cabaret's furniture (Copix's throne is not made: it is taken from him)
shaped("handcuffs", ["ICI"], {"I": "minecraft:iron_ingot", "C": "minecraft:chain"}, M + "handcuffs", 2, category="equipment")
shaped("tavern_table", ["PPP", "S S", "S S"], {"P": "#minecraft:planks", "S": "minecraft:stick"}, M + "tavern_table", 1, category="building")
shaped("tavern_chair", ["S  ", "LLL", "S S"], {"L": "#minecraft:wooden_slabs", "S": "minecraft:stick"}, M + "tavern_chair", 2, category="building")
shaped("tavern_bench", ["LLL", "S S"], {"L": "#minecraft:wooden_slabs", "S": "minecraft:stick"}, M + "tavern_bench", 2, category="building")
shaped("bar_stool", [" L ", "S S"], {"L": "#minecraft:wooden_slabs", "S": "minecraft:stick"}, M + "bar_stool", 2, category="building")
shaped("piano", ["QQQ", "DND", "DID"], {"Q": "minecraft:quartz", "D": "minecraft:dark_oak_planks", "N": "minecraft:note_block", "I": "minecraft:iron_ingot"},
       M + "piano", 1, category="building")
w(os.path.join(R, "logbook.json"), {"type": "minecraft:crafting_shapeless", "category": "misc",
    "ingredients": [{"item": "minecraft:book"}, {"item": "minecraft:ink_sac"}, {"item": M + "doubloon"}], "result": {"item": M + "logbook"}})
shaped("ship_wheel", ["SSS", "SPS", "SFS"], {"S": "minecraft:stick", "P": "#minecraft:planks", "F": "#minecraft:wooden_fences"}, M + "ship_wheel")
shaped("rum", ["CCC", "SWS", "BBB"], {"C": "minecraft:sugar_cane", "S": "minecraft:sugar", "W": "minecraft:water_bucket", "B": "minecraft:glass_bottle"}, M + "rum", 3)
w(os.path.join(R, "rum_cooking_pot.json"), {"type": "forge:conditional", "recipes": [{"conditions": [{"type": "forge:mod_loaded", "modid": "farmersdelight"}], "recipe": {
    "type": "farmersdelight:cooking", "recipe_book_tab": "drinks", "ingredients": [{"item": "minecraft:sugar_cane"}, {"item": "minecraft:sugar_cane"}, {"item": "minecraft:sugar"}],
    "result": {"item": M + "rum"}, "container": {"item": "minecraft:glass_bottle"}, "experience": 0.35, "cookingtime": 200}}]})
w(os.path.join(R, "cannonball_compacting.json"), {"type": "forge:conditional", "recipes": [{"conditions": [{"type": "forge:mod_loaded", "modid": "create"}], "recipe": {
    "type": "create:compacting", "ingredients": [{"item": "minecraft:iron_ingot"}, {"item": "minecraft:iron_ingot"}, {"item": "minecraft:iron_ingot"}],
    "results": [{"item": M + "cannonball", "count": 4}]}}]})
w(os.path.join(R, "doubloon_to_gold.json"), {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": M + "doubloon"}],
                                             "result": {"item": "minecraft:gold_nugget", "count": 3}})

# ------------------------------------------------------------------ tags and Epic Fight weapon type
w(os.path.join(D, "tags", "items", "cannonballs.json"), {"replace": False, "values": [M + "cannonball", M + "basalt_cannonball", {"id": "smallships:cannon_ball", "required": False},
                                                                                     {"id": "supplementaries:cannonball", "required": False}]})
w(os.path.join(DATA, "minecraft", "tags", "blocks", "mineable", "axe.json"), {"replace": False, "values": [M + "pirate_cannon", M + "ship_wheel", M + "lord_wheel"]})
w(os.path.join(DATA, "minecraft", "tags", "items", "swords.json"), {"replace": False, "values": [M + "pirate_saber", M + "captain_saber", M + "navy_cutlass", M + "great_saber"]})
# the musket is held and aimed like a crossbow by Epic Fight (FlintlockItem sets the crossbow "Charged" tag while aiming)
w(os.path.join(D, "capabilities", "weapons", "musket.json"), {"attributes": {"common": {"impact": 0.8}}, "type": "epicfight:crossbow"})
# the pistol has no capability: held normally; CannonClient makes Epic Fight play the crossbow aim while it is aimed
w(os.path.join(D, "capabilities", "weapons", "great_saber.json"), {"attributes": {"common": {"impact": 2.6, "max_strikes": 3}}, "type": "epicfight:longsword"})


# ------------------------------------------------------------------ loot
def item(name, mn=1, mx=1, weight=1, extra=None):
    e = {"type": "minecraft:item", "name": name, "weight": weight}
    fn = []
    if (mn, mx) != (1, 1):
        fn.append({"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": mn, "max": mx}})
    if extra:
        fn += extra
    if fn:
        e["functions"] = fn
    return e


def pool(entries, rolls=1, chance=None):
    p = {"rolls": rolls, "entries": entries}
    if chance:
        p["conditions"] = [{"condition": "minecraft:random_chance", "chance": chance}]
    return p


def table(path, kind, pools):
    w(os.path.join(D, "loot_tables", path + ".json"), {"type": "minecraft:" + kind, "pools": pools})


ENCH = [{"function": "minecraft:enchant_randomly"}]
STRONG = [{"function": "minecraft:enchant_with_levels", "levels": 30, "treasure": True}]
for old in ("entities/corsair", "entities/merchant_sailor"):
    p = os.path.join(D, "loot_tables", old + ".json")
    if os.path.exists(p):
        os.remove(p)
table("entities/grand_corsair", "entity", [pool([item(M + "doubloon", 12, 24)]), pool([item("minecraft:gold_ingot", 3, 6)]), pool([item("minecraft:diamond", 1, 3)]),
                                           pool([item(M + "rum", 1, 2)]), pool([item("minecraft:book", 1, 1, 1, STRONG)], chance=0.6)])
table("entities/copix", "entity", [pool([item(M + "doubloon", 32, 64)]), pool([item("minecraft:gold_block", 2, 4)]), pool([item("minecraft:diamond", 3, 6)]),
                                    pool([item(M + "rum", 2, 4)]), pool([item("minecraft:book", 1, 1, 1, STRONG)], rolls=2), pool([item("minecraft:netherite_scrap", 1, 2)], chance=0.5),
                                    pool([item(M + "treasure_pile", 4, 8)])])
table("entities/tortuga_trader", "entity", [pool([item(M + "doubloon", 1, 4)]), pool([item(M + "rum", 0, 1)])])
table("chests/tortuga_vault", "chest", [
    pool([item(M + "doubloon", 12, 30)], rolls=3),
    pool([item("minecraft:gold_ingot", 4, 10, 10), item("minecraft:gold_block", 1, 3, 4), item("minecraft:emerald", 4, 10, 8), item("minecraft:diamond", 2, 5, 6),
          item("minecraft:book", 1, 1, 4, STRONG), item(M + "captain_saber", 1, 1, 2), item(M + "great_saber", 1, 1, 1), item("minecraft:heart_of_the_sea", 1, 1, 2),
          item("minecraft:enchanted_golden_apple", 1, 1, 1), item("minecraft:golden_apple", 1, 3, 4), item("minecraft:netherite_scrap", 1, 1, 1),
          item(M + "treasure_pile", 2, 6, 4)], rolls=6)])
table("blocks/treasure_pile", "block", [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": M + "doubloon", "functions": [
    {"function": "minecraft:set_count", "count": 3}]}]}])
table("entities/marine", "entity", [pool([item("minecraft:gunpowder", 0, 2)]), pool([item("minecraft:bread", 0, 2)])])
table("entities/navy_swordsman", "entity", [pool([item("minecraft:bread", 0, 2)]), pool([item("minecraft:iron_nugget", 0, 4)])])
table("entities/navy_officer", "entity", [pool([item("minecraft:emerald", 1, 3)])])
table("entities/navy_commander", "entity", [pool([item("minecraft:emerald", 3, 6)]), pool([item("minecraft:gold_ingot", 1, 3)])])
table("entities/navy_warden", "entity", [pool([item("minecraft:emerald", 1, 3)]), pool([item("minecraft:iron_nugget", 2, 6)])])
table("entities/merchant", "entity", [pool([item(M + "doubloon", 1, 4)]), pool([item("minecraft:emerald", 0, 2)])])
table("blocks/ship_wheel", "block", [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": M + "ship_wheel"}], "conditions": [
    {"condition": "minecraft:survives_explosion"},
    {"condition": "minecraft:block_state_property", "block": M + "ship_wheel", "properties": {"half": "lower"}}]}])
table("blocks/lord_wheel", "block", [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": M + "lord_wheel"}], "conditions": [
    {"condition": "minecraft:survives_explosion"},
    {"condition": "minecraft:block_state_property", "block": M + "lord_wheel", "properties": {"half": "lower"}}]}])
table("blocks/pirate_cannon", "block", [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": M + "pirate_cannon"}], "conditions": [
    {"condition": "minecraft:survives_explosion"},
    {"condition": "minecraft:block_state_property", "block": M + "pirate_cannon", "properties": {"part": "head"}}]}])
table("chests/ship_treasure", "chest", [
    pool([item(M + "doubloon", 4, 12)], rolls=2),
    pool([item("minecraft:gold_ingot", 2, 6, 10), item("minecraft:emerald", 2, 5, 8), item("minecraft:diamond", 1, 3, 4), item("minecraft:gold_nugget", 6, 14, 8),
          item("minecraft:book", 1, 1, 4, ENCH), item(M + "rum", 1, 3, 6), item("minecraft:nautilus_shell", 1, 2, 3), item("minecraft:heart_of_the_sea", 1, 1, 1),
          item(M + "captain_saber", 1, 1, 1), item("minecraft:spyglass", 1, 1, 3), item("minecraft:golden_apple", 1, 2, 3)], rolls=5)])
table("chests/pirate_hoard", "chest", [
    pool([item(M + "doubloon", 8, 20)], rolls=3),
    pool([item("minecraft:gold_ingot", 3, 8, 10), item("minecraft:gold_block", 1, 2, 3), item("minecraft:emerald", 3, 8, 8), item("minecraft:diamond", 1, 4, 6),
          item("minecraft:gold_nugget", 8, 20, 8), item("minecraft:book", 1, 1, 5, ENCH), item("minecraft:book", 1, 1, 2, STRONG), item(M + "rum", 1, 3, 6),
          item("minecraft:nautilus_shell", 1, 3, 4), item("minecraft:heart_of_the_sea", 1, 1, 2), item(M + "captain_saber", 1, 1, 2), item(M + "flintlock_pistol", 1, 1, 2),
          item("minecraft:spyglass", 1, 1, 3), item("minecraft:golden_apple", 1, 2, 4), item("minecraft:enchanted_golden_apple", 1, 1, 1), item("minecraft:amethyst_shard", 2, 6, 3),
          item("minecraft:golden_horse_armor", 1, 1, 2)], rolls=7),
    pool([item("minecraft:totem_of_undying", 1, 1)], chance=0.08)])
table("chests/ship_ammo", "chest", [pool([item(M + "cannonball", 2, 6, 10), item("minecraft:gunpowder", 2, 6, 10), item("minecraft:flint", 1, 3, 3)], rolls=4)])
table("chests/ship_food", "chest", [pool([item("minecraft:bread", 2, 5, 8), item("minecraft:cooked_cod", 2, 5, 8), item(M + "rum", 1, 2, 6), item("minecraft:apple", 2, 4, 5),
                                          item("minecraft:dried_kelp", 3, 8, 5), item("minecraft:cocoa_beans", 2, 5, 3)], rolls=4)])
table("chests/ship_supplies", "chest", [pool([item("minecraft:string", 2, 6, 8), item("minecraft:iron_ingot", 1, 4, 6), item("minecraft:paper", 2, 6, 5), item("minecraft:lantern", 1, 2, 4),
                                              item("minecraft:leather", 1, 4, 5), item("minecraft:compass", 1, 1, 2), item("minecraft:map", 1, 1, 2)], rolls=4)])
table("chests/ship_cargo", "chest", [pool([item("minecraft:cocoa_beans", 3, 8, 6), item("minecraft:sugar_cane", 4, 10, 6), item("minecraft:white_wool", 2, 6, 5), item("minecraft:leather", 2, 6, 5),
                                           item("minecraft:paper", 4, 10, 5), item("minecraft:glow_ink_sac", 2, 5, 3), item("minecraft:honey_bottle", 1, 3, 3),
                                           item("minecraft:emerald", 1, 3, 2)], rolls=4)])
# ---- ship containers by size: the smaller the ship, the poorer (and the fewer of them are filled, see ShipEntity.LOOT_CAP)
TIERS = ("small", "medium", "large", "huge")      # sloop | brig, merchantman | frigate | ship of the line


def scaled(lo, hi, t, k=(0.4, 0.65, 0.85, 1.0)):
    return max(1, round(lo * k[t])), max(1, round(hi * k[t]))


for t, tier in enumerate(TIERS):
    def it(name, lo, hi, weight, min_tier=0, extra=None):
        return [item(name, *scaled(lo, hi, t), weight, extra)] if t >= min_tier else []
    valuables = (it("minecraft:gold_nugget", 6, 20, 10) + it("minecraft:emerald", 2, 8, 8) + it(M + "rum", 1, 3, 6)
                 + it("minecraft:gold_ingot", 2, 8, 6 if t else 2) + it("minecraft:nautilus_shell", 1, 3, 3) + it("minecraft:spyglass", 1, 1, 2)
                 + it("minecraft:amethyst_shard", 2, 6, 3, 1) + it("minecraft:book", 1, 1, 4, 1, ENCH) + it(M + "flintlock_pistol", 1, 1, 2, 1)
                 + it("minecraft:golden_apple", 1, 2, 3, 1) + it(M + "captain_saber", 1, 1, 2, 2) + it("minecraft:diamond", 1, 4, 5, 2)
                 + it("minecraft:heart_of_the_sea", 1, 1, 2, 2) + it("minecraft:golden_horse_armor", 1, 1, 2, 2) + it("minecraft:gold_block", 1, 2, 3, 3)
                 + it("minecraft:book", 1, 1, 2, 3, STRONG) + it("minecraft:enchanted_golden_apple", 1, 1, 1, 3))
    pools = [pool([item(M + "doubloon", *scaled(8, 20, t))], rolls=(1, 2, 2, 3)[t]), pool(valuables, rolls=(2, 3, 5, 7)[t])]
    if t == 3:
        pools.append(pool([item("minecraft:totem_of_undying", 1, 1)], chance=0.08))
    table("chests/%s/pirate_hoard" % tier, "chest", pools)
    r = (2, 3, 4, 4)[t]
    table("chests/%s/ship_ammo" % tier, "chest", [pool([item(M + "cannonball", *scaled(2, 6, t), 10), item("minecraft:gunpowder", *scaled(2, 6, t), 10), item("minecraft:flint", 1, 3, 3)], rolls=r)])
    table("chests/%s/ship_food" % tier, "chest", [pool([item("minecraft:bread", *scaled(2, 5, t), 8), item("minecraft:cooked_cod", *scaled(2, 5, t), 8), item(M + "rum", 1, 2, 6),
                                                        item("minecraft:apple", *scaled(2, 4, t), 5), item("minecraft:dried_kelp", *scaled(3, 8, t), 5), item("minecraft:cocoa_beans", 2, 5, 3)], rolls=r)])
    table("chests/%s/ship_supplies" % tier, "chest", [pool([item("minecraft:string", *scaled(2, 6, t), 8), item("minecraft:paper", *scaled(2, 6, t), 5), item("minecraft:leather", *scaled(1, 4, t), 5),
                                                            item("minecraft:lantern", 1, 2, 4), item("minecraft:stick", 2, 6, 4)]
                                                           + it("minecraft:iron_ingot", 1, 4, 5, 1) + it("minecraft:compass", 1, 1, 2, 1) + it("minecraft:map", 1, 1, 2, 2), rolls=r)])
    table("chests/%s/ship_cargo" % tier, "chest", [pool([item("minecraft:cocoa_beans", *scaled(3, 8, t), 6), item("minecraft:sugar_cane", *scaled(4, 10, t), 6), item("minecraft:white_wool", *scaled(2, 6, t), 5),
                                                         item("minecraft:leather", *scaled(2, 6, t), 5), item("minecraft:paper", *scaled(4, 10, t), 5), item("minecraft:glow_ink_sac", 2, 5, 3),
                                                         item("minecraft:honey_bottle", 1, 3, 3)] + it("minecraft:emerald", 1, 3, 2, 1), rolls=r)])
    table("chests/%s/ship_treasure" % tier, "chest", [pool([item(M + "doubloon", *scaled(4, 12, t))], rolls=(1, 1, 2, 2)[t]), pool(valuables, rolls=(1, 2, 3, 5)[t])])

COMMON = [item("minecraft:gunpowder", 2, 6, 20), item(M + "cannonball", 2, 6, 15), item("minecraft:string", 2, 6, 10), item(M + "rum", 1, 2, 10)]
SHIPS = {
    "pirate_sloop": [pool([item(M + "doubloon", 3, 8)]), pool(COMMON, rolls=2), pool([item("minecraft:gold_ingot", 1, 3)], chance=0.5)],
    "pirate_brig": [pool([item(M + "doubloon", 6, 14)]), pool(COMMON, rolls=3), pool([item("minecraft:gold_ingot", 2, 5)]), pool([item("minecraft:diamond", 1, 2)], chance=0.3),
                    pool([item("minecraft:book", 1, 1, 1, ENCH)], chance=0.4)],
    "pirate_frigate": [pool([item(M + "doubloon", 12, 24)]), pool(COMMON, rolls=3), pool([item("minecraft:gold_ingot", 3, 8)]), pool([item("minecraft:diamond", 1, 3)], chance=0.6),
                       pool([item("minecraft:book", 1, 1, 1, ENCH)]), pool([item(M + "pirate_cannon")], chance=0.5), pool([item(M + "captain_saber")], chance=0.15)],
    "pirate_man_of_war": [pool([item(M + "doubloon", 24, 40)]), pool(COMMON, rolls=4), pool([item("minecraft:gold_block", 1, 3)]), pool([item("minecraft:diamond", 2, 5)]),
                          pool([item("minecraft:book", 1, 1, 1, STRONG)], rolls=2), pool([item(M + "pirate_cannon", 1, 2)]), pool([item(M + "captain_saber")], chance=0.4),
                          pool([item("minecraft:heart_of_the_sea")], chance=0.35), pool([item("minecraft:totem_of_undying")], chance=0.25)],
    "merchant_ship": [pool([item("minecraft:emerald", 3, 8)]), pool([item("minecraft:cocoa_beans", 3, 8, 10), item("minecraft:sugar_cane", 4, 12, 10), item("minecraft:leather", 2, 6, 10),
                                                                     item("minecraft:paper", 4, 10, 10), item("minecraft:nautilus_shell", 1, 2, 3)], rolls=4), pool([item(M + "doubloon", 2, 6)])],
    "navy_frigate": [pool([item("minecraft:gunpowder", 4, 10)]), pool([item(M + "cannonball", 4, 10)]), pool([item("minecraft:iron_ingot", 3, 8)]), pool([item(M + "navy_cutlass")], chance=0.2)],
    "navy_man_of_war": [pool([item("minecraft:gunpowder", 6, 14)]), pool([item(M + "cannonball", 6, 14)]), pool([item("minecraft:iron_ingot", 5, 12)]), pool([item(M + "musket")], chance=0.3),
                        pool([item(M + "great_saber")], chance=0.1)],
}
for name, pools in SHIPS.items():
    table("ships/" + name, "chest", pools)

# ---- the Lord of the Seas' flagship: every container filled, the deeper the richer (his office: LordLoot, in code)
LORD_VALUE = [item("minecraft:diamond", 2, 6, 8), item("minecraft:emerald", 4, 10, 8), item("minecraft:gold_ingot", 4, 10, 8), item("minecraft:netherite_scrap", 1, 2, 3),
              item("minecraft:book", 1, 1, 5, STRONG), item("minecraft:golden_apple", 1, 3, 5), item("minecraft:heart_of_the_sea", 1, 1, 2), item(M + "rum", 2, 4, 5),
              item("minecraft:nautilus_shell", 2, 4, 4), item(M + "captain_saber", 1, 1, 2), item(M + "flintlock_pistol", 1, 1, 2), item("minecraft:amethyst_shard", 4, 10, 3)]
table("chests/lord/treasure", "chest", [pool([item(M + "doubloon", 24, 48)], rolls=3), pool([item("minecraft:gold_block", 2, 5, 6), item("minecraft:diamond_block", 1, 2, 3),
                                                                                         item("minecraft:emerald_block", 1, 3, 4), item("minecraft:netherite_ingot", 1, 1, 2),
                                                                                         item("minecraft:enchanted_golden_apple", 1, 1, 2), item("minecraft:book", 1, 1, 4, STRONG)], rolls=4),
                                        pool(LORD_VALUE, rolls=6), pool([item("minecraft:totem_of_undying", 1, 1)], chance=0.35)])
table("chests/lord/hold", "chest", [pool([item(M + "doubloon", 12, 28)], rolls=2), pool(LORD_VALUE, rolls=5),
                                    pool([item(M + "cannonball", 4, 12, 6), item("minecraft:gunpowder", 4, 10, 6), item("minecraft:iron_ingot", 3, 8, 5)], rolls=2)])
table("chests/lord/gundeck", "chest", [pool([item(M + "doubloon", 6, 16)]), pool([item(M + "cannonball", 6, 16, 10), item("minecraft:gunpowder", 6, 14, 10), item("minecraft:iron_ingot", 2, 6, 6),
                                                                                  item(M + "rum", 1, 3, 6), item("minecraft:gold_ingot", 2, 5, 4), item("minecraft:diamond", 1, 2, 2),
                                                                                  item("minecraft:book", 1, 1, 3, ENCH), item(M + "flintlock_pistol", 1, 1, 1)], rolls=5)])
table("chests/lord/junk", "chest", [pool([item("minecraft:coal", 2, 8, 10), item("minecraft:cod", 1, 4, 10), item("minecraft:salmon", 1, 3, 8), item("minecraft:string", 1, 5, 10),
                                          item("minecraft:rotten_flesh", 1, 4, 8), item("minecraft:bone", 1, 4, 8), item("minecraft:stick", 2, 6, 8), item("minecraft:kelp", 2, 8, 8),
                                          item("minecraft:leather", 1, 2, 4), item("minecraft:bowl", 1, 2, 4), item("minecraft:paper", 1, 4, 5), item("minecraft:ink_sac", 1, 2, 4),
                                          item("minecraft:pufferfish", 1, 1, 3), item("minecraft:charcoal", 1, 4, 5), item("minecraft:gunpowder", 1, 2, 3)], rolls={"type": "minecraft:uniform", "min": 3, "max": 6})])
table("ships/sea_lord_ship", "chest", [pool([item(M + "doubloon", 48, 64)], rolls=2), pool([item("minecraft:gold_block", 3, 6)]), pool([item("minecraft:diamond", 4, 10)]),
                                       pool([item("minecraft:book", 1, 1, 1, STRONG)], rolls=3), pool([item(M + "pirate_cannon", 2, 3)]), pool([item("minecraft:heart_of_the_sea")]),
                                       pool([item("minecraft:totem_of_undying")], chance=0.6), pool([item("minecraft:netherite_ingot", 1, 2)])])


# ------------------------------------------------------------------ advancements
def adv(name, icon, frame, parent, xp, criteria=None):
    w(os.path.join(D, "advancements", name + ".json"), {
        "display": {"icon": {"item": icon}, "title": {"translate": "advancements.thieves_tides.%s.title" % name},
                    "description": {"translate": "advancements.thieves_tides.%s.description" % name}, "frame": frame, "show_toast": True, "announce_to_chat": True, "hidden": False},
        "criteria": criteria or {"granted": {"trigger": "minecraft:impossible"}}, "parent": parent, "rewards": {"experience": xp}})


def with_mod(name, mod):
    """This advancement only exists with that mod (what it asks for cannot be made without it)."""
    p = os.path.join(D, "advancements", name + ".json")
    w(p, {"advancements": [{"conditions": [{"type": "forge:mod_loaded", "modid": mod}], "advancement": json.load(open(p, encoding="utf-8"))}]})


adv("marked", "minecraft:skeleton_skull", "task", M + "root", 10)
adv("most_wanted", "minecraft:wither_skeleton_skull", "challenge", M + "marked", 300)
adv("sink_ship", M + "cannonball", "goal", M + "marked", 100)
adv("capture_ship", M + "ship_wheel", "challenge", M + "marked", 200)
adv("bounty_hunter", M + "captain_medallion", "goal", M + "root", 150)
adv("contract", M + "navy_contract", "task", M + "root", 50)
adv("corsair_slayer", M + "captain_saber", "challenge", M + "mutiny", 400,
    {"killed": {"trigger": "minecraft:player_killed_entity", "conditions": {"entity": [{"condition": "minecraft:entity_properties", "entity": "this",
                                                                                  "predicate": {"type": M + "grand_corsair"}}]}}})
# Round G: the player's road through the mod
adv("navy_fort", "minecraft:blue_banner", "task", M + "root", 20,
    {"fort": {"trigger": "minecraft:location", "conditions": {"player": {"location": {"structure": M + "navy_fort"}}}}})
adv("first_shot", M + "flintlock_pistol", "task", M + "root", 10)
adv("sharpshooter", M + "musket", "challenge", M + "first_shot", 150)
adv("broadside", M + "cannonball", "task", M + "first_shot", 20)
adv("pieces_of_eight", M + "doubloon", "task", M + "root", 10,
    {"doubloon": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": [M + "doubloon"]}]}}})
adv("weathered_raid", "minecraft:shield", "goal", M + "marked", 80)
adv("strongest_raid", "minecraft:totem_of_undying", "challenge", M + "weathered_raid", 500)
adv("aboard", "minecraft:spyglass", "task", M + "root", 20)
adv("at_the_helm", M + "ship_wheel", "goal", M + "capture_ship", 50)
adv("pirate_helm", "minecraft:black_banner", "goal", M + "at_the_helm", 100)
adv("basalt_shot", M + "basalt_cannonball", "goal", M + "first_shot", 60)
with_mod("basalt_shot", "behemothmoon")
adv("crescent_sails", M + "crescent_sails", "goal", M + "at_the_helm", 150)
with_mod("crescent_sails", "behemothmoon")
adv("gun_crew", M + "pirate_cannon", "task", M + "at_the_helm", 30)
adv("floating_fortress", "minecraft:dispenser", "challenge", M + "at_the_helm", 200)
adv("privateer", M + "navy_contract", "goal", M + "contract", 100)
adv("navy_hero", M + "navy_cutlass", "challenge", M + "privateer", 300)
adv("fort_warden", "minecraft:blue_banner", "task", M + "navy_fort", 30)
adv("fort_defended", M + "pirate_cannon", "goal", M + "fort_warden", 120)
adv("fort_retaken", "minecraft:black_banner", "challenge", M + "fort_defended", 250)
adv("tortuga", "minecraft:filled_map", "goal", M + "root", 100,
    {"tortuga": {"trigger": "minecraft:location", "conditions": {"player": {"location": {"structure": M + "tortuga"}}}}})
adv("brethren", M + "doubloon", "goal", M + "tortuga", 100)
adv("tortuga_legend", M + "treasure_pile", "challenge", M + "brethren", 300)
adv("copix_slain", M + "great_saber", "challenge", M + "tortuga", 750)
adv("fortress", "minecraft:obsidian", "challenge", M + "fort_warden", 300)
adv("fort_bonus_1", "minecraft:red_banner", "challenge", M + "fort_defended", 300)
adv("fort_bonus_2", M + "pirate_cannon", "challenge", M + "fort_bonus_1", 450)
adv("fort_bonus_3", "minecraft:nether_star", "challenge", M + "fort_bonus_2", 700)
adv("ship_of_the_line", M + "great_saber", "challenge", M + "capture_ship", 500)


# The Lord of the Seas and his flagship
def lord_pred(trigger):
    return {"lord": {"trigger": trigger, "conditions": {"entity": [{"condition": "minecraft:entity_properties", "entity": "this",
                                                                    "predicate": {"type": M + "sea_lord"}}]}}}


adv("lord_flagship", M + "lord_wheel", "goal", M + "root", 100)
adv("lord_duel", "minecraft:trident", "task", M + "lord_flagship", 50)
adv("lord_drowned", "minecraft:kelp", "task", M + "lord_duel", 20, lord_pred("minecraft:entity_killed_player"))
adv("lord_rum", M + "rum_barrel", "task", M + "lord_duel", 30)
adv("lord_slain", M + "lord_hat", "challenge", M + "lord_duel", 1000, lord_pred("minecraft:player_killed_entity"))
adv("lord_crown", M + "lord_hat", "goal", M + "lord_slain", 100,
    {"hat": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": [M + "lord_hat"]}]}}})
adv("lord_hoard", "minecraft:netherite_block", "goal", M + "lord_flagship", 150)
adv("lord_sunk", M + "cannonball", "challenge", M + "lord_flagship", 750)
adv("lord_captured", M + "lord_wheel", "challenge", M + "lord_flagship", 1000)
# the hunt: once Copix is dead the Lord comes for whoever stays too long at sea
adv("lord_hunted", "minecraft:wither_rose", "task", M + "copix_slain", 50)
adv("lord_found", M + "lord_wheel", "goal", M + "lord_hunted", 100)
adv("lord_escaped", "minecraft:feather", "challenge", M + "lord_found", 300)


# The Admiral, "the Mad Dog"
def admiral_pred(trigger):
    return {"admiral": {"trigger": trigger, "conditions": {"entity": [{"condition": "minecraft:entity_properties", "entity": "this",
                                                                       "predicate": {"type": M + "admiral"}}]}}}


adv("admiral_seen", "minecraft:blaze_rod", "task", M + "root", 30)
adv("navy_base", "minecraft:lapis_block", "goal", M + "root", 120,
    {"navy_base": {"trigger": "minecraft:location", "conditions": {"player": {"location": {"structure": M + "navy_base"}}}}})
adv("navy_base_prison", "minecraft:iron_bars", "task", M + "navy_base", 60)
adv("navy_base_mess", "minecraft:bread", "task", M + "navy_base", 20)
adv("navy_base_class", "minecraft:book", "task", M + "navy_base", 20)
adv("navy_base_wardens", "minecraft:tripwire_hook", "goal", M + "navy_base_prison", 60)
adv("admiral_inspection", "minecraft:bell", "task", M + "navy_base", 30)
adv("enchanted_shot", "minecraft:enchanted_book", "task", M + "first_shot", 20)
adv("lunge_hit", "minecraft:iron_sword", "task", M + "root", 20)
adv("plunder", M + "doubloon", "task", M + "root", 20)
adv("broadside", M + "flintlock_pistol", "task", M + "enchanted_shot", 20)
adv("sea_legs", "minecraft:leather_boots", "task", M + "root", 20)
adv("sea_wolf", "minecraft:turtle_helmet", "task", M + "root", 20)
adv("admiral_audience", "minecraft:writable_book", "task", M + "root", 30)
adv("admiral_order", M + "doubloon", "goal", M + "admiral_audience", 80)
adv("admiral_copix", M + "great_saber", "challenge", M + "admiral_order", 400)
adv("admiral_all_orders", "minecraft:nether_star", "challenge", M + "admiral_order", 500)
adv("handcuffs", M + "handcuffs", "task", M + "admiral_audience", 40)
adv("prisoner_delivered", "minecraft:chain", "goal", M + "handcuffs", 60)
adv("admiral_office", M + "admiral_seat", "challenge", M + "navy_base", 200,
    {"office": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": [M + "admiral_seat", M + "admiral_desk"]}]}}})
adv("admiral_duel", "minecraft:fire_charge", "task", M + "admiral_seen", 50)
adv("admiral_inferno", "minecraft:magma_cream", "goal", M + "admiral_duel", 120)
adv("admiral_burned", "minecraft:charcoal", "task", M + "admiral_duel", 20, admiral_pred("minecraft:entity_killed_player"))
adv("admiral_slain", "minecraft:blaze_powder", "challenge", M + "admiral_duel", 1000, admiral_pred("minecraft:player_killed_entity"))
# the tavern's furniture and Copix's throne
adv("tavern_furniture", M + "tavern_chair", "task", M + "tortuga", 10,
    {"made": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": [M + "tavern_table", M + "tavern_chair", M + "tavern_bench", M + "bar_stool"]}]}}})
adv("grand_piano", M + "piano", "goal", M + "tavern_furniture", 30,
    {"piano": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": [M + "piano"]}]}}})
adv("copix_throne", M + "copix_throne", "challenge", M + "copix_slain", 200,
    {"throne": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": [M + "copix_throne"]}]}}})
print("data ok")
