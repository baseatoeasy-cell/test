NAMES.update({
    "block.behemothmoon.legion_baliste": ("Baliste de pont", "Deck Ballista"),
    "entity.behemothmoon.carreau_de_baliste": ("Carreau de baliste", "Ballista Bolt"),
    "behemothmoon.baliste.aide": ("Clic gauche ou droit : tirer.  Accroupi : descendre.", "Left or right click: shoot.  Sneak: step down."),
    "behemothmoon.baliste.vide": ("Il te faut des flèches dans ton inventaire.", "You need arrows in your inventory."),
    "behemothmoon.baliste.fleches": ("Flèches : %s", "Arrows: %s"),
    "behemothmoon.baliste.prise": ("Quelqu'un la sert déjà.", "Someone is already serving it."),
    "behemothmoon.baliste.place": ("Il faut de la place derrière la baliste.", "There must be room behind the ballista.")})
page("legion_baliste", [
    "La baliste de pont de la Légion. Elle se fabrique : 2 ficelles et une arbalète, 2 lingots de fer autour d'une sanguinite brute, 3 planches carbonisées. Elle vise là où tu regardes en la posant ; laisse un bloc libre tout autour.",
    "Clic droit pour prendre place derrière. Ensuite, clic gauche ou droit pour tirer (garde le bouton enfoncé pour tirer dès qu'elle est retendue), accroupi pour descendre. Sous le viseur, une barre dorée dit qu'elle est prête, et l'écran compte tes flèches. Elle suit ton regard sur 80° de chaque côté, 50° vers le haut et 22° vers le bas.",
    "Chaque tir prend une flèche de ton inventaire (les flèches à effet gardent leur effet) et part en gros carreau : environ 42 de dégâts, il traverse jusqu'à deux cibles et repousse loin. Le treuil met 2 s à la retendre.",
    "Un Légionnaire de ligne qui voit un ennemi à plus de 9 blocs court à une baliste libre à moins de 14 blocs et s'en sert ; la tienne aussi, si elle est tournée vers toi. Approche-toi à moins de 6 blocs ou frappe-le pour qu'il la lâche."],
    ["The Legion's deck ballista. It can be crafted: 2 strings and a crossbow, 2 iron ingots around a raw sanguinite, 3 charred planks. It aims where you look as you place it; leave a free block all around.",
     "Right-click to take your place behind it. Then left or right click to shoot (hold the button to shoot again as soon as it is drawn), sneak to step down. Under the crosshair, a golden bar tells it is ready, and the screen counts your arrows. It follows your eyes 80° to each side, 50° up and 22° down.",
     "Each shot takes one arrow from your inventory (tipped arrows keep their effect) and leaves as a heavy bolt: about 42 damage, it goes through up to two targets and throws them far back. The winch takes 2 s to draw it again.",
     "A Line Legionnaire who sees a foe more than 9 blocks away runs to a free ballista within 14 blocks and uses it; yours too, if it faces you. Come within 6 blocks or strike him to make him leave it."])
