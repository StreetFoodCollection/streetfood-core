package com.streetfood.core.visual;
/** Client-clock phase, not frame-count accumulation. No persisted/server cooking state. */
public final class RoasterAnimation {
    private double anchor,base;
    private boolean initialized,running;
    public void state(double now,boolean moving){
        if(!Double.isFinite(now))return;
        if(!initialized){anchor=now;initialized=true;running=moving;return;}
        if(moving!=running||now<anchor){base=angle(now);anchor=now;running=moving;}
    }
    public float angle(double now){
        double elapsed=running&&initialized&&Double.isFinite(now)?Math.max(0,now-anchor):0;
        return (float)((base+elapsed*6)%360); // 6 degrees/tick * 20 TPS = 20 RPM.
    }
}
