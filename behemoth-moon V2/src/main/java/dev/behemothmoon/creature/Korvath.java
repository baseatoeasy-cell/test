package dev.behemothmoon.creature;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import dev.behemothmoon.registry.ModCreatures;

/** Factory for behemothmoon:korvath only. Server authority, native GLB player and sound clock. */
public final class Korvath extends BehemoonCreature {
    private final Phases phases=new Phases();
    private final ParolesKorvath paroles=new ParolesKorvath();
    private final Set<UUID> touched=new HashSet<>();
    private final Map<String,Integer> ready=new HashMap<>();
    private String action="", previous="";
    private int frame, pause;
    private double distance;
    private float facing;
    private final ServerBossEvent bar=new ServerBossEvent(Component.translatable("entity.behemothmoon.korvath"),BossEvent.BossBarColor.RED,BossEvent.BossBarOverlay.NOTCHED_10);
    public static EntityType.EntityFactory<BehemoonCreature> factory(String id){
        if("titan_de_korvath".equals(id))return KorvathTitan::new;
        return "korvath".equals(id) ? Korvath::new : BehemoonCreature::new;
    }
    public Korvath(EntityType<? extends BehemoonCreature> type, Level world){
        super(type,world);
        setPersistenceRequired();
        bar.setVisible(false);bar.setDarkenScreen(true);
    }
    @Override protected void registerGoals() {}
    @Override public CreatureSpecies species() {
        return switch(variant()){
            case 1->CreatureSpecies.get("korvath_i");
            case 2->CreatureSpecies.get("korvath_ii");
            case 3->CreatureSpecies.get("korvath_iii");
            default->baseSpecies();
        };
    }
    @Override public void startSeenByPlayer(ServerPlayer p){super.startSeenByPlayer(p);bar.addPlayer(p);}
    @Override public void stopSeenByPlayer(ServerPlayer p){super.stopSeenByPlayer(p);bar.removePlayer(p);}
    @Override public void remove(Entity.RemovalReason reason){if(bar!=null){bar.removeAllPlayers();if(!level().isClientSide)leave();}super.remove(reason);}
    private static boolean eligible(Player p){return p.isAlive()&&!p.isSpectator()&&!p.isCreative();}
    private void begin(Player p){
        phases.begin();
        if(eligible(p))setTarget(p);
    }
    @Override public InteractionResult mobInteract(Player p,InteractionHand hand){
        if(p.isSpectator())return InteractionResult.PASS;
        if(!level().isClientSide)begin(p);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
    @Override public boolean hurt(DamageSource source,float amount){
        if(!level().isClientSide && source.getEntity() instanceof Player p && eligible(p)){
            begin(p);
            if(action.equals("riposte") && frame>=9 && frame<=17 && front(p,104))amount*=.44f;
        }
        boolean ok=super.hurt(source,amount);
        if(!isAlive()){if(!level().isClientSide)leave();bar.setVisible(false);setNoGravity(false);}
        if(ok&&!level().isClientSide)phases.observe(getHealth(),getMaxHealth());
        return ok;
    }
    private void loop(String name){
        if(!clip().equals("korvath."+name)||!clipLoops())play("korvath."+name,true);
    }
    private void start(String name) {
        action=name;frame=0;
        if(Set.of("charge","cercle","rempart","verdict").contains(name))order(name);
        facing=getYRot();touched.clear();getNavigation().stop();
        play("korvath."+name,false);
        if(name.equals("bond")){
            distance=getTarget()==null?0:Mth.clamp(distanceTo(getTarget())-2.878,0,7.8);
        }
    }
    // Transient modifiers use a fixed UUID per attribute. Restoring a phase is idempotent.
    private static final UUID SPEED_ID=UUID.fromString("6a69e833-ab9d-4ed1-89e2-dafd01ada0fc");
    private static final UUID POWER_ID=UUID.fromString("12192534-992d-43e7-a5ae-e1fdb1bd9bd5");
    private static final UUID ARMOR_ID=UUID.fromString("efcbbf5d-ce80-420d-89ec-c2f840fcaab8");
    private void boost(Attribute attr,UUID id){
        var a=getAttribute(attr);
        if(a==null)return;
        a.removeModifier(id);
        double value=Phases.bonus(variant());
        if(value>0)a.addTransientModifier(new AttributeModifier(id,"Korvath phase",value,AttributeModifier.Operation.MULTIPLY_TOTAL));
    }
    private void applyPhase(){
        boost(Attributes.MOVEMENT_SPEED,SPEED_ID);
        boost(Attributes.ATTACK_DAMAGE,POWER_ID);
        boost(Attributes.ARMOR,ARMOR_ID);
    }
    // modifierFor in BehemoonCreature uses sqrt(blocksPerSecond / 44) / currentSpeed.
    // Keep the original stride reference, so GlbCreatureRenderer can follow ground speed.
    @Override public double walkModifier(){return super.walkModifier()*Math.sqrt(1+Phases.bonus(variant()));}
    @Override public double runModifier(){return super.runModifier()*Math.sqrt(1+Phases.bonus(variant()));}
    @Override public AABB getBoundingBoxForCulling(){
        AABB box=super.getBoundingBoxForCulling().inflate(3,3,3);
        if("korvath.verdict".equals(clip()))return box.inflate(28);
        return ("korvath.rappel".equals(clip())||"korvath.jugement".equals(clip()))?box.inflate(46):box;
    }
    private boolean changing(){return action.equals("entree")||action.equals("ascension")||action.equals("apogee");}
    @Override protected void updateClip(){
        if(!(level() instanceof ServerLevel world)||!isAlive())return;
        bar.setProgress(Mth.clamp(getHealth()/getMaxHealth(),0,1));
        bar.setVisible(phases.requested()>0);
        if(phases.requested()==0){loop("repos");return;}
        phases.observe(getHealth(),getMaxHealth());
        if(!(getTarget() instanceof Player t) || !eligible(t) || distanceToSqr(t)>46*46){
            Player chosen=null;double nearest=40*40;
            for(Player p:world.players())if(eligible(p)&&distanceToSqr(p)<nearest){chosen=p;nearest=distanceToSqr(p);}
            setTarget(chosen);
        }
        LivingEntity enemy=getTarget();
        if(action.equals("jugement")&&frame>30&&marked(world)!=null)enemy=marked(world);
        atmosphere(world,enemy);
        if(action.isEmpty()&&phases.pending()&&phases.advance()){
            if(enemy!=null)faceYaw(yawTo(enemy.position()),180);
            start(switch(phases.current()){case 1->"entree";case 2->"ascension";default->"apogee";});
        }
        if(!action.isEmpty()){
            if((action.equals("rappel")||action.equals("jugement")) && frame<=24 && enemy!=null){
                float aim=facing+Mth.clamp(Mth.wrapDegrees(yawTo(enemy.position())-facing),-4.5f,4.5f);
                facing=aim;
            }
            if(action.equals("jugement") && frame>=71 && frame<=85 && enemy!=null){
                facing+=Mth.clamp(Mth.wrapDegrees(yawTo(enemy.position())-facing),-3.5f,3.5f);
            }
            setYRot(facing);setYBodyRot(facing);setYHeadRot(facing);
            paroles.tick(this,world,action,frame);
            boolean transition=changing();
            if(transition)transform(world);
            else resolve(world);
            summonDue(world,transition?frame:200);
            frame++;
            if(frame>=Math.round(species().duration("korvath."+action)*20)){
                if(!transition)previous=action;
                pause=transition?12:Math.max(11,24-3*phases.current());
                action="";frame=0;touched.clear();
            }
            return;
        }
        summonDue(world,200);
        if(enemy==null){getNavigation().stop();loop("veille");return;}
        faceYaw(yawTo(enemy.position()),12);
        double d=distanceTo(enemy);
        if(pause>0){pause--;getNavigation().stop();loop("veille");return;}
        boolean sight=hasLineOfSight(enemy);
        if((sight||d>=7) && front(enemy,40) && choose(d)){frame=1;return;}
        if(d>2.35||!sight){
            boolean run=d>5.3;
            if(tickCount%5==0||getNavigation().isDone())
                getNavigation().moveTo(enemy,run?runModifier():walkModifier());
            loop(groundSpeed()<.005?"veille":run?"assaut":"marche");
        }else{getNavigation().stop();loop("veille");}
    }
    private boolean corridor(double travel,float yaw){
        Vec3 heading=Vec3.directionFromRotation(0,yaw);
        // Include the overhead swing in the clearance check. The mesh peaks at 9.59 blocks.
        for(int i=0;i<=16;i++){
            double x=i/16.;
            AABB b=getBoundingBox().move(heading.scale(ease(x)*travel)).move(0,Phases.height(x)+.016,0).expandTowards(0,2.52,0);
            if(!level().getWorldBorder().isWithinBounds(b)||level().getBlockCollisions(this,b).iterator().hasNext())return false;
        }
        return true;
    }
    private boolean choose(double d){
        if(Doctrine.ultimate(phases.current(),tickCount,ultimateAt,d)&&!previous.equals("verdict")&&onGround()){
            ultimateAt=tickCount+Doctrine.VERDICT_CD;commandAt=tickCount+242;
            cover=false;start("verdict");return true;
        }
        if(cover){cover=false;if(d<=5.35 && available("seisme")){ready.put("seisme",tickCount+148);start("seisme");return true;}}
        if(d<=18 && tickCount>=commandAt && !unit().isEmpty()){
            String cmd=Doctrine.order(orders++);cover=cmd.equals("rempart");commandAt=tickCount+252;
            start(cmd);return true;
        }
        if(d>5.35){
            if(d>=7 && d<=17.5 && onGround() && getTarget()!=null &&
                    Math.abs(getTarget().getY()-getY())<1.1 ){
                float aim=yawTo(getTarget().position());
                if(phases.hasJudgment() && available("jugement") && tickCount>=ready.getOrDefault("rappel",0)
                        && corridor(d-2.878,aim)){
                    faceYaw(aim,180);
                    ready.put("jugement",tickCount+360);
                    ready.put("rappel",tickCount+230);
                    ready.put("bond",tickCount+222);
                    distance=d-2.878;
                    start("jugement");
                    return true;
                }
                if(available("rappel")){
                    faceYaw(aim,180);
                    ready.put("rappel",tickCount+192);
                    start("rappel");
                    return true;
                }
            }
            if(d<=10.5 && hasLineOfSight(getTarget()) && available("bond") && onGround() && level().noCollision(this,getBoundingBox().move(0,1.52,0))){
                ready.put("bond",tickCount+165);start("bond");return true;
            }
            return false;
        }
        ArrayList<String> options=new ArrayList<>();
        if(d<=2.4){options.add("talon");options.add("riposte");}
        if(d<=3.65){options.add("revers");options.add("revers");}
        if(d<=3.86 && phases.hasJudgment())options.add("rotation");
        if(d>=1.14)options.add("seisme");
        options.removeIf(n->!available(n));
        if(options.isEmpty())return false;
        String next=options.get(random.nextInt(options.size()));
        ready.put(next,tickCount+switch(next){case "rotation","seisme"->148;case "talon"->115;default->93;});
        start(next);return true;
    }
    private boolean available(String name){return !previous.equals(name)&&tickCount>=ready.getOrDefault(name,0);}
    private Vec3 forward(){return Vec3.directionFromRotation(0,facing);}
    private boolean front(Player p,double deg){return front((LivingEntity)p,deg);}
    private boolean front(LivingEntity p,double deg){
        Vec3 to=p.position().subtract(position()).multiply(1,0,1);
        return to.lengthSqr()<.01||to.normalize().dot(Vec3.directionFromRotation(0,getYRot()))>=Math.cos(Math.toRadians(deg*.5));
    }
    private void harm(Player p,double strength,double push) {
        if(!eligible(p)||!hasLineOfSight(p)||!touched.add(p.getUUID()))return;
        strike(p,strength,false);if(p.isAlive())
            p.knockback(push,getX()-p.getX(),getZ()-p.getZ());
    }
    private void arc(ServerLevel w,double reach,double width,double strength,double push){
        touched.clear();
        for(Player p:w.players())if(distanceToSqr(p)<=reach*reach&&front(p,width))harm(p,strength,push);
    }
    private void wave(ServerLevel w,int impact,double ahead,double radius,double strength) {
        int age=frame-impact;
        if(age<0||age>18)return;
        Vec3 c=position().add(forward().scale(ahead));
        double r=radius*(1-Math.pow(1-age/18.,2));
        if(age%2==0)for(int j=0;j<36;j++){
            double a=2*Math.PI*j/36;
            w.sendParticles(ParticleTypes.FLAME,c.x+Math.cos(a)*r,c.y+.12,c.z+Math.sin(a)*r,1,.05,.06,.05,.012);
        }
        for(Player p:w.players()){
            Vec3 v=p.position().subtract(c);
            if(Math.abs(v.y)>1.65)continue;
            double near=v.horizontalDistance();
            if(near<=Math.max(1.37,r+.44)&&near<=radius+.14&&near>=r-1.42)
                harm(p,near<1.6?strength:strength*.57,near<1.6?1.12:.64);
        }
    }
    private Vec3 hammerSample(int t){
        float[] local=species().fxAt("korvath."+action+"@marteau",t*.05f);
        return local==null||local.length<6?null:fxWorld(local,facing)[0];
    }
    private static final net.minecraft.network.syncher.EntityDataAccessor<org.joml.Vector3f> CORRECTION=
        net.minecraft.network.syncher.SynchedEntityData.defineId(Korvath.class,net.minecraft.network.syncher.EntityDataSerializers.VECTOR3);
    @Override protected void defineSynchedData(){super.defineSynchedData();entityData.define(CORRECTION,new org.joml.Vector3f());}
    public org.joml.Vector3f course(){return entityData.get(CORRECTION);}
    private UUID marked;
    private Vec3 previousHead,adjust=Vec3.ZERO;
    private int orders,commandAt,ultimateAt,blocked;
    private boolean cover;
    private List<KorvathTitan> unit(){
        var troops=level().getEntitiesOfClass(KorvathTitan.class,getBoundingBox().inflate(64),t->t.under(this));
        troops.sort(Comparator.comparing(KorvathTitan::getUUID));return troops;
    }
    private void order(String key){
        var troops=unit();
        for(int i=0;i<troops.size();i++)troops.get(i).command(key,getTarget() instanceof Player p?p:null,i,troops.size());
    }
    private void leave(){
        Autorite.clear(this);
        if(!level().isClientSide)for(var t:unit())t.dismiss();
    }
    private ServerPlayer marked(ServerLevel w){
        if(marked!=null && w.getPlayerByUUID(marked) instanceof ServerPlayer p && eligible(p))return p;
        return null;
    }
    private void strike(Player p,double amount,boolean guaranteed){
        if(p.isBlocking()){
            var shield=p.getUseItem();
            var hand=p.getUsedItemHand();
            p.getCooldowns().addCooldown(shield.getItem(),100);
            shield.hurtAndBreak(64,p,who->who.broadcastBreakEvent(hand));
            p.stopUsingItem();level().broadcastEntityEvent(p,(byte)30);
        }
        if(guaranteed)p.invulnerableTime=0;
        p.hurt(damageSources().mobAttack(this),(float)(getAttributeValue(Attributes.ATTACK_DAMAGE)*amount));
    }
    private void recall(ServerLevel w){
        if(frame<30||frame>68)return;
        if(frame==30){
            marked=getTarget() instanceof ServerPlayer sp&&eligible(sp)?sp.getUUID():null;
            adjust=Vec3.ZERO;previousHead=hammerSample(30);
        }
        ServerPlayer target=marked(w);
        if(frame<=49&&target!=null){
            adjust=target.position().add(0,target.getBbHeight()*.58,0).subtract(hammerSample(49));
        }
        Vec3 local=adjust.yRot((float)Math.toRadians(facing));
        entityData.set(CORRECTION,new org.joml.Vector3f((float)local.x,(float)local.y,(float)local.z));
        Vec3 b=hammerSample(frame).add(adjust.scale(Doctrine.travel(frame)));
        Vec3 a=previousHead;previousHead=b;
        if(frame<=49){
            int n=Math.min(128,1+(int)(a.distanceTo(b)*4));
            Set<BlockPos> seen=new HashSet<>();
            for(int i=1;i<=n;i++){
                Vec3 c=a.lerp(b,i/(double)n);
                for(double h:new double[]{-.37,.37}){
                    BlockPos q=BlockPos.containing(c.add(0,h,0));
                    if(seen.add(q))Autorite.breach(w,this,q);
                }
            }
        }
        if(frame==49){
            w.sendParticles(ParticleTypes.END_ROD,b.x,b.y,b.z,36,.19,.19,.19,.139);
            if(target!=null){
                touched.add(marked);
                strike(target,1.06,true);
                if(eligible(target))Autorite.lock(this,target,Doctrine.release(action.equals("jugement"))-frame);
            }
        }
        if(frame==50)touched.clear();
        if(action.equals("rappel")&&frame==61)Autorite.clear(this);
        if(frame==68){entityData.set(CORRECTION,new org.joml.Vector3f());return;}
        for(Player p:w.players()){
            if(!eligible(p)||touched.contains(p.getUUID())||marked!=null&&marked.equals(p.getUUID())&&frame<59)continue;
            AABB body=p.getBoundingBox().inflate(.47);
            if(body.contains(b)||body.clip(a,b).isPresent())harm(p,frame<=49?1.06:.71,frame<=49?.72:.29);
        }
    }
    private void atmosphere(ServerLevel w,LivingEntity enemy){
        if(variant()>0 && tickCount%5==0 && onGround() && groundSpeed()>.016){
            w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,getX(),getY()+.1,getZ(),2,.51,.04,.36,.006);
        }
        if(enemy==null||!action.isEmpty()||pause>0||distanceTo(enemy)<2.8||hasLineOfSight(enemy)){blocked=0;return;}
        if(++blocked<16||tickCount%6!=0)return;
        Vec3 d=enemy.position().subtract(position()).multiply(1,0,1).normalize();
        for(double l:new double[]{1.04,1.64})
            for(double x:new double[]{-.55,0,.55})
                for(int h=0;h<5;h++)
                    Autorite.breach(w,this,BlockPos.containing(position().add(d.scale(l)).add(x*d.z,h+.13,-x*d.x)));
    }
    private void verdict(ServerLevel w){
        Vec3 c=position().add(forward().scale(2.878));
        for(int k=0;k<3;k++){
            if(frame!=Doctrine.ERUPT[k])continue;
            touched.clear();
            for(ServerPlayer p:w.players()){
                Vec3 v=p.position().subtract(c);
                if(Math.abs(v.y)<3.8&&Doctrine.inside(k,v.horizontalDistance()))harm(p,1.15,.85);
            }
        }
        if(frame==150)touched.clear();
        if(frame>=150)for(ServerPlayer p:w.players()){
            Vec3 v=p.position().subtract(c);
            if(Doctrine.wave(frame,v.horizontalDistance(),v.y))harm(p,1.34,1.6);
        }
    }
    private void repel(ServerLevel w){
        for(LivingEntity x:w.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(5),v->!(v instanceof Player)&&!(v instanceof BehemoonCreature)&&v.isAlive())){
            if(distanceToSqr(x)<=25&&hasLineOfSight(x))x.knockback(1.37,getX()-x.getX(),getZ()-x.getZ());
        }
    }
    private void title(ServerLevel w){
        for(ServerPlayer p:w.players())if(distanceToSqr(p)<48*48){
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(8,51,14));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal("KORVATH").withStyle(net.minecraft.ChatFormatting.GOLD,net.minecraft.ChatFormatting.BOLD)));
        }
    }

    private void sweep(ServerLevel w){
        if(!Phases.sweeping(frame))return;
        if(frame==49)touched.clear();
        Vec3 point=hammerSample(frame);
        if(point==null)return;
        Vec3 dir=point.subtract(position()).multiply(1,0,1);
        for(Player player:w.players()){
            Vec3 offset=player.position().subtract(position());
            if(Math.abs(offset.y)>1.65||offset.horizontalDistance()>dir.length()+1.03)continue;
            if(offset.multiply(1,0,1).normalize().dot(dir.normalize())<.865)continue;
            harm(player,frame<49?.87:1.04,frame<49?.14:.94);
        }
    }
    private double landingY;
    private void judgment(ServerLevel w){
        if(frame<=68){recall(w);return;}
        if(frame==86){
            touched.clear();
            LivingEntity target=marked(w);
            if(target!=null){
                distance=Mth.clamp(target.position().subtract(position()).dot(forward())-2.878,0,14.622);
            }
            while(distance>0 && !corridor(distance,facing))distance=Math.max(0,distance-1);
            landingY=getY();
        }
        if(frame>=91 && frame<=123){
            double x=(frame-91)/32.,old=Math.max(0,(frame-92)/32.);
            double dx=distance*(ease(x)-ease(old));
            setNoGravity(frame<123);
            setDeltaMovement(Vec3.ZERO);
            move(MoverType.SELF,forward().scale(dx).add(0,Phases.height(x)-Phases.height(old),0));
            fallDistance=0;
        }
        if(frame>=86 && frame<123 && frame%3==2){
            double remain=distance*(1-ease(Math.max(0,(frame-91)/32.)));
            Vec3 c=position().add(forward().scale(remain+2.878));
            for(int j=0;j<20;j++){
                double angle=j*Math.PI*.1+frame*.055;
                w.sendParticles(ParticleTypes.FLAME,c.x+1.35*Math.cos(angle),landingY+.12,c.z+1.35*Math.sin(angle),1,.018,.02,.018,.001);
            }
        }
        if(frame==123){
            ServerPlayer locked=marked(w);
            if(locked!=null && touched.add(locked.getUUID())){
                strike(locked,1.44,true);
                w.sendParticles(ParticleTypes.FLAME,locked.getX(),locked.getY()+.25,locked.getZ(),36,.37,.15,.37,.083);
            }
            Autorite.clear(this);
            Vec3 impact=position().add(forward().scale(2.878));
            w.sendParticles(ParticleTypes.LAVA,impact.x,impact.y+.16,impact.z,28,.54,.11,.54,.07);
        }
        wave(w,123,2.878,5.49,1.44);
    }
    private void resolve(ServerLevel w){
        if((action.equals("seisme")&&frame==55)||(action.equals("jugement")&&frame==123)||(action.equals("verdict")&&frame==150))repel(w);
        switch(action){
            case "verdict" -> verdict(w);
            case "rappel" -> recall(w);
            case "jugement" -> judgment(w);
            case "revers" -> sweep(w);
            case "riposte" -> {if(frame==25)arc(w,2.52,107,.72,1.28);}
            case "talon" -> wave(w,22,.31,2.43,.78);
            case "seisme" -> wave(w,55,2.878,5.63,1.55);
            case "rotation" -> {
                if(frame>=19&&frame<=59){
                    float[] a=species().fxAt("korvath.rotation@marteau",frame/20f);
                    if(a!=null && a.length>=6){
                        Vec3 v=fxWorld(a,facing)[0].subtract(position()).multiply(1,0,1);
                        for(Player p:w.players()){
                            Vec3 off=p.position().subtract(position());
                            if(Math.abs(off.y)<2 && off.horizontalDistance()<=3.86 &&
                               off.multiply(1,0,1).normalize().dot(v.normalize())>.825)harm(p,1.07,1.14);
                        }
                    }
                }
            }
            case "bond" -> {
                if(frame>=17&&frame<=45){
                    double x=(frame-17)/28.,old=Math.max(0,(frame-18)/28.);
                    double d=distance*(ease(x)-ease(old));
                    double dy=1.47756*4*(x*(1-x)-old*(1-old));
                    setNoGravity(frame<45);
                    setDeltaMovement(Vec3.ZERO);
                    move(MoverType.SELF,forward().scale(d).add(0,dy,0));
                    fallDistance=0;
                }
                wave(w,45,2.878,3.17,1.28);
            }
        }
    }
    private static double ease(double x){return x*x*(3-2*x);}
    private void transform(ServerLevel w){
        int a=frame-phases.flash();
        if(a>=0&&variant()!=phases.current()){
            setVariant(phases.current());
            if(variant()==1){title(w);commandAt=tickCount+76;}
            if(variant()==3)ultimateAt=tickCount+90;
            applyPhase();
            bar.setColor(variant()==1?BossEvent.BossBarColor.RED:BossEvent.BossBarColor.YELLOW);
        }
        if(a>=-17&&a<=23){
            for(int j=0;j<7;j++){
                double th=2*Math.PI*j/7+frame*.21;
                double r=1.5+.23*Math.cos(a*.49+j);
                double height=.24+((frame+j*6)%20)*.199;
                w.sendParticles(ParticleTypes.END_ROD,getX()+r*Math.cos(th),getY()+height,getZ()+r*Math.sin(th),2,.072,.16,.072,.042);
            }
            if(a==0)w.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,getX(),getY()+1.93,getZ(),143,1.06,1.32,1.06,.342);
        }
    }
    private void summonDue(ServerLevel w,int timer){
        if(!phases.due(variant()>=phases.current(),timer))return;
        if(timer!=phases.arrival()&&tickCount%20!=0)return;
        for(int tries=0;tries<2&&phases.due(variant()>=phases.current(),timer);tries++){
            if(!summonOne(w,phases.count()))break;
            phases.commit();
        }
    }
    private boolean summonOne(ServerLevel w,int slot){
        var registry=ModCreatures.TYPES.get("titan_de_korvath");
        if(registry==null||!registry.isPresent())return false;
        var guard=registry.get().create(w);
        if(guard==null)return false;
        for(int i=0;i<24;i++){
            double angle=Math.toRadians(facing+(slot%2==0?1:-1)*(104+slot/2*25+37*i));
            double r=4.5+slot/2*.93+i%3;
            BlockPos p=BlockPos.containing(getX()-Math.sin(angle)*r,getY(),getZ()+Math.cos(angle)*r);
            if(!w.hasChunkAt(p))continue;
            for(int dy:new int[]{0,1,-1,2,-2}){
                BlockPos b=p.offset(0,dy,0);
                if(!w.getBlockState(b.below()).isFaceSturdy(w,b.below(),net.minecraft.core.Direction.UP))continue;
                guard.moveTo(b.getX()+.5,b.getY(),b.getZ()+.5,facing,0);
                if(!w.getWorldBorder().isWithinBounds(guard.getBoundingBox())||w.containsAnyLiquid(guard.getBoundingBox())||!w.noCollision(guard)||
                   !w.getEntities(guard,guard.getBoundingBox()).isEmpty())continue;
                guard.finalizeSpawn(w,w.getCurrentDifficultyAt(b),MobSpawnType.MOB_SUMMONED,null,null);
                guard.setPersistenceRequired();guard.home=b;
                if(guard instanceof KorvathTitan t)t.bind(this);
                if(getTarget()!=null)guard.setTarget(getTarget());
                if(!w.addFreshEntity(guard))return false;
                w.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,guard.getX(),guard.getY()+1.7,guard.getZ(),90,.55,1.18,.55,.19);
                return true;
            }
        }
        return false;
    }
    @Override protected void tickDeath(){
        if(level() instanceof ServerLevel w)paroles.tick(this,w,"chute",deathTime);
        super.tickDeath();
    }
    @Override public void addAdditionalSaveData(CompoundTag t){
        super.addAdditionalSaveData(t);
        paroles.save(t);
        t.putInt("KvOrders",orders);t.putInt("KvUlt",Math.max(0,ultimateAt-tickCount));t.putInt("KvCmd",Math.max(0,commandAt-tickCount));
        t.putInt("KVPhase",phases.current());t.putInt("KVHigh",phases.requested());
        t.putInt("KVGuards",phases.count());t.putInt("KVLook",variant());
        t.putString("KVLast",previous);t.putFloat("KVYaw",facing);
    }
    @Override public void readAdditionalSaveData(CompoundTag t){
        super.readAdditionalSaveData(t);
        paroles.load(t);
        orders=t.getInt("KvOrders");ultimateAt=tickCount+t.getInt("KvUlt");commandAt=tickCount+t.getInt("KvCmd");
        phases.restore(t.getInt("KVPhase"),t.getInt("KVHigh"),t.getInt("KVGuards"));
        setVariant(Mth.clamp(t.getInt("KVLook"),0,phases.current()));
        applyPhase();
        setNoGravity(false);
        facing=t.getFloat("KVYaw");previous=t.getString("KVLast");
        bar.setColor(variant()>=2?BossEvent.BossBarColor.YELLOW:BossEvent.BossBarColor.RED);
        if(phases.current()>variant()&&phases.current()>0){
            start(switch(phases.current()){case 1->"entree";case 2->"ascension";default->"apogee";});
        }else{action="";frame=0;pause=12;}
    }
}
