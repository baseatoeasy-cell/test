package fr.arthagame.rottweilercompanions.entity;

import net.minecraft.core.Vec3i;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;

/**
 * Navigation au sol tolérante à la vitesse.
 *
 * En vanilla, un nœud de chemin est considéré « atteint » seulement si le mob passe à moins
 * d'environ 0,4 bloc de son centre. Un chien très rapide (Agilité élevée) parcourt presque
 * un demi-bloc par tick : il dépasse le nœud, fait demi-tour, tourne autour, finit « bloqué »
 * et le but « suivre » ne fait plus que le téléporter. Ici, la tolérance grandit avec la vitesse
 * réelle du chien pour qu'il valide les nœuds au passage au lieu de les rater.
 */
public class RottweilerNavigation extends GroundPathNavigation {
    public RottweilerNavigation(Mob mob, Level level) {
        super(mob, level);
    }

    @Override
    protected void followThePath() {
        super.followThePath();
        Path current = this.path;
        if (current == null || current.isDone()) return;

        double speed = this.mob.getDeltaMovement().horizontalDistance();
        double tolerance = Math.max(0.5D, speed * 1.6D + 0.25D);
        // on valide au plus 2 nœuds supplémentaires par tick
        for (int i = 0; i < 2 && !current.isDone(); i++) {
            Vec3i node = current.getNextNodePos();
            double dx = Math.abs(this.mob.getX() - (node.getX() + 0.5D));
            double dz = Math.abs(this.mob.getZ() - (node.getZ() + 0.5D));
            double dy = Math.abs(this.mob.getY() - node.getY());
            if (dx < tolerance && dz < tolerance && dy < 1.0D) {
                current.advance();
            } else {
                break;
            }
        }
    }
}
