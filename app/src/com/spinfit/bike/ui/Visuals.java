package com.spinfit.bike.ui;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import com.spinfit.bike.core.*;
import java.util.*;
public final class Visuals {
 public static final class Icon extends View{
  private final String kind;private final Paint p=new Paint(3);private final int color;
  public Icon(Context c,String k,int color){super(c);kind=k;this.color=color;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
  protected void onDraw(Canvas c){super.onDraw(c);c.save();float s=Math.min(Math.min(getWidth(),getHeight()),Ui.dp(getContext(),24))/24f;c.translate((getWidth()-24*s)/2,(getHeight()-24*s)/2);c.scale(s,s);p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
   Path q=new Path();switch(kind){
   case "home":q.moveTo(3,11);q.lineTo(12,3);q.lineTo(21,11);q.moveTo(5,10);q.lineTo(5,21);q.lineTo(10,21);q.lineTo(10,15);q.lineTo(14,15);q.lineTo(14,21);q.lineTo(19,21);q.lineTo(19,10);break;
   case "courses":q.moveTo(3,19);q.lineTo(21,19);q.moveTo(3,15);q.lineTo(7,15);q.lineTo(7,11);q.lineTo(11,11);q.lineTo(11,14);q.lineTo(15,14);q.lineTo(15,6);q.lineTo(19,6);q.lineTo(19,11);q.lineTo(21,11);break;
   case "chart":q.moveTo(3,19);q.lineTo(3,5);q.moveTo(3,19);q.lineTo(21,19);q.moveTo(7,15);q.lineTo(7,11);q.moveTo(12,15);q.lineTo(12,6);q.moveTo(17,15);q.lineTo(17,9);break;
   case "back":q.moveTo(14,6);q.lineTo(8,12);q.lineTo(14,18);break;
   case "arrow":q.moveTo(5,12);q.lineTo(19,12);q.moveTo(13,6);q.lineTo(19,12);q.lineTo(13,18);break;
   case "settings":c.drawCircle(12,12,4,p);c.drawCircle(12,12,9,p);for(int i=0;i<8;i++){double t=i*Math.PI/4;c.drawLine(12+(float)Math.cos(t)*9,12+(float)Math.sin(t)*9,12+(float)Math.cos(t)*11,12+(float)Math.sin(t)*11,p);}break;
   case "bluetooth":q.moveTo(7,7);q.lineTo(17,17);q.lineTo(12,22);q.lineTo(12,2);q.lineTo(17,7);q.lineTo(7,17);break;
   case "close":q.moveTo(6,6);q.lineTo(18,18);q.moveTo(18,6);q.lineTo(6,18);break;
   case "check":q.moveTo(5,12);q.lineTo(10,17);q.lineTo(20,6);break;
   case "bike":c.drawCircle(6,16,4,p);c.drawCircle(19,16,4,p);q.moveTo(6,16);q.lineTo(10,8);q.lineTo(16,8);q.lineTo(19,16);q.moveTo(6,16);q.lineTo(13,16);q.lineTo(9,6);q.lineTo(6,6);q.moveTo(13,16);q.lineTo(16,8);q.moveTo(15,4);q.lineTo(18,4);q.lineTo(16,8);break;
   default:c.drawCircle(12,12,8,p);
   }c.drawPath(q,p);c.restore();}
 }
 /** Flywheel and cadence ticks on the home panel. */
 public static final class Hero extends View {
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path spoke=new Path();
  private final RectF rim=new RectF();
  private ValueAnimator spinAnimator;
  private float angle, highlight;

  public Hero(Context context){
   super(context);
   setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  }

  public void spin(){
   if(spinAnimator!=null)spinAnimator.cancel();
   highlight=0;
   if(!isAttachedToWindow()||!Ui.motionEnabled()){
    invalidate();
    return;
   }
   float from=angle%360;
   spinAnimator=ValueAnimator.ofFloat(0,1);
   spinAnimator.setDuration(690);
   spinAnimator.setInterpolator(Ui.motionCurve());
   spinAnimator.addUpdateListener(animation->{
    float progress=(float)animation.getAnimatedValue();
    angle=from+110*progress;
    highlight=4*progress*(1-progress);
    invalidate();
   });
   spinAnimator.start();
  }

  @Override protected void onDetachedFromWindow(){
   if(spinAnimator!=null)spinAnimator.cancel();
   highlight=0;
   super.onDetachedFromWindow();
  }

