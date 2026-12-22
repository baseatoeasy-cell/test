package dev.behemothmoon.ysmera;

import static dev.behemothmoon.ysmera.YsmeraCombat.*;
import java.util.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.server.level.ServerPlayer;

/** Variante de rotation automatique. Un seul step par tick et un seul pilote par rencontre. */
public final class YsmeraPilot {
    public static final int MIN_GAP=19, SPIRIT_COOLDOWN=500;
    private static final Spell[] SEQUENCE={Spell.SPECTRES,Spell.BIND,Spell.RAY,Spell.STORM,Spell.RAY};
    private final Mob boss;
    private final YsmeraForge logic;
    private int index;
    private long ready, spirits;
    private boolean wasBusy;
    private Spell last;
    public YsmeraPilot(Mob boss,double ray,double storm){
        this.boss=boss;this.logic=new YsmeraForge(boss,ray,storm);
    }
    public YsmeraForge logic(){return logic;}
    public Frame step(Collection<? extends LivingEntity> participants){
        long now=boss.level().getGameTime();
        boolean busy=logic.busy();
        if(!busy && wasBusy)ready=now+(last==Spell.BIND?0:MIN_GAP);
        if(!busy&&now>=ready){
            LivingEntity target=boss.getTarget()!=null&&participants.contains(boss.getTarget())?boss.getTarget():participants.stream()
                .min(Comparator.comparingDouble(p->p.distanceToSqr(boss))).orElse(null);
            if(target!=null){
                for(int i=0;i<SEQUENCE.length;i++){
                    Spell pick=SEQUENCE[index];index=(index+1)%SEQUENCE.length;
                    if(pick==Spell.SPECTRES && now<spirits)continue;
                    if(pick==Spell.BIND && participants.stream().noneMatch(p->p instanceof ServerPlayer&&p.distanceToSqr(boss)<=RANGE*RANGE))continue;
                    if(logic.start(pick,target)){
                        if(pick==Spell.SPECTRES)spirits=now+SPIRIT_COOLDOWN;
                        break;
                    }
                }
            }
        }
        Frame f=logic.step(participants);
        if(f.spell()!=null)last=f.spell();
        wasBusy=f.spell()!=null;
        return f;
    }
    public List<Release> stop(){return logic.stop();}
}
