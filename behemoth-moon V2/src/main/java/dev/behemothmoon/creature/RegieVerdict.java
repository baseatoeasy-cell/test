package dev.behemothmoon.creature;

/** Horloge de la caméra locale. Aucun accès aux classes client sur le serveur. */
public final class RegieVerdict {
    private boolean active;
    public static boolean waves(double ticks, double radiusSquared, double dy) {
        return ticks>=42 && ticks<178 && radiusSquared<=28*28 && Math.abs(dy)<=12;
    }
    public enum View { UNCHANGED, BACK, FIRST }
    public View advance(boolean inWaves, boolean rearView){
        if(inWaves){
            active=true;
            return rearView?View.UNCHANGED:View.BACK;
        }
        if(!active)return View.UNCHANGED;
        active=false;
        return View.FIRST;
    }
}