  @Override protected void onDraw(Canvas canvas){
   float radius=Ui.dp(getContext(),110), x=getWidth()-radius*.37f, y=getHeight()*.49f;
   canvas.save();
   canvas.translate(x,y);
   canvas.rotate(-16);
   paint.setStyle(Paint.Style.FILL);
   paint.setColor(0xFF49347B);
   canvas.drawCircle(0,0,radius,paint);
   paint.setColor(0xFF382862);
   canvas.drawCircle(0,0,radius*.79f,paint);
   paint.setStyle(Paint.Style.STROKE);
   paint.setStrokeWidth(Ui.dp(getContext(),2));
   paint.setColor(Ui.VIOLET);
   canvas.drawCircle(0,0,radius*.91f,paint);
   paint.setColor(0xFF7054A2);
   canvas.drawCircle(0,0,radius*.68f,paint);
   for(int i=0;i<40;i++){
    paint.setColor(i%5==0?Ui.VIOLET:0xFF8669BD);
    canvas.drawLine(0,-radius*(i%5==0?1.08f:1.04f),0,-radius*.98f,paint);
    canvas.rotate(9);
   }
   if(highlight>0){
    rim.set(-radius*.91f,-radius*.91f,radius*.91f,radius*.91f);
    paint.setColor(Ui.ACCENT);
    paint.setAlpha(Math.round(190*highlight));
    paint.setStrokeCap(Paint.Cap.ROUND);
    canvas.drawArc(rim,angle-76,58,false,paint);
    paint.setAlpha(255);
    paint.setStrokeCap(Paint.Cap.BUTT);
   }
   canvas.rotate(angle);
   paint.setStyle(Paint.Style.FILL);
   paint.setColor(0xFF856CB7);
   spoke.rewind();
   for(int i=0;i<5;i++){
    spoke.moveTo(-radius*.07f,-radius*.13f);
    spoke.lineTo(-radius*.13f,-radius*.66f);
    spoke.lineTo(radius*.02f,-radius*.69f);
    spoke.lineTo(radius*.13f,-radius*.13f);
    spoke.close();
    canvas.drawPath(spoke,paint);
    spoke.rewind();
    canvas.rotate(72);
   }
   paint.setColor(Ui.ACCENT);
   canvas.drawCircle(0,0,radius*.19f,paint);
   paint.setColor(Ui.HERO);
   canvas.drawCircle(0,0,radius*.09f,paint);
   canvas.restore();
  }
 }

 /** Duration-proportional course profile shared by previews and the live ride. */
 public static final class Profile extends View {
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  private final TrainingProgram program;
  private final int duration;
  private final boolean live;
  private int stage=-1,previousStage=-1,elapsed;
  private float cursor, preview=1f, handoff=1f;
  private ValueAnimator sweep, effect;

  public Profile(Context context,TrainingProgram program){this(context,program,false);}
  public Profile(Context context,TrainingProgram program,boolean live){
   super(context);
   this.program=program;
   this.live=live;
   duration=Math.max(1,program.totalSeconds());
   setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  }

  public void revealBars(){
   if(live)return;
   if(effect!=null)effect.cancel();
   if(!isAttachedToWindow()||!Ui.motionEnabled()){
    preview=1f;
    invalidate();
    return;
   }
   preview=0f;
   effect=ValueAnimator.ofFloat(0,1);
   effect.setDuration(400);
   effect.setInterpolator(Ui.motionCurve());
   effect.addUpdateListener(a->{preview=(float)a.getAnimatedValue();invalidate();});
   effect.start();
  }

  public void position(int stage,int seconds,boolean animate){
   animate=animate&&Ui.motionEnabled();
   if(!animate)finishHandoff();
   if(this.stage==stage&&elapsed==seconds){
    if(!animate&&sweep!=null&&sweep.isRunning()){sweep.cancel();cursor=seconds;invalidate();}
    return;
   }
   boolean sameStage=this.stage==stage;
   if(!sameStage&&this.stage>=0&&animate){
    startHandoff(this.stage);
   }
   this.stage=stage;
   elapsed=seconds;
   if(sweep!=null)sweep.cancel();
   if(animate&&sameStage&&seconds>cursor&&seconds-cursor<=3){
    sweep=ValueAnimator.ofFloat(cursor,seconds);
    sweep.setDuration(420);
    sweep.setInterpolator(Ui.motionCurve());
    sweep.addUpdateListener(a->{cursor=(float)a.getAnimatedValue();invalidate();});
    sweep.start();
   }else{
    cursor=seconds;
    invalidate();
   }
  }

