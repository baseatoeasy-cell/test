package dev.behemothmoon.val;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** v2.32.0 (ChatGPT's commerce V5) - client Forge. Utilise le MerchantMenu ouvert par le serveur avec ses 39 slots.
 * Filtre les échanges directs uniquement. Les machines gardent leur propre écran. */
@Mod.EventBusSubscriber(modid="behemothmoon",value=Dist.CLIENT)
public final class ValCounter extends AbstractContainerScreen<MerchantMenu>{
    private final ValBrain.Job role;
    private final ResourceLocation back,face;
    /** v2.33.0 - the trader himself, drawn in the portrait's frame when his trade has no painted portrait (innkeeper, musician). */
    private Villager trader;
    private boolean painted=true;
    private static final int IVORY=0xfff9efd6, MINT=0xff7bf4cc, GOLD=0xffffd686, RED=0xffff9d89;
    private int selected,first;
    private ItemStack info=ItemStack.EMPTY;
    private static String tr(String key,Object... args){
        return Component.translatable("behemothmoon.val.comptoir."+key,args).getString();
    }
    private static ResourceLocation gui(String name){
        return new ResourceLocation("behemothmoon","textures/gui/val/"+name+".png");
    }
    @SubscribeEvent public static void open(ScreenEvent.Opening e){
        Minecraft mc=Minecraft.getInstance();
        if(mc.player==null||mc.level==null||!(e.getNewScreen() instanceof MerchantScreen vanilla)||vanilla.getClass()!=MerchantScreen.class)return;
        // v2.32.0 - the villager aimed at, else the nearest Sélénien with a trade (the crosshair may have slipped)
        Villager v=mc.hitResult instanceof EntityHitResult hit&&hit.getEntity() instanceof Villager aimed?aimed
            :mc.level.getEntitiesOfClass(Villager.class,mc.player.getBoundingBox().inflate(6),x->ValCitizens.job(x)!=null&&!x.isBaby())
              .stream().min(java.util.Comparator.comparingDouble(x->x.distanceToSqr(mc.player))).orElse(null);
        if(v==null||v.isBaby())return;
        var style=ValCitizens.look(v);var role=ValCitizens.job(v);
        if(style!=null&&role!=null)
            {
                ValCounter c=new ValCounter(vanilla.getMenu(),mc.player.getInventory(),vanilla.getTitle(),role,style);
                c.trader=v;
                c.painted=mc.getResourceManager().getResource(c.face).isPresent();
                e.setNewScreen(c);
            }
    }
    public ValCounter(MerchantMenu menu,Inventory inv,Component title,ValBrain.Job role,ValLife.Look style){
        super(menu,inv,title);this.role=role;back=gui(role.id()+"_fond");face=gui(style.model(role,false));
        imageWidth=304;imageHeight=200;
    }
    // Décalage de l'origine pour conserver les coordonnées des slots vanilla.
    @Override protected void init(){
        imageWidth=304;imageHeight=200;super.init();leftPos+=14;topPos+=28;
        imageWidth=276;imageHeight=166;
    }
    private int X(){return leftPos-14;}
    private int Y(){return topPos-28;}
    private void texture(GuiGraphics g,ResourceLocation id,int x,int y,int w,int h,int u,int v){
        g.blit(id,X()+x,Y()+y,w,h,0f,0f,u,v,u,v);
    }
    private void txt(GuiGraphics g,String t,int x,int cy,int width,int height,int color,int side){
        float s=Math.min(height/9f,width/(float)Math.max(font.width(t),1));
        g.pose().pushPose();g.pose().translate(X()+x-side*font.width(t)*s/2,Y()+cy-4*s,0);g.pose().scale(s,s,1);
        g.drawString(font,t,0,0,color,true);g.pose().popPose();
    }
    private void drawStack(GuiGraphics g,ItemStack a,int x,int y,int mx,int my,boolean surcharge){
        if(a.isEmpty())return;
        g.renderItem(a,X()+x,Y()+y);
        if(a.getCount()>1){g.pose().pushPose();g.pose().translate(0,0,200);txt(g,""+a.getCount(),x+17,y+14,17,8,surcharge?RED:IVORY,2);g.pose().popPose();} // v2.33.0 - above the item
        if(mx>=x&&mx<x+17&&my>=y&&my<y+17)info=a;
    }
    private int maxFirst(){return Math.max(0,menu.getOffers().size()-6);}
    private static int penalty(MerchantOffer o){
        int n=o.getBaseCostA().getCount(),qty=o.getCostA().getCount();
        return qty==ValPrices.price(n,50)&&n>=3?50:qty>n?25:0;
    }
    @Override protected void renderBg(GuiGraphics g,float delta,int mouseX,int mouseY){
        int mx=mouseX-X(),my=mouseY-Y(); info=ItemStack.EMPTY;
        var offers=menu.getOffers();
        texture(g,back,0,0,304,200,304,200);
        if(painted||trader==null)texture(g,face,11,10,28,27,96,96);
        else{
            g.enableScissor(X()+11,Y()+10,X()+39,Y()+37);
            net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(g,X()+25,Y()+70,27,X()+25-mouseX,Y()+18-mouseY,trader);
            g.disableScissor();
        }
        txt(g,Component.translatable("entity.minecraft.villager.behemothmoon."+role.id()).getString(),47,14,133,10,IVORY,0);
        int lv=Math.max(1,Math.min(5,menu.getTraderLevel())),xp=menu.getTraderXp();
        txt(g,Component.translatable("merchant.level."+lv).getString(),47,24,57,8,GOLD,0);
        int[] levels=ValPrices.XP;
        txt(g,lv==5?tr("max"):xp+" / "+levels[lv]+" XP",171,24,67,7,MINT,2);
        float fill=lv==5?1:Math.max(0,Math.min(1,(xp-levels[lv-1])/(float)(levels[lv]-levels[lv-1])));
        g.fill(X()+48,Y()+31,X()+48+(int)(123*fill),Y()+34,MINT);
        txt(g,tr("echanges"),11,49,60,8,IVORY,0);
        txt(g,Component.translatable("container.inventory").getString(),121,104,60,8,IVORY,0);
        txt(g,tr("lingots"),271,104,87,7,GOLD,2);
        var money=net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new ResourceLocation("behemothmoon","behemoth_ingot"));
        if(money!=null)drawStack(g,new ItemStack(money),273,96,mx,my,false);
        if(offers.isEmpty())return;
        selected=Math.min(selected,offers.size()-1);first=Math.min(first,maxFirst());
        int tax=offers.stream().mapToInt(ValCounter::penalty).max().orElse(0);
        txt(g,tr(tax==50?"hostilite":tax==25?"mefiance":"entente"),210,18,79,8,tax>0?RED:MINT,0);
        txt(g,tax>0?tr("hausse",tax):tr("habituel"),210,28,79,7,IVORY,0);
        txt(g,(first+1)+"–"+Math.min(first+6,offers.size())+" / "+offers.size(),112,49,41,7,MINT,2);
        for(int k=0;k<6;k++){
            int y=57+22*k,i=k+first;
            if(i>=offers.size()){
                g.fill(X()+10,Y()+y,X()+104,Y()+y+21,0xff10252e);
                txt(g,Component.translatable("merchant.level."+(Math.min(i/2,4)+1)).getString(),57,y+10,81,7,0xff829f9f,1);continue;
            }
            var o=offers.get(i);
            if(i==selected)texture(g,gui("selection"),10,y,94,21,94,21);
            if(o.getCostB().isEmpty())g.fill(X()+32,Y()+y+3,X()+41,Y()+y+16,i==selected?0xff27565a:0xff193940);
            drawStack(g,o.getCostA(),16,y+2,mx,my,tax!=0);
            drawStack(g,o.getCostB(),38,y+2,mx,my,false);
            drawStack(g,o.getResult(),79,y+2,mx,my,false);
            if(o.isOutOfStock()){
                g.fill(X()+11,Y()+y+1,X()+103,Y()+y+20,0xa009171e);
                txt(g,"×",60,y+10,18,15,RED,1);
            }
        }
        if(maxFirst()>0)texture(g,gui("curseur"),106,59+104*first/maxFirst(),5,24,5,24);
        var o=offers.get(selected);
        txt(g,o.getResult().getHoverName().getString(),205,52,162,8,GOLD,1);
        txt(g,o.isOutOfStock()?tr("epuise"):tr("stock",o.getMaxUses()-o.getUses(),o.getMaxUses()),124,90,78,7,o.isOutOfStock()?RED:MINT,0);
        txt(g,lv==5?tr("maitrise"):tr("xp",o.getXp()),287,90,78,7,MINT,2);
        // Les emplacements de paiement et de résultat sont rendus par AbstractContainerScreen.
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){}
    @Override public void render(GuiGraphics g,int mx,int my,float delta){
        renderBackground(g);super.render(g,mx,my,delta);
        if(!info.isEmpty())g.renderTooltip(font,info,mx,my);else renderTooltip(g,mx,my);
    }
    private void select(int i){
        if(i<0||i>=menu.getOffers().size()||minecraft==null||minecraft.getConnection()==null)return;
        selected=i;first=Math.max(0,Math.min(first,selected));if(selected>=first+6)first=selected-5;
        menu.setSelectionHint(i);menu.tryMoveItems(i);
        minecraft.getConnection().send(new ServerboundSelectTradePacket(i));
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        double u=x-X(),v=y-Y();
        if(button==0&&u>=10&&u<114&&v>=57&&v<189){
            if(u>=105) first=Math.max(0,Math.min(maxFirst(),(int)Math.round((v-68)*maxFirst()/104.)));
            else select(first+(int)((v-57)/22));
            return true;
        }
        if(u>=0&&u<304&&v>=0&&v<200&&(u<14||u>=290||v<28||v>=194))return true;
        return super.mouseClicked(x,y,button);
    }
    @Override public boolean mouseScrolled(double x,double y,double delta){
        if(x>=X()+8&&x<X()+115){
            first=Math.max(0,Math.min(maxFirst(),first-(int)Math.signum(delta)));return true;
        }
        return super.mouseScrolled(x,y,delta);
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(key==264||key==265){select(selected+(key==264?1:-1));return true;}
        return super.keyPressed(key,scan,mods);
    }
}
