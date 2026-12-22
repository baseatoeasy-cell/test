package dev.behemothmoon.aelthir;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Interface privée du joueur. Aucune sélection de dialogue n'est envoyée au serveur. */
final class MiroirEcran extends Screen {
    private static final String P = "miroir.behemothmoon.aelthir.";
    private static ResourceLocation texture(String nom) {
        return new ResourceLocation("behemothmoon","textures/gui/aelthir/" + nom + ".png");
    }
    private static final ResourceLocation PORTRAIT = texture("portrait");
    private static final ResourceLocation VISAGE = texture("mimique");
    private static final ResourceLocation GLACE = texture("ilun");
    private static final int[] BOUCHE = {-1,0,1,0,-1,2,0,1,0,-1,0,1,0,-1,2,1,0,1,-1,0};
    private final BlockPos base;
    private final boolean connu;
    private final String cle;
    private final Button[] choix = new Button[3];
    private int age, index = -1, debut, x, y, l, w, h, droite, largeurTexte, premier;
    private boolean quitte;
    private Component parole;

    static void ouvrir(BlockPos base, boolean connu) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !mc.level.getBlockState(base).is(MiroirAelthir.BLOC.get())) return;
        mc.setScreen(new MiroirEcran(base, connu));
        son(MiroirAelthir.EVEIL.get());
    }
    private static void son(SoundEvent e) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(e, 1f, 0.6f));
    }
    private MiroirEcran(BlockPos base, boolean connu) {
        super(Component.translatable(P+"titre"));
        this.base = base;
        this.connu = connu;
        this.cle = P + (connu ? "1." : "0.");
        this.parole = texte("r0");
        this.debut = 24;
    }
    private Component texte(String k) { return Component.translatable(cle+k); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void tick() {
        age++;
        if (minecraft.level == null || minecraft.player == null
                || !minecraft.player.isAlive()
                || minecraft.player.distanceToSqr(Vec3.atCenterOf(base)) > 64
                || !minecraft.level.getBlockState(base).is(MiroirAelthir.BLOC.get())) onClose();
    }
    @Override public void onClose() {
        if (!quitte) {
            quitte = true;
            son(MiroirAelthir.SILENCE.get());
        }
        super.onClose();
    }
    @Override protected void init() {
        // Les coordonnées d'interface de Minecraft tiennent déjà compte du facteur d'échelle.
        int marge = 9;
        l = Math.min(width-2*marge, 576);
        h = Math.min(height-2*marge, 304);
        x = (width-l)/2;
        y = (height-h)/2;
        w = Math.min(l/3, ((h-36)*2/3)) & ~1;
        droite = x+w+22;
        largeurTexte = l-w-34;
        premier = y+h-100;
        for (int i=0;i<3;i++) {
            final int id=i;
            choix[i] = addRenderableWidget(Button.builder(texte("q"+i), a -> dire(id))
                    .bounds(droite,premier+23*i,largeurTexte,20).build());
        }
        addRenderableWidget(Button.builder(Component.translatable(P+"fermer"), a -> onClose())
                .bounds(droite+largeurTexte-68, y+h-29,68,20).build());
    }
    private void dire(int id) {
        index = id;
        parole = texte("r"+(id+1));
        debut = Math.max(24,age);
        son(MiroirAelthir.REPONSE.get());
    }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key >= 49 && key <= 51) { dire(key-49); return true; }
        return super.keyPressed(key,scan,mods);
    }
    private static void bord(GuiGraphics gg, int a, int b, int c, int d, int couleur) {
        gg.fill(a,b,c,b+1,couleur); gg.fill(a,d-1,c,d,couleur);
        gg.fill(a,b,a+1,d,couleur); gg.fill(c-1,b,c,d,couleur);
    }
    @Override public void render(GuiGraphics gg, int mx, int my, float partial) {
        renderBackground(gg);
        gg.fillGradient(x,y,x+l,y+h,0xfd0b3039,0xfc03121b);
        bord(gg,x,y,x+l,y+h,0xffd5a856);
        int px=x+11, ph=w*3/2, py=y+(h-ph)/2;
        bord(gg,px-4,py-4,px+w+4,py+ph+4,0xff31978e);
        bord(gg,px-2,py-2,px+w+2,py+ph+2,0xffefcf89);
        float t=age+partial;
        gg.blit(GLACE,px,py,w,ph,0,0,64,96,64,96);
        float p=Mth.clamp(t/24f,0f,1f);
        int ligne=py+ph-(int)(ph*p*p*(3-2*p));
        if (ligne < py+ph) {
            gg.enableScissor(px,ligne,px+w,py+ph);
            RenderSystem.enableBlend();
            if (connu) {
                gg.pose().pushPose();
                gg.pose().translate(px,py,0);
                gg.pose().scale(w/512f,w/512f,1f);
                gg.blit(PORTRAIT,0,0,0,0,512,768,512,768);
                dessinerVisage(gg,t);
                gg.pose().popPose();
            } else if (minecraft.player != null) {
                ResourceLocation skin=minecraft.player.getSkinTextureLocation();
                gg.pose().pushPose();
                gg.pose().translate(px+w*.5f,py+ph*.5f,0);
                float zoom=ph/40f;
                gg.pose().scale(zoom,zoom,1);
                boolean mince="slim".equals(minecraft.player.getModelName());
                int bras=mince ? 3 : 4;
                // Textures officielles du joueur déjà résolues par le client.
                gg.blit(skin,-4,-16,8,8,8,8,64,64);
                gg.blit(skin,-4,-8,20,20,8,12,64,64);
                gg.blit(skin,-4-bras,-8,44,20,bras,12,64,64);
                gg.blit(skin,4,-8,36,52,bras,12,64,64);
                gg.blit(skin,-4,4,4,20,4,12,64,64);
                gg.blit(skin,0,4,20,52,4,12,64,64);
                gg.blit(skin,-4,-16,40,8,8,8,64,64);
                gg.blit(skin,-4,-8,20,36,8,12,64,64);
                gg.blit(skin,-4-bras,-8,44,36,bras,12,64,64);
                gg.blit(skin,4,-8,52,52,bras,12,64,64);
                gg.blit(skin,-4,4,4,36,4,12,64,64);
                gg.blit(skin,0,4,4,52,4,12,64,64);
                gg.pose().popPose();
            }
            RenderSystem.disableBlend();
            gg.disableScissor();
            if (p<1) {
                gg.fill(px,ligne,px+w,ligne+1,0xffc7ffed);
                gg.fillGradient(px,ligne+1,px+w,Math.min(ligne+13,py+ph),0x8763f5e1,0x0038e0de);
            }
        }
        for (int i=1;i<=27;i++) {
            int dx=(37*i+11)%w, dy=Math.floorMod(47*i-(int)(t*(.19f+.08f*(i%4))),ph);
            if (dx>w*.27f && dx<w*.73f && dy<ph*.57f) continue;
            int alpha=(int)(125+92*Math.sin(t*.12+i*4));
            gg.fill(px+dx,py+dy,px+dx+1,py+dy+1,alpha<<24 | 0x9bfff1);
        }
        gg.drawString(font,texte("nom"),droite,y+12,0xffedd398,false);
        gg.drawString(font,texte("role"),droite,y+25,0xff89e4da,false);
        gg.fill(droite,y+39,droite+largeurTexte,y+40,0xff896b41);
        gg.drawWordWrap(font,parole,droite,y+48,largeurTexte,0xfff9f0e2);
        if (index >= 0) gg.fill(droite-4,premier+index*23,droite-2,premier+index*23+20,0xff7efae4);
        super.render(gg,mx,my,partial);
    }
    private void dessinerVisage(GuiGraphics gg,float t) {
        float f=(t+32.4f)%92.6f;
        int clignement= f<1.1f || (f>2.44f && f<3.66f) ? 0 : f<2.46f ? 1 : -1;
        if (clignement>=0) gg.blit(VISAGE,160,228,0,clignement*64,192,64,256,256);
        float sec=(t-debut)/20f;
        if (sec<0) return;
        String m=parole.getString();
        int i=(int)(sec*22);
        if (i>=m.length() || !Character.isLetter(m.charAt(i))) return;
        int a=BOUCHE[(int)(sec*10)%BOUCHE.length];
        if (a>=0) gg.blit(VISAGE,160,324,0,128+40*a,192,40,256,256);
    }
}
