package dev.behemothmoon.creature;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class KorvathTitan extends BehemoonCreature {
    private UUID captain,mark;
    private String order="";
    private int age,slot,count;
    private boolean struck;
    public KorvathTitan(EntityType<? extends BehemoonCreature> type, Level level){super(type,level);}
    public void bind(Korvath boss){captain=boss.getUUID();setVariant(1);}
    public boolean under(Korvath boss){return isAlive()&&boss.getUUID().equals(captain);}
    @Override public CreatureSpecies species(){return variant()==1?CreatureSpecies.get("titan_hommage"):super.species();}
    public void command(String cmd,Player p,int slot,int count){
        if(captain==null || !isAlive())return;
        this.slot=slot;this.count=count;age=0;struck=false;
        mark=p==null?null:p.getUUID();order=cmd;
        getNavigation().stop();stopActions();setNoAi(true);setDeltaMovement(Vec3.ZERO);
        play("verdict".equals(cmd)?"hommage":"garde",!cmd.equals("verdict"));
    }
    public void dismiss(){
        if(order.isEmpty())return;
        order="";setNoAi(false);if(isAlive())play("garde",true);
    }
    @Override protected void updateClip(){if(order==null||order.isEmpty())super.updateClip();}
    @Override public void tick(){
        super.tick();
        if(order.isEmpty()||!(level() instanceof ServerLevel w))return;
        if(!isAlive()||!(w.getEntity(captain) instanceof Korvath boss)||!boss.isAlive()){dismiss();return;}
        int t=age++;
        if(order.equals("verdict")){
            if(t>=180||!boss.clip().equals("korvath.verdict"))dismiss();
            return;
        }
        Player p=mark==null?null:w.getPlayerByUUID(mark);
        if(t>=(order.equals("rempart")?126:99)||p==null||!p.isAlive()||p.isCreative()||p.isSpectator()){dismiss();return;}
        Vec3 f=Vec3.directionFromRotation(0,boss.getYRot());
        Vec3 side=new Vec3(f.z,0,-f.x);
        double lateral=(slot-(count-1)*.5)*2.5;
        Vec3 dest=boss.position().add(side.scale(lateral)).add(f.scale(-2.8));
        boolean charge=t>=39&&order.equals("charge");
        if(charge)dest=p.position();
        if(order.equals("cercle")&&t>=40){
            double a=2*Math.PI*slot/count;
            dest=p.position().add(Math.cos(a)*5,0,Math.sin(a)*5);
        }
        if(order.equals("rempart")&&t>=42)
            dest=boss.position().add(f.scale(2.85)).add(side.scale(lateral));
        Vec3 d=dest.subtract(position()).multiply(1,0,1);
        double l=d.length(),stop=charge?1.57:.23;
        if(l>stop){
            faceYaw(yawTo(dest),18);
            Vec3 step=d.normalize().scale(Math.min(l-stop,charge?.31:.153));
            if(w.getWorldBorder().isWithinBounds(getBoundingBox().move(step))&&
               w.getBlockCollisions(this,getBoundingBox().move(step).move(0,-1.16,0)).iterator().hasNext())
                move(MoverType.SELF,step);
        }else faceYaw(yawTo(p.position()),16);
        String anim=l>stop?"marche":"garde";
        if(!clip().equals(anim))play(anim,true);
        if(charge && !struck && distanceTo(p)<2.57 && hasLineOfSight(p)){
            struck=true;doHurtTarget(p);p.knockback(.88,getX()-p.getX(),getZ()-p.getZ());
        }
    }
    @Override public void addAdditionalSaveData(CompoundTag t){
        super.addAdditionalSaveData(t);
        if(captain!=null)t.putUUID("KvCaptain",captain);
        if(!order.isEmpty())t.putBoolean("NoAI",false);
    }
    @Override public void readAdditionalSaveData(CompoundTag t){
        super.readAdditionalSaveData(t);
        if(t.hasUUID("KvCaptain")){captain=t.getUUID("KvCaptain");setVariant(1);}
    }
}
