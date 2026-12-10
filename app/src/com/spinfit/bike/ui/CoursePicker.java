package com.spinfit.bike.ui;

import android.app.*;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import com.spinfit.bike.core.*;
import java.util.*;
import java.util.function.IntConsumer;

/** A native course sheet: one choice, visible training profiles and a fixed next action. */
public final class CoursePicker extends Dialog {
    private final Activity activity;
    private final List<TrainingProgram> courses;
    private final IntConsumer onSelect,onConfirm;
    private final List<LinearLayout> cards=new ArrayList<>();
    private final List<View> checks=new ArrayList<>();
    private final List<Visuals.Profile> profiles=new ArrayList<>();
    private TextView summary,mode;
    private LinearLayout information;
    private int selected;private boolean wide;

    public CoursePicker(Activity activity,List<TrainingProgram> courses,int selected,IntConsumer onSelect,IntConsumer onConfirm){
        super(activity);this.activity=activity;this.courses=courses;this.selected=selected;this.onSelect=onSelect;this.onConfirm=onConfirm;
        requestWindowFeature(Window.FEATURE_NO_TITLE);setCanceledOnTouchOutside(true);
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        android.content.res.Configuration config=activity.getResources().getConfiguration();wide=config.screenWidthDp>=600&&config.screenWidthDp>config.screenHeightDp;
        LinearLayout sheet=Ui.col(activity);
        GradientDrawable background=new GradientDrawable();background.setColor(Ui.BG);
        float radius=Ui.dp(activity,28);background.setCornerRadii(new float[]{radius,radius,radius,radius,0,0,0,0});sheet.setBackground(background);sheet.setClipToOutline(true);
        if(Build.VERSION.SDK_INT>=28)sheet.setAccessibilityPaneTitle("选择骑行课程");
        LinearLayout header=Ui.row(activity);header.setPadding(Ui.dp(activity,20),Ui.dp(activity,wide?8:16),Ui.dp(activity,16),Ui.dp(activity,wide?8:16));
        TextView title=Ui.tv(activity,"选择课程",24,Ui.TEXT,true);if(Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);Ui.weight(header,title);
        header.addView(Ui.iconButton(activity,"close","关闭课程选择",this::dismiss),new LinearLayout.LayoutParams(Ui.dp(activity,48),Ui.dp(activity,48)));sheet.addView(header);

        LinearLayout content=Ui.col(activity);content.setPadding(Ui.dp(activity,20),0,Ui.dp(activity,20),Ui.dp(activity,20));
        Ui.add(activity,content,card(0,true),10);
        int index=1;
        boolean columns=config.screenWidthDp>=520&&config.fontScale<=1.25f;
        while(index<courses.size()){
            TrainingProgram.Category group=courses.get(index).category;
            TextView section=Ui.tv(activity,group.label,15,ProgramsActivity.accent(group),true);
            section.setPadding(0,Ui.dp(activity,12),0,Ui.dp(activity,10));
            if(Build.VERSION.SDK_INT>=28)section.setAccessibilityHeading(true);
            content.addView(section);
            while(index<courses.size()&&courses.get(index).category==group){
                LinearLayout row=Ui.row(activity);
                row.setGravity(Gravity.TOP);
                row.addView(card(index++,false),new LinearLayout.LayoutParams(0,-1,1));
                if(columns){
                    LinearLayout.LayoutParams right=new LinearLayout.LayoutParams(0,-1,1);
                    right.leftMargin=Ui.dp(activity,10);
                    if(index<courses.size()&&courses.get(index).category==group)row.addView(card(index++,false),right);
                    else row.addView(new View(activity),right);
                }
                Ui.add(activity,content,row,10);
            }
        }
        ScrollView scroll=new ScrollView(activity);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(false);scroll.setFillViewport(false);scroll.addView(content,new ScrollView.LayoutParams(-1,-2));sheet.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        sheet.addView(Ui.divider(activity),new LinearLayout.LayoutParams(-1,Ui.dp(activity,1)));
        LinearLayout footer=wide?Ui.row(activity):Ui.col(activity);footer.setPadding(Ui.dp(activity,20),Ui.dp(activity,12),Ui.dp(activity,20),Ui.dp(activity,16));
        information=Ui.col(activity);summary=Ui.tv(activity,"",14,Ui.TEXT,true);information.addView(summary);Ui.gap(activity,information,4);
        mode=Ui.tv(activity,"",12,Ui.DIM,false);information.addView(mode);
        if(wide)Ui.weight(footer,information);else{footer.addView(information);Ui.gap(activity,footer,12);}
        Button next=Ui.primary(activity,"查看课程");next.setOnClickListener(v->{int choice=selected;dismiss();onConfirm.accept(choice);});
        LinearLayout.LayoutParams action=new LinearLayout.LayoutParams(wide?Ui.dp(activity,184):-1,-2);if(wide)action.leftMargin=Ui.dp(activity,16);footer.addView(next,action);sheet.addView(footer);
        setContentView(sheet);select(selected,false);
        if(selected>0)sheet.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener(){
            @Override public void onGlobalLayout(){View card=cards.get(selected);if(card.getWidth()==0)return;sheet.getViewTreeObserver().removeOnGlobalLayoutListener(this);card.requestRectangleOnScreen(new android.graphics.Rect(0,0,card.getWidth(),card.getHeight()),true);}
        });
        Window w=getWindow();if(w!=null){w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);WindowManager.LayoutParams p=w.getAttributes();p.gravity=Gravity.BOTTOM;p.dimAmount=.6f;w.setAttributes(p);w.setWindowAnimations(Ui.motionEnabled()?com.spinfit.bike.R.style.CourseSheetMotion:0);w.setNavigationBarColor(Ui.BG);w.getDecorView().setSystemUiVisibility(0);}
    }
    @Override protected void onStart(){
        super.onStart();Window w=getWindow();if(w==null)return;
        android.util.DisplayMetrics display=activity.getResources().getDisplayMetrics();
        int available=Ui.dp(activity,activity.getResources().getConfiguration().screenHeightDp);
        w.setLayout(Math.min(display.widthPixels,Ui.dp(activity,680)),Math.round(available*.94f));
    }
    private LinearLayout card(int index,boolean free){
        TrainingProgram program=courses.get(index);LinearLayout card=Ui.col(activity);int pad=Ui.dp(activity,16);card.setPadding(pad,pad,pad,pad);card.setTag(program.id);
        LinearLayout heading=Ui.row(activity);heading.setGravity(Gravity.TOP);
        if(free){Visuals.Icon bike=new Visuals.Icon(activity,"bike",Ui.ACCENT);Ui.surface(bike,Ui.CARD2,16);LinearLayout.LayoutParams icon=new LinearLayout.LayoutParams(Ui.dp(activity,48),Ui.dp(activity,48));icon.rightMargin=Ui.dp(activity,12);heading.addView(bike,icon);}
        LinearLayout names=Ui.col(activity);TextView name=Ui.tv(activity,program.name,free?19:16,Ui.TEXT,true);
        names.addView(name);
        if(free){Ui.gap(activity,names,8);names.addView(Ui.tv(activity,"不限时 · 手动调阻",12,Ui.DIM,false));}
        Ui.weight(heading,names);
        Visuals.Icon check=new Visuals.Icon(activity,"check",Ui.INK);Ui.surface(check,Ui.ACCENT,12);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(Ui.dp(activity,24),Ui.dp(activity,24));cp.leftMargin=Ui.dp(activity,4);heading.addView(check,cp);checks.add(check);card.addView(heading);
        Visuals.Profile profile=null;
        if(!free){
            Ui.gap(activity,card,6);card.addView(Ui.tv(activity,program.totalSeconds()/60+" 分钟 · "+ProgramLibrary.effort(program)+" · "+program.segments.length+" 段",13,ProgramsActivity.accent(program.category),true));
            Ui.gap(activity,card,12);profile=new Visuals.Profile(activity,program);profile.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);card.addView(profile,new LinearLayout.LayoutParams(-1,Ui.dp(activity,28)));
        }
        profiles.add(profile);
        for(int i=0;i<card.getChildCount();i++)card.getChildAt(i).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        card.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        card.setAccessibilityDelegate(new View.AccessibilityDelegate(){@Override public void onInitializeAccessibilityNodeInfo(View host,AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(host,info);info.setClassName(RadioButton.class.getName());info.setCheckable(true);info.setChecked(host.isSelected());}});
        card.setOnClickListener(v->select(index,true));cards.add(card);return card;
    }
    private void select(int index,boolean notify){
        int previous=selected;
        if(notify&&index==previous)return;
        selected=index;
        if(notify){
            updateCard(previous);
            updateCard(index);
        }else{
            for(int i=0;i<cards.size();i++)updateCard(i);
        }
        TrainingProgram course=courses.get(index);
        summary.setText("已选 · "+course.name);
        mode.setText(course.freeRide?"不限时 · 保留当前阻力":course.totalSeconds()/60+" 分钟 · "
                +(course.resistanceMode()==TrainingProgram.ResistanceMode.FIXED?"开始时设定固定阻力":"自动分段调阻"));
        if(notify){
            onSelect.accept(index);
            Ui.pop(checks.get(index),.7f,270);
            Ui.reveal(information,5,210);
            Visuals.Profile profile=profiles.get(index);
            if(profile!=null)profile.revealBars();
        }
    }

    private void updateCard(int index){
        boolean active=index==selected;
        LinearLayout card=cards.get(index);
        TrainingProgram course=courses.get(index);
        GradientDrawable fill=new GradientDrawable();
        fill.setColor(active?Color.argb(28,Color.red(Ui.ACCENT),Color.green(Ui.ACCENT),Color.blue(Ui.ACCENT)):Ui.CARD);
        fill.setCornerRadius(Ui.dp(activity,20));
        fill.setStroke(Ui.dp(activity,active?2:1),active?Ui.ACCENT:Ui.DIV);
        card.setBackground(new RippleDrawable(ColorStateList.valueOf(0x25FFFFFF),fill,null));
        card.setClickable(true);
        card.setFocusable(true);
        card.setSelected(active);
        checks.get(index).setVisibility(active?View.VISIBLE:View.INVISIBLE);
        card.setContentDescription(course.name+"，"+(course.freeRide?"不限时":course.totalSeconds()/60+"分钟，"
                +ProgramLibrary.effort(course))+"，"+course.resistanceModeLabel()+(active?"，已选择":""));
    }
}
