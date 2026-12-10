package com.spinfit.bike.ui;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.StateListAnimator;
import android.animation.ValueAnimator;
import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Build;
import android.view.*;
import android.view.animation.PathInterpolator;
import android.widget.*;

/** Shared surfaces, controls, typography and motion for the native screens. */
public final class Ui {
 public static final int BG=0xFF151320,CARD=0xFF221E30,CARD2=0xFF332C46,
     TEXT=0xFFFCF6FF,DIM=0xFFCBC1D7,DIV=0xFF49405B,INK=0xFF20172C,
     ACCENT=0xFFFFD375,VIOLET=0xFFC9B8FF,BLUE=0xFF91E2EF,PINK=0xFFFF9C9F,WARN=0xFFFFC583,
     HERO=0xFF312357,TRACK_PAST=0xFF554773,TRACK_NEXT=0xFF817398;
 private static final PathInterpolator EMPHASIZED=new PathInterpolator(.2f,0,0,1);
 private static final PathInterpolator SETTLE=new PathInterpolator(.18f,.75f,.27f,1.16f);
 private Ui(){}
 public static int dp(Context a,float v){return Math.round(v*a.getResources().getDisplayMetrics().density);}
 public static void window(Activity a){
  Window window=a.getWindow();
  window.getDecorView().setSystemUiVisibility(0);
  window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  if(Build.VERSION.SDK_INT>=30){
   window.setDecorFitsSystemWindows(false);
   WindowManager.LayoutParams attributes=window.getAttributes();
   attributes.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
   window.setAttributes(attributes);
   window.setStatusBarColor(Color.TRANSPARENT);
   window.setNavigationBarColor(Color.TRANSPARENT);
  }else{
   window.setStatusBarColor(BG);
   window.setNavigationBarColor(BG);
  }
 }
 public static void surface(View v,int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(v.getContext(),radius));v.setBackground(g);}
 public static void touch(View v,int fill,int radius){GradientDrawable bg=new GradientDrawable();bg.setColor(fill);bg.setCornerRadius(dp(v.getContext(),radius));int ink=Color.luminance(fill)>.48f?INK:TEXT;
  ColorStateList states=new ColorStateList(new int[][]{{android.R.attr.state_focused},{}},new int[]{(ink&0xFFFFFF)|0x58000000,(ink&0xFFFFFF)|0x2F000000});
  v.setBackground(new RippleDrawable(states,bg,null));v.setClickable(true);v.setFocusable(true);}
 public static TextView tv(Activity a,String text,float size,int color,boolean bold){TextView t=new TextView(a);t.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));t.setText(text);t.setTextSize(size);t.setTextColor(color);t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",0));t.setIncludeFontPadding(false);t.setLineSpacing(dp(a,3),1.08f);return t;}
 public static TextView number(Activity a,String text,float size,int color){TextView t=tv(a,text,size,color,true);t.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));t.setLetterSpacing(-.025f);t.setFontFeatureSettings("tnum");return t;}
 public static TextView timer(Activity a,String value,int size,int color){
  TextView text=number(a,value,size,color);
  text.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
  text.setFontFeatureSettings("tnum, lnum");
  return text;
 }
 public static TextView sub(Activity a,String s){return tv(a,s,14,DIM,false);}
 public static TextView title(Activity a,String s){TextView t=number(a,s,32,TEXT);t.setPadding(0,dp(a,6),0,dp(a,8));return t;}
 public static TextView pill(Activity a,String s,int c){TextView t=tv(a,s,11,c,true);t.setPadding(dp(a,10),dp(a,6),dp(a,10),dp(a,6));surface(t,Color.argb(24,Color.red(c),Color.green(c),Color.blue(c)),20);return t;}
 public static Button button(Activity a,String s,int bg,int fg){Button b=new Button(a);b.setText(s);b.setTextSize(15);b.setTextColor(fg);b.setTypeface(Typeface.create("sans-serif-medium",0));b.setAllCaps(false);b.setMinHeight(dp(a,52));b.setMinimumHeight(dp(a,52));b.setPadding(dp(a,16),dp(a,12),dp(a,16),dp(a,12));b.setStateListAnimator(null);touch(b,bg,bg==ACCENT?28:18);return b;}
 public static Button primary(Activity a,String text){
  Button button=button(a,text,ACCENT,INK);
  if(!motionEnabled())return button;
  StateListAnimator press=new StateListAnimator();
  press.addState(new int[]{android.R.attr.state_pressed,android.R.attr.state_enabled},
      scale(button,.973f,85,EMPHASIZED));
  press.addState(new int[0],scale(button,1,230,SETTLE));
  button.setStateListAnimator(press);
  return button;
 }
 private static AnimatorSet scale(View view,float value,int duration,PathInterpolator curve){
  AnimatorSet animator=new AnimatorSet();
  animator.playTogether(ObjectAnimator.ofFloat(view,View.SCALE_X,value),
      ObjectAnimator.ofFloat(view,View.SCALE_Y,value));
  animator.setDuration(duration);
  animator.setInterpolator(curve);
  return animator;
 }
 public static Button circleButton(Activity a,String label,int bg,int fg){
  Button button=button(a,label,bg,fg);
  button.setGravity(Gravity.CENTER);button.setPadding(0,0,0,0);button.setTextSize(24);
  touch(button,bg,26);
  return button;
 }
 public static LinearLayout col(Activity a){LinearLayout l=new LinearLayout(a);l.setOrientation(1);return l;}
 public static LinearLayout row(Activity a){LinearLayout l=new LinearLayout(a);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 public static LinearLayout card(Activity a){LinearLayout l=col(a);surface(l,CARD,22);int p=dp(a,20);l.setPadding(p,p,p,p);return l;}
 public static int gutter(Activity a){return a.getResources().getConfiguration().screenWidthDp>=600?28:20;}
 public static boolean wide(Activity a){return a.getResources().getConfiguration().screenWidthDp>=600;}
 public static LinearLayout root(Activity a){LinearLayout l=col(a);int p=dp(a,gutter(a));l.setPadding(p,dp(a,12),p,dp(a,24));return l;}
 public static ScrollView scroll(Activity a,LinearLayout l){ScrollView s=new ScrollView(a);s.setFillViewport(true);s.setClipToPadding(false);s.setVerticalScrollBarEnabled(false);s.setBackgroundColor(BG);s.addView(l,new ScrollView.LayoutParams(-1,-2));return s;}
 public static void gap(Activity a,LinearLayout l,int n){l.addView(new View(a),new LinearLayout.LayoutParams(1,dp(a,n)));}
 public static void add(Activity a,LinearLayout l,View v,int bottom){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(a,bottom);l.addView(v,p);}
 public static void weight(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
 public static View divider(Activity a){View v=new View(a);v.setBackgroundColor(DIV);return v;}
 public static LinearLayout topBar(Activity a,String s,Runnable back){LinearLayout l=row(a);l.setPadding(0,0,0,dp(a,20));View b=iconButton(a,"back","返回",back);l.addView(b,new LinearLayout.LayoutParams(dp(a,48),dp(a,48)));TextView t=tv(a,s,17,TEXT,true);t.setGravity(Gravity.CENTER);weight(l,t);l.addView(new View(a),new LinearLayout.LayoutParams(dp(a,48),1));return l;}
 public static View iconButton(Activity a,String kind,String desc,Runnable action){Visuals.Icon v=new Visuals.Icon(a,kind,TEXT);touch(v,CARD,24);v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);v.setContentDescription(desc);v.setOnClickListener(w->action.run());return v;}
 public static LinearLayout section(Activity a,String title,String action,Runnable r){LinearLayout l=row(a);l.setPadding(0,dp(a,24),0,dp(a,14));weight(l,tv(a,title,18,TEXT,true));if(r!=null){Button t=button(a,action,BG,DIM);t.setTextSize(12);t.setPadding(dp(a,12),0,0,0);l.addView(t);}return l;}
 public static LinearLayout metric(Activity a,String label,String value,String unit){LinearLayout l=col(a);l.addView(sub(a,label));gap(a,l,8);LinearLayout r=row(a);r.addView(number(a,value,27,TEXT));if(!unit.isEmpty())r.addView(tv(a,"  "+unit,11,DIM,false));l.addView(r);return l;}
 public static View nav(Activity a,int selected,java.util.function.IntConsumer choose){
  return nav(a,selected,false,choose);
 }
 public static View nav(Activity a,int selected,boolean animate,java.util.function.IntConsumer choose){
  LinearLayout shell=col(a);shell.setBackgroundColor(BG);
  shell.addView(divider(a),new LinearLayout.LayoutParams(-1,dp(a,1)));
  LinearLayout row=row(a);
  String[] labels={"骑行","课程","记录"},icons={"bike","courses","chart"};
  for(int i=0;i<labels.length;i++){
   final int index=i;
   boolean active=i==selected;
   LinearLayout item=col(a);
   item.setGravity(Gravity.CENTER);
   item.setPadding(0,dp(a,8),0,dp(a,8));
   item.setMinimumHeight(dp(a,64));
   Visuals.Icon icon=new Visuals.Icon(a,icons[i],active?INK:DIM);
   if(active){
    surface(icon,VIOLET,18);
    if(animate)pop(icon,.82f,260);
   }
   item.addView(icon,new LinearLayout.LayoutParams(dp(a,56),dp(a,30)));
   gap(a,item,4);
   item.addView(tv(a,labels[i],12,active?TEXT:DIM,active));
   touch(item,BG,16);
   item.setSelected(active);
   item.setContentDescription(labels[i]);
   item.setOnClickListener(v->{if(index!=selected)choose.accept(index);});
   weight(row,item);
  }
  shell.addView(row);
  return shell;
 }
 public static void screen(Activity a,LinearLayout content,View footer){
  window(a);
  LinearLayout frame=col(a);
  frame.setBackgroundColor(BG);
  if(Build.VERSION.SDK_INT>=30)frame.setOnApplyWindowInsetsListener((view,insets)->{
   android.graphics.Insets system=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   int bottom=Math.max(system.bottom,insets.getInsets(WindowInsets.Type.ime()).bottom);
   view.setPadding(system.left,system.top,system.right,bottom);
   return insets;
  });
  frame.addView(scroll(a,content),new LinearLayout.LayoutParams(-1,0,1));
  if(footer!=null)frame.addView(footer,new LinearLayout.LayoutParams(-1,-2));
  a.setContentView(frame);
  frame.requestApplyInsets();
 }
 public static boolean motionEnabled(){return ValueAnimator.areAnimatorsEnabled();}
 public static PathInterpolator motionCurve(){return EMPHASIZED;}
 public static void reveal(View view,int distance,int duration){
  view.animate().cancel();
  if(!motionEnabled()){view.setAlpha(1);view.setTranslationY(0);return;}
  view.setAlpha(.65f);
  view.setTranslationY(dp(view.getContext(),distance));
  view.animate().alpha(1).translationY(0).setDuration(duration).setInterpolator(EMPHASIZED).start();
 }
 public static void pop(View view,float startScale,int duration){
  view.animate().cancel();
  if(!motionEnabled()){
   view.setScaleX(1);
   view.setScaleY(1);
   return;
  }
  view.setScaleX(startScale);
  view.setScaleY(startScale);
  view.animate().scaleX(1).scaleY(1).setDuration(duration).setInterpolator(SETTLE).start();
 }
 public static int mix(int start,int end,float fraction){
  return Color.rgb(Math.round(Color.red(start)+(Color.red(end)-Color.red(start))*fraction),
      Math.round(Color.green(start)+(Color.green(end)-Color.green(start))*fraction),
      Math.round(Color.blue(start)+(Color.blue(end)-Color.blue(start))*fraction));
 }
 public static int zoneColor(int zone){return zone<=1?BLUE:zone==2?VIOLET:zone==3?ACCENT:PINK;}
 public static void dialog(Activity a,String title,String message){new AlertDialog.Builder(a).setTitle(title).setMessage(message).setPositiveButton("知道了",null).show();}
 public static String time(int seconds){return String.format(java.util.Locale.US,"%02d:%02d",Math.max(0,seconds)/60,Math.max(0,seconds)%60);}
 public static String val(float f,int digits){return f<0?"—":String.format(java.util.Locale.US,"%."+digits+"f",f);}
 public static void goTab(Activity a,int tab){Intent i=new Intent(a,MainActivity.class);i.putExtra("tab",tab);i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);a.startActivity(i);if(!(a instanceof MainActivity))a.finish();}
}
