package it.stelvio.dpf;
final class Regen {
    // Experimental inference: intermediate progress indicates activity. A missing sample never means completion.
    int last=-1, consecutive=0, confirmed=-1;
    long started=0;
    // Drop tentative transitions only. The transport owner calls gap() on session loss.
    void missedSample(){last=-1;consecutive=0;}
    boolean allowExtras(){return confirmed==0 && last==0 && consecutive>=2;}
    void gap(){last=-1;consecutive=0;confirmed=-1;started=0;}
    String update(double p,long now){
        if(!Double.isFinite(p)||p<0||p>100){missedSample();return "unknown";}
        int next=p>0.1 && p<99.9 ? 1:0;
        consecutive=next==last?consecutive+1:1;last=next;
        if(consecutive<2)return "pending";
        if(confirmed==next)return next==1?"active":"idle";
        int old=confirmed;confirmed=next;
        if(next==1){started=now;return old==0?"start":"detected";}
        if(old==1)return "end";
        return "idle";
    }
}