  private void startHandoff(int oldStage){
   if(effect!=null)effect.cancel();
   previousStage=oldStage;
   handoff=0f;
   effect=ValueAnimator.ofFloat(0,1);
   effect.setDuration(340);
   effect.setInterpolator(Ui.motionCurve());
   effect.addUpdateListener(a->{handoff=(float)a.getAnimatedValue();invalidate();});
   effect.start();
  }

  private void finishHandoff(){
   if(handoff>=1f)return;
   if(effect!=null)effect.cancel();
   handoff=1f;
   invalidate();
  }

  @Override protected void onDetachedFromWindow(){
   if(sweep!=null)sweep.cancel();
   if(effect!=null)effect.cancel();
   cursor=elapsed;
   preview=handoff=1;
   super.onDetachedFromWindow();
  }

  @Override protected void onDraw(Canvas canvas){
   float width=getWidth();
   float height=getHeight();
   float inset=live?Ui.dp(getContext(),4):0;
   float track=width-inset*2;
   float baseline=height-(live?Ui.dp(getContext(),5):0);
   float radius=Ui.dp(getContext(),3);
   int before=0;
   for(int i=0;i<program.segments.length;i++){
    Segment segment=program.segments[i];
    float start=inset+track*before/duration;
    before+=segment.durationSec;
    float end=inset+track*before/duration;
    float gap=Math.min(Ui.dp(getContext(),2),(end-start)*.18f);
    float block=baseline*(.26f+Math.min(120,segment.targetPowerPct)/170f);
    int color=Ui.zoneColor(segment.zone);
    if(live){
     if(i==stage){
      color=Ui.mix(Ui.TRACK_NEXT,color,.45f+.55f*handoff);
      block*=.83f+.17f*handoff;
     }else if(i==previousStage&&handoff<1f){
      color=Ui.mix(color,Ui.TRACK_PAST,handoff);
     }else{
      color=i<stage?Ui.TRACK_PAST:Ui.TRACK_NEXT;
     }
    }else if(preview<1f){
     float delay=.46f*i/Math.max(1,program.segments.length-1);
     float growth=Math.max(0f,Math.min(1f,(preview-delay)/.54f));
     block*=.24f+.76f*growth;
    }
    paint.setColor(color);
    canvas.drawRoundRect(start+gap,baseline-block,end-gap,baseline,radius,radius,paint);
   }
   if(live){
    float x=inset+track*cursor/duration;
    if(handoff<1f){
     paint.setColor(Ui.TEXT);
     paint.setAlpha(Math.round(76*(1-handoff)));
     canvas.drawCircle(x,height-Ui.dp(getContext(),3),Ui.dp(getContext(),3+5*(1-handoff)),paint);
    }
    paint.setColor(Ui.TEXT);
    paint.setStrokeWidth(Ui.dp(getContext(),2));
    canvas.drawLine(x,0,x,height-Ui.dp(getContext(),3),paint);
    canvas.drawCircle(x,height-Ui.dp(getContext(),3),Ui.dp(getContext(),3),paint);
   }
  }
 }
 public static final class Chart extends View {
    private final Paint paint=new Paint(3);private List<float[]> points=new ArrayList<>();private int color=Ui.ACCENT,selected=-1;
    private String unit="W";private float downX,downY;
    public Chart(Context c){super(c);setFocusable(true);setClickable(true);}
    public void data(List<float[]> values,int color,String unit){this.points=values;this.color=color;this.unit=unit;selected=-1;setContentDescription(unit+"训练曲线，可横向滑动查看数据，缺失数据处留空");invalidate();}
    private float scaleMax(float max){float floor=unit.equals("km")?.1f:unit.equals("km/h")?5:50;float wanted=Math.max(floor,max*1.08f);float step=(float)Math.pow(10,Math.floor(Math.log10(wanted)));for(float m:new float[]{1,2,2.5f,5,10})if(step*m>=wanted)return step*m;return wanted;}
    private String format(float value){return String.format(Locale.US,unit.equals("km")?"%.2f":unit.equals("km/h")?"%.1f":"%.0f",value);}
    private float end(){return points.isEmpty()?1:Math.max(1,points.get(points.size()-1)[0]);}
    @Override protected void onDraw(Canvas canvas){
        float d=getResources().getDisplayMetrics().density,l=40*d,r=getWidth()-8*d,t=40*d,b=getHeight()-28*d,max=0;boolean any=false;
        for(float[] value:points)if(value[1]>=0){max=Math.max(max,value[1]);any=true;}max=scaleMax(max);float end=end();
        paint.setTypeface(Typeface.create("sans-serif",0));paint.setTextSize(10*d);paint.setStrokeWidth(d);paint.setStyle(Paint.Style.FILL);
        for(int i=0;i<3;i++){float y=t+(b-t)*i/2;paint.setColor(Ui.DIV);canvas.drawLine(l,y,r,y,paint);paint.setColor(Ui.DIM);String label=unit.equals("km")?String.format(Locale.US,"%.2f",max*(2-i)/2):Ui.val(max*(2-i)/2,0);canvas.drawText(label,0,y+3*d,paint);}
        Path line=new Path();boolean started=false;
        for(float[] value:points){if(value[1]<0){started=false;continue;}float x=l+(r-l)*value[0]/end,y=b-(b-t)*value[1]/max;if(!started)line.moveTo(x,y);else line.lineTo(x,y);started=true;}
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2*d);paint.setColor(color);canvas.drawPath(line,paint);paint.setStyle(Paint.Style.FILL);
        if(points.size()==1&&points.get(0)[1]>=0)canvas.drawCircle(l,b-(b-t)*points.get(0)[1]/max,3*d,paint);
        paint.setColor(Ui.DIM);paint.setTextSize(10*d);canvas.drawText("0:00",l,getHeight()-4*d,paint);String label=Ui.time((int)end);canvas.drawText(label,r-paint.measureText(label),getHeight()-4*d,paint);
        if(!any){paint.setTextSize(13*d);String empty="暂无"+unit+"数据";canvas.drawText(empty,l+(r-l-paint.measureText(empty))/2,t+(b-t)/2,paint);}
        if(selected>=0&&selected<points.size()){
            float[] value=points.get(selected);float x=l+(r-l)*value[0]/end;paint.setColor(Ui.DIM);paint.setStrokeWidth(d);canvas.drawLine(x,t,x,b,paint);
            String text=Ui.time((int)value[0])+"  ·  "+(value[1]>=0?format(value[1])+" "+unit:"无数据");paint.setTextSize(12*d);paint.setColor(Ui.TEXT);canvas.drawText(text,l,18*d,paint);
            if(value[1]>=0){paint.setColor(color);canvas.drawCircle(x,b-(b-t)*value[1]/max,4*d,paint);}
        }else{paint.setColor(Ui.DIM);paint.setTextSize(11*d);canvas.drawText(unit,l,18*d,paint);}
    }
    private void choose(float x){float d=getResources().getDisplayMetrics().density,l=40*d,r=getWidth()-8*d;float seconds=Math.max(0,Math.min(1,(x-l)/Math.max(1,r-l)))*end();int index=-1;float best=Float.MAX_VALUE;for(int i=0;i<points.size();i++){float delta=Math.abs(points.get(i)[0]-seconds);if(delta<best){best=delta;index=i;}}selected=index;invalidate();}
    @Override public boolean onTouchEvent(android.view.MotionEvent e){
        if(points.isEmpty())return super.onTouchEvent(e);
        if(e.getAction()==android.view.MotionEvent.ACTION_DOWN){downX=e.getX();downY=e.getY();choose(e.getX());return true;}
        if(e.getAction()==android.view.MotionEvent.ACTION_MOVE){if(Math.abs(e.getX()-downX)>Math.abs(e.getY()-downY)&&Math.abs(e.getX()-downX)>Ui.dp(getContext(),8))getParent().requestDisallowInterceptTouchEvent(true);choose(e.getX());return true;}
        if(e.getAction()==android.view.MotionEvent.ACTION_UP){choose(e.getX());getParent().requestDisallowInterceptTouchEvent(false);performClick();return true;}
        if(e.getAction()==android.view.MotionEvent.ACTION_CANCEL){getParent().requestDisallowInterceptTouchEvent(false);return true;}return true;
    }
    @Override public boolean onKeyDown(int keyCode,android.view.KeyEvent event){
        if(keyCode==android.view.KeyEvent.KEYCODE_DPAD_LEFT&&moveSelection(-1))return true;
        if(keyCode==android.view.KeyEvent.KEYCODE_DPAD_RIGHT&&moveSelection(1))return true;
        return super.onKeyDown(keyCode,event);
    }
    private boolean moveSelection(int direction){
        if(points.isEmpty())return false;
        selected=selected<0?(direction>0?0:points.size()-1):Math.max(0,Math.min(points.size()-1,selected+direction));
        float[] point=points.get(selected);
        announceForAccessibility(Ui.time((int)point[0])+"，"+(point[1]>=0?format(point[1])+" "+unit:"无数据"));
        invalidate();
        return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
 }
}
