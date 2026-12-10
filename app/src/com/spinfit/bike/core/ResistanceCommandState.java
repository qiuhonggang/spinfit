package com.spinfit.bike.core;

/** A control-point ACK is distinct from measured resistance reaching the target. */
public final class ResistanceCommandState {
    private float target=Float.NaN,actual=Float.NaN;
    private int attempts;
    private long requestedAt,writtenAt=-1;
    private boolean acknowledged,verified,retryable,overridden;
    private String failure="";
    public boolean hasTarget(){return Float.isFinite(target);}
    public boolean verified(){return verified;}
    public boolean overridden(){return overridden;}
    public void clear(){target=Float.NaN;attempts=0;writtenAt=-1;acknowledged=verified=retryable=overridden=false;failure="";}
    public void request(float level,long now){if(level!=target)attempts=0;target=level;attempts++;requestedAt=now;writtenAt=-1;acknowledged=verified=retryable=overridden=false;failure="";}
    public void written(float level,long now){if(level==target)writtenAt=now;}
    public void response(float level,boolean ok,String why){if(level!=target)return;if(ok)acknowledged=true;else fail(level,why,false);}
    public void fail(float level,String why,boolean retry){if(level!=target)return;failure=why;retryable=retry;verified=false;}
    public void measured(float level,long now){
        actual=level;
        if(!hasTarget())return;
        if(verified&&level!=target){overridden=true;verified=false;return;}
        if(writtenAt>=0&&now>=writtenAt&&level==target&&!overridden&&(failure.isEmpty()||retryable)){verified=true;failure="";retryable=false;}
    }
    private void expire(long now){if(hasTarget()&&!verified&&!overridden&&failure.isEmpty()&&now-(writtenAt>=0?writtenAt:requestedAt)>=(writtenAt>=0?8000:15000))fail(target,"未确认实际阻力到达目标",true);}
    public boolean shouldRetry(float level,long now){expire(now);return level==target&&!overridden&&retryable&&attempts<2&&actual!=target;}
    public String message(long now){
        expire(now);
        if(!hasTarget())return "尚未设置阻力";
        String level=ResistanceScale.format(target);
        if(overridden)return "检测到单车旋钮调节，已切换为手动";
        if(!failure.isEmpty())return failure+"（目标 "+level+"，实际 "+(Float.isFinite(actual)?ResistanceScale.format(actual):"—")+"）";
        if(verified)return "实测阻力已到 "+level;
        if(acknowledged)return "指令已接收，等待实测阻力到 "+level;
        if(writtenAt>=0)return "目标 "+level+" 已发送，等待单车响应";
        return "目标 "+level+" 正在等待控制通道";
    }
}
