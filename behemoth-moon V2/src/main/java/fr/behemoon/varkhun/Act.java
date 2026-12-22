package fr.behemoon.varkhun;

import java.util.Locale;

/** What Varkhûn does, each with its clip (Moves). */
enum Act {
    IDLE,WALK,LIE,SLEEP,WAKE,ROAR,TAKEOFF,FLIGHT,GLIDE,LAND,BITE,TAIL,FLAME,ORB,QUAKE,DIVE,DEATH,
    /** v2.35.0 - the gallop, the two rakes of the forepaws, the pounce, the spring back. */
    RUN,CLAW_R,CLAW_L,POUNCE,RECOIL;

    final Moves.Clip clip=Moves.CLIPS.get(name().toLowerCase(Locale.ROOT));
    final int length=clip.length();
    final boolean loop=clip.loop();
    boolean ground(){return this==IDLE||this==WALK||this==RUN;}
    boolean air(){return this==FLIGHT||this==GLIDE||this==DIVE;}
}
