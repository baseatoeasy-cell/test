package dev.behemothmoon.aelthir;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

/**
 * v2.36.0 - the mirror's own menu (Alexandre, 22/12): the glass on the left, two ways on the right - see oneself, or call
 * Aelthir. The one under the hand already shows in the glass. The reflection is the player as he stands, armour and all, and
 * turns when dragged; Aelthir answers from a list that grows with what this player has lived.
 */
public final class MiroirEcran extends Screen {
    private static final String P = "miroir.behemothmoon.aelthir.";
    private static ResourceLocation texture(String nom) {
        return new ResourceLocation("behemothmoon","textures/gui/aelthir/" + nom + ".png");
    }
    private static final ResourceLocation PORTRAIT = texture("portrait"), VISAGE = texture("mimique"), GLACE = texture("ilun");
    private static final int[] BOUCHE = {-1,0,1,0,-1,2,0,1,0,-1,0,1,0,-1,2,1,0,1,-1,0};
    private static final int CHOIX = 0, REFLET = 1, AELTHIR = 2;

    private final BlockPos base;
    private int vecu;
    private int page = CHOIX, vu = REFLET;
    private int age, debut, eveil, x, y, l, w, h, droite, largeur;
    private float tour = 0, penche = 0;
    private String sujet;
    private boolean quitte;
    private Component parole = Component.empty();
    private List<FormattedCharSequence> lignes = List.of();

