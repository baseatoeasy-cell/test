package dev.behemothmoon.creature;

/** Persistent phase, high-water mark, and one slot per successfully spawned titan. */
public final class Phases {
    private int phase, requested, summoned;
    public void begin(){ requested=Math.max(1,requested); }
    public void observe(float hp,float max){
        if (requested==0 || max<=0) return;
        requested=Math.max(requested, hp<=max*.4f?3:hp<=max*.6f?2:1);
    }
    public static double bonus(int phase){
        return switch(phase){case 1->.15; case 2->.30; case 3->.40; default->0;};
    }
    public boolean hasJudgment(){return phase>=2;}
    public static boolean sweeping(int tick){return (tick>=29 && tick<=37)||(tick>=49 && tick<=57);}
    public static double height(double fraction){return 3.5532*4*fraction*(1-fraction);}
    public int current(){return phase;}
    public int requested(){return requested;}
    public int count(){return summoned;}
    public boolean pending(){return requested>phase;}
    public boolean advance(){
        if (!pending())return false;
        phase++;
        return true;
    }
    public int flash(){return switch(phase){case 1->109;case 2->35;case 3->49;default->Integer.MAX_VALUE;};}
    public int arrival(){return switch(phase){case 1->122;case 2->49;case 3->61;default->Integer.MAX_VALUE;};}
    public void commit(){
        if (summoned>=phase*2)throw new IllegalStateException("Titan quota");
        summoned++;
    }
    public boolean due(boolean transformed,int tick){
        return summoned<2*(phase-1) || (transformed && summoned<2*phase && tick>=arrival());
    }
    public void restore(int active,int target,int n){
        phase=Math.max(0,Math.min(3,active));
        requested=Math.max(phase,Math.min(3,target));
        summoned=Math.max(0,Math.min(phase*2,n));
    }
}