    static void ouvrir(BlockPos base, int vecu) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !mc.level.getBlockState(base).is(MiroirAelthir.BLOC.get())) return;
        mc.setScreen(new MiroirEcran(base, vecu));
        son(MiroirAelthir.EVEIL.get());
    }
    private static void son(SoundEvent e) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(e, 1f, 0.6f));
    }
    private MiroirEcran(BlockPos base, int vecu) {
        super(Component.translatable(P+"titre"));
        this.base = base;
        this.vecu = vecu;
    }
    /** (The CI reads and turns it.) */
    public int page() { return page; }
    public void aller(int p) { vers(p); }
    public void demander(String s) { dire(s); }
    public List<String> questions() { return sujets(); }

    private static Component t(String k) { return Component.translatable(P+k); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void tick() {
        age++;
        if (minecraft.level == null || minecraft.player == null || !minecraft.player.isAlive()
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
    private boolean a(int bit) { return (vecu & 1<<bit) != 0; }
    /** What may be asked today. */
    private List<String> sujets() {
        List<String> s = new ArrayList<>(List.of("qui","puissance","seul","legion","secret"));
        if (a(1)) s.add("eclaireuse");
        if (a(4)) s.add("maitre"); else if (a(2) && a(3)) s.add("bras2"); else if (a(2) || a(3)) s.add("bras1");
        if (a(5)) s.add("thalven");
        return s;
    }
    private void vers(int p) {
        page = p;
        if (p != CHOIX) vu = p;
        sujet = null;
        if (p == AELTHIR) {
            parole(t(a(0) ? "accueil.retour" : "accueil"));
            MiroirAelthir.parler(base);
            eveil = age;
            debut = age + 16;
            son(MiroirAelthir.REPONSE.get());
        } else if (p == REFLET) {
            parole(t("reflet.texte"));
            tour = penche = 0;
        }
        rebuildWidgets();
    }
    private void parole(Component c) {
        parole = c;
        lignes = font.split(c, largeur);
    }
    private void dire(String s) {
        sujet = s;
        parole(t(s+".r"));
        vecu |= 1;
        debut = age;
        son(MiroirAelthir.REPONSE.get());
        rebuildWidgets();
    }

    @Override protected void init() {
        int marge = 8;
        l = Math.min(width-2*marge, 580);
        h = Math.min(height-2*marge, 312);
        x = (width-l)/2;
        y = (height-h)/2;
        w = Math.min(l*2/5, (h-34)*2/3) & ~1;
        droite = x+w+26;
        largeur = l-w-38;
        if (page == CHOIX) {
            int haut = Math.min(74, (h-108)/2);
            addRenderableWidget(new Carte(droite, y+58, largeur, haut, REFLET, "reflet"));
            addRenderableWidget(new Carte(droite, y+66+haut, largeur, haut, AELTHIR, "parler"));
        } else {
            parole(parole);
            if (page == AELTHIR) {
                List<String> s = sujets();
                int place = y+h-34-(y+50+Math.max(44,lignes.size()*10)+6);
                int colonnes = s.size()*21 > place ? 2 : 1, rangs = (s.size()+colonnes-1)/colonnes;
                int lw = (largeur-(colonnes-1)*4)/colonnes, bas = y+h-34-rangs*21;
                for (int i=0;i<s.size();i++)
                    addRenderableWidget(new Ligne(droite+(i%colonnes)*(lw+4), bas+i/colonnes*21, lw, s.get(i)));
            }
            addRenderableWidget(new Petit(droite, y+h-27, 74, t("retour"), b -> vers(CHOIX)));
        }
        addRenderableWidget(new Petit(droite+largeur-74, y+h-27, 74, t("fermer"), b -> onClose()));
    }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key == 256 && page != CHOIX) { vers(CHOIX); return true; }
        int n = key-49;
        if (n >= 0 && n < 9) {
            if (page == CHOIX && n < 2) { vers(n+1); return true; }
            if (page == AELTHIR && n < sujets().size()) { dire(sujets().get(n)); return true; }
        }
        return super.keyPressed(key,scan,mods);
    }
    @Override public boolean mouseDragged(double mx, double my, int bouton, double dx, double dy) {
        if (page == REFLET) {
            tour += (float) dx*1.4f;
            penche = Mth.clamp(penche+(float) dy*.6f, -28, 28);
            return true;
        }
        return super.mouseDragged(mx,my,bouton,dx,dy);
    }

    // ------------------------------------------------------------------ the widgets

    private static void bord(GuiGraphics gg, int a, int b, int c, int d, int couleur) {
        gg.fill(a,b,c,b+1,couleur); gg.fill(a,d-1,c,d,couleur);
        gg.fill(a,b,a+1,d,couleur); gg.fill(c-1,b,c,d,couleur);
    }
    /** One of the two ways. */
    private final class Carte extends Button {
        final int vers; final String nom;
        float allume;
        Carte(int x, int y, int w, int h, int vers, String nom) {
            super(x,y,w,h,t("menu."+nom),b -> vers(vers),DEFAULT_NARRATION);
            this.vers = vers; this.nom = nom;
        }
        @Override protected void renderWidget(GuiGraphics gg, int mx, int my, float partial) {
            boolean sur = isHoveredOrFocused();
            if (sur && vu != vers) { vu = vers; eveil = age; }
            allume = Mth.lerp(.22f, allume, sur ? 1 : 0);
            int a = getX(), b = getY(), c = a+width, d = b+height;
            gg.fillGradient(a,b,c,d, sur ? 0xf01b6a68 : 0xc00c3a44, sur ? 0xf00c3c46 : 0xc0062530);
            bord(gg,a,b,c,d, sur ? 0xffffe6a6 : 0xff7f683c);
            gg.fill(a+2,b+2,a+2+(int)((width-4)*allume),b+3,0xff9bfff1);
            int cx = a+24, cy = b+height/2;
            gg.pose().pushPose();
            gg.pose().translate(cx,cy,0);
            gg.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(45));
            gg.fill(-9,-9,9,9,0xffd5a856); gg.fill(-8,-8,8,8, sur ? 0xff2fb7a9 : 0xff145059);
            gg.pose().popPose();
            gg.drawCenteredString(font, vers == REFLET ? "I" : "II", cx, cy-4, 0xfffff3cc);
            List<FormattedCharSequence> d2 = font.split(t("menu."+nom+".aide"), width-58);
            int n = Math.min(d2.size(), Math.max(1,(height-26)/10)), ty = b+(height-13-n*10)/2;
            gg.drawString(font, getMessage(), a+48, ty, sur ? 0xfffff3cc : 0xffedd398, false);
            for (int i=0;i<n;i++) gg.drawString(font, d2.get(i), a+48, ty+13+i*10, 0xffbfe3df, false);
        }
    }
    private final class Ligne extends Button {
        final String id;
        Ligne(int x, int y, int w, String id) {
            super(x,y,w,19,t(id+".q"),b -> dire(id),DEFAULT_NARRATION);
            this.id = id;
        }
        @Override protected void renderWidget(GuiGraphics gg, int mx, int my, float partial) {
            boolean sur = isHoveredOrFocused(), dit = id.equals(sujet);
            gg.fill(getX(),getY(),getX()+width,getY()+height, sur ? 0xe01e6a60 : dit ? 0xc0154a4c : 0xa0081f29);
            gg.fill(getX(),getY(),getX()+2,getY()+height, sur ? 0xfff1d58a : dit ? 0xff7efae4 : 0xff4a8f88);
            List<FormattedCharSequence> s = font.split(getMessage(), width-12);
            int n = Math.min(2,s.size());
            for (int i=0;i<n;i++) gg.drawString(font,s.get(i),getX()+7,getY()+(n==1 ? 6 : 1+i*9), sur ? 0xfffff3cc : 0xffe4eef0,false);
        }
    }
    private final class Petit extends Button {
        Petit(int x, int y, int w, Component c, OnPress p) { super(x,y,w,18,c,p,DEFAULT_NARRATION); }
        @Override protected void renderWidget(GuiGraphics gg, int mx, int my, float partial) {
            boolean sur = isHoveredOrFocused();
            gg.fill(getX(),getY(),getX()+width,getY()+height, sur ? 0xe01e6a60 : 0xa0081f29);
            bord(gg,getX(),getY(),getX()+width,getY()+height, sur ? 0xffffe6a6 : 0xff7f683c);
            gg.drawCenteredString(font,getMessage(),getX()+width/2,getY()+5, sur ? 0xfffff3cc : 0xffe4eef0);
        }
    }

    // ------------------------------------------------------------------ the frame

    @Override public void render(GuiGraphics gg, int mx, int my, float partial) {
        renderBackground(gg);
        gg.fillGradient(x,y,x+l,y+h,0xfd0b3039,0xfc03121b);
        bord(gg,x,y,x+l,y+h,0xffd5a856);
        bord(gg,x+2,y+2,x+l-2,y+h-2,0xff3f5f50);
        int px=x+13, ph=w*3/2, py=y+(h-ph)/2;
        bord(gg,px-4,py-4,px+w+4,py+ph+4,0xff31978e);
        bord(gg,px-3,py-3,px+w+3,py+ph+3,0xffd5a856);
        bord(gg,px-2,py-2,px+w+2,py+ph+2,0xffefcf89);
        float t=age+partial;
        gg.blit(GLACE,px,py,w,ph,0,0,64,96,64,96);
        float p=Mth.clamp((t-eveil)/16f,0f,1f);
        int ligne=py+ph-(int)(ph*p*p*(3-2*p));
        gg.enableScissor(px,ligne,px+w,py+ph);
        if (vu == AELTHIR) {
            RenderSystem.enableBlend();
            gg.pose().pushPose();
            gg.pose().translate(px,py,0);
            gg.pose().scale(w/512f,w/512f,1f);
            gg.blit(PORTRAIT,0,0,0,0,512,768,512,768);
            dessinerVisage(gg,t);
            gg.pose().popPose();
            RenderSystem.disableBlend();
        } else if (minecraft.player != null) {
            reflet(gg,px+w/2,py+(int)(ph*.93f),(int)(ph*.42f),mx-(px+w/2f),my-(py+ph*.3f));
        }
        gg.disableScissor();
        gg.pose().pushPose();
        gg.pose().translate(0,0,300);
        if (page == CHOIX) gg.fill(px,py,px+w,py+ph,0x38031b24);
        if (p<1) {
            gg.fill(px,ligne,px+w,ligne+1,0xffc7ffed);
            gg.fillGradient(px,ligne+1,px+w,Math.min(ligne+13,py+ph),0x8763f5e1,0x0038e0de);
        }
        for (int i=1;i<=27;i++) {
            int dx=(37*i+11)%w, dy=Math.floorMod(47*i-(int)(t*(.19f+.08f*(i%4))),ph);
            if (dx>w*.27f && dx<w*.73f && dy<ph*.57f) continue;
            int alpha=(int)(125+92*Math.sin(t*.12+i*4));
            gg.fill(px+dx,py+dy,px+dx+1,py+dy+1,alpha<<24 | 0x9bfff1);
        }
        gg.pose().popPose();
        String k = page == CHOIX ? "menu" : page == REFLET ? "reflet" : "aelthir";
        Component nom = page == REFLET && minecraft.player != null ? minecraft.player.getDisplayName() : t(k+".nom");
        gg.drawString(font,nom,droite,y+13,0xffedd398,false);
        gg.drawString(font,t(k+".role"),droite,y+26,0xff89e4da,false);
        gg.fill(droite,y+40,droite+largeur,y+41,0xff896b41);
        if (page != CHOIX) for (int i=0;i<lignes.size();i++) gg.drawString(font,lignes.get(i),droite,y+50+i*10,0xfff9f0e2,false);
        if (page == REFLET) gg.drawString(font,t("reflet.aide"),droite,y+h-42,0xff89b9b4,false);
        super.render(gg,mx,my,partial);
    }

    /** The player as he stands, turned as in a mirror; his eyes follow the hand while he is not being turned. */
    private void reflet(GuiGraphics gg, int cx, int bas, int taille, float ox, float oy) {
        var e = minecraft.player;
        float b=e.yBodyRot, r=e.getYRot(), xr=e.getXRot(), ho=e.yHeadRotO, he=e.yHeadRot, bo=e.yBodyRotO, xo=e.xRotO;
        float lx=(float)Math.atan(ox/90f), ly=(float)Math.atan(oy/90f);
        boolean libre = page == REFLET && (tour != 0 || penche != 0);
        float corps = 180 + (libre ? tour : -lx*20);
        e.yBodyRot=e.yBodyRotO=corps;
        e.setYRot(corps+(libre ? 0 : -lx*20));
        e.setXRot(libre ? 0 : ly*18); e.xRotO=e.getXRot();
        e.yHeadRot=e.yHeadRotO=e.getYRot();
        Quaternionf pose = new Quaternionf().rotateZ((float)Math.PI), cam = new Quaternionf().rotateX((libre ? penche : ly*12)*Mth.DEG_TO_RAD);
        pose.mul(cam);
        InventoryScreen.renderEntityInInventory(gg,cx,bas,taille,pose,cam,e);
        e.yBodyRot=b; e.setYRot(r); e.setXRot(xr); e.yHeadRotO=ho; e.yHeadRot=he; e.yBodyRotO=bo; e.xRotO=xo;
    }
    private void dessinerVisage(GuiGraphics gg,float t) {
        float f=(t+32.4f)%92.6f;
        int clignement= f<1.1f || (f>2.44f && f<3.66f) ? 0 : f<2.46f ? 1 : -1;
        if (clignement>=0) gg.blit(VISAGE,160,228,0,clignement*64,192,64,256,256);
        if (page != AELTHIR) return;
        float sec=(t-debut)/20f;
        if (sec<0) return;
        String m=parole.getString();
        int i=(int)(sec*22);
        if (i>=m.length() || !Character.isLetter(m.charAt(i))) return;
        int a=BOUCHE[(int)(sec*10)%BOUCHE.length];
        if (a>=0) gg.blit(VISAGE,160,324,0,128+40*a,192,40,256,256);
    }
}
