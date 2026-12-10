package com.spinfit.bike.tests;

import android.animation.ValueAnimator;
import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import com.spinfit.bike.app.*;
import com.spinfit.bike.core.*;
import com.spinfit.bike.ui.*;
import java.io.*;
import java.lang.reflect.*;

/** Opt-in UI acceptance. Only isolated demo settings/records are used; system settings are restored. */
public final class UiChecks extends Instrumentation {
    private int checks;private BikeSession owner;private WorkoutStore store;private Activity activity;
    private final Bundle result=new Bundle();
    private static final String PREF="spinfit_ui_checks",DB="spinfit_ui_checks.db";
    private String font,rotation,accelerometer,rotationMode,fixedRotation,size,windowAnim,transitionAnim,durationAnim;
    private void check(boolean condition,String message){if(!condition)throw new AssertionError(message);checks++;}
    private void ui(Runnable action){
        final Throwable[] failure=new Throwable[1];
        runOnMainSync(()->{try{action.run();}catch(Throwable error){failure[0]=error;}});
        if(failure[0]!=null)throw new AssertionError("UI action failed",failure[0]);
    }
    private void field(Object object,String name,Object value)throws Exception{Field f=object.getClass().getDeclaredField(name);f.setAccessible(true);f.set(object,value);}
    private <T> T value(Object object,String name,Class<T> type){
        try{
            Field field=object.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return type.cast(field.get(object));
        }catch(ReflectiveOperationException error){throw new AssertionError(error);}
    }
    private <T extends View> T viewOfType(View view,Class<T> type){
        if(type.isInstance(view))return type.cast(view);
        if(view instanceof ViewGroup){
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++){
                T found=viewOfType(group.getChildAt(i),type);
                if(found!=null)return found;
            }
        }
        return null;
    }
    private String shell(String command)throws Exception{
        ParcelFileDescriptor fd=getUiAutomation().executeShellCommand(command);
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        try(InputStream in=new ParcelFileDescriptor.AutoCloseInputStream(fd)){byte[] b=new byte[1024];for(int n;(n=in.read(b))!=-1;)out.write(b,0,n);}
        return out.toString("UTF-8").trim();
    }
    private void orientActivity(int expected)throws Exception{
        if(activity.getResources().getConfiguration().orientation==expected)return;
        ActivityMonitor monitor=addMonitor(activity.getClass().getName(),null,false);
        try{
            shell("wm user-rotation lock "+(expected==Configuration.ORIENTATION_LANDSCAPE?"1":"0"));
            Activity recreated=waitForMonitorWithTimeout(monitor,8000);
            if(recreated!=null)activity=recreated;
            Thread.sleep(650);
            check(activity.getResources().getConfiguration().orientation==expected,"display entered orientation "+expected);
        }finally{
            removeMonitor(monitor);
        }
    }
    private void restore(String namespace,String key,String value)throws Exception{
        if(value==null)return;shell("null".equals(value)?"settings delete "+namespace+" "+key:"settings put "+namespace+" "+key+" "+value);
    }
    private TextView text(View view,String expected){
        if(view instanceof TextView&&expected.contentEquals(((TextView)view).getText()))return (TextView)view;
        if(view instanceof ViewGroup){ViewGroup g=(ViewGroup)view;for(int i=0;i<g.getChildCount();i++){TextView found=text(g.getChildAt(i),expected);if(found!=null)return found;}}
        return null;
    }
    private boolean hasDemoCopy(View view){
        CharSequence description=view.getContentDescription();
        if(description!=null&&(description.toString().contains("演示")||description.toString().contains("模拟")))return true;
        if(view instanceof TextView){
            String label=((TextView)view).getText().toString();
            if(label.contains("演示")||label.contains("模拟"))return true;
        }
        if(view instanceof ViewGroup){
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++)if(hasDemoCopy(group.getChildAt(i)))return true;
        }
        return false;
    }
    private Activity openByAction(Class<? extends Activity> type,Runnable action){
        ActivityMonitor monitor=addMonitor(type.getName(),null,false);
        ui(action);
        Activity opened=waitForMonitorWithTimeout(monitor,5000);
        removeMonitor(monitor);
        check(opened!=null,"opened "+type.getSimpleName());
        return opened;
    }
    private void checkPublicRideOnly()throws Exception{
        openMain();
        ui(()->{
            View root=activity.getWindow().getDecorView();
            check(text(root,"连接单车")!=null&&!hasDemoCopy(root),"home directs riders to a bike without demo copy");
        });
        Activity settings=openByAction(SettingsActivity.class,()->{
            java.util.ArrayList<View> matches=new java.util.ArrayList<>();
            activity.getWindow().getDecorView().findViewsWithText(matches,"训练设置",View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
            check(!matches.isEmpty(),"home exposes training settings");
            matches.get(0).performClick();
        });
        ui(()->{
            View root=settings.getWindow().getDecorView();
            check(text(root,"FTP 功能阈值功率")!=null&&text(root,"保存设置")!=null&&!hasDemoCopy(root),
                "settings keeps FTP and removes demo controls");
            settings.finish();
        });
        openMain();
        Activity scan=openByAction(ScanActivity.class,()->{
            View label=text(activity.getWindow().getDecorView(),"连接单车");
            View card=(View)label.getParent().getParent();
            card.performClick();
        });
        ui(()->{
            View root=scan.getWindow().getDecorView();
            check(text(root,"搜索附近单车")!=null&&text(root,"连接帮助与诊断")!=null&&!hasDemoCopy(root),
                "connection page retains Bluetooth and diagnostics without a demo entry");
            scan.finish();
        });
        long previousDemo=store.begin(ProgramLibrary.byId("recovery"),"Fixture",true);
        store.begin(ProgramLibrary.byId("endurance"),"Fixture",false);
        openMain();
        ui(()->((View)text(activity.getWindow().getDecorView(),"记录").getParent()).performClick());
        Thread.sleep(350);
        ui(()->{
            View root=activity.getWindow().getDecorView();
            check(text(root,"骑行记录")!=null&&text(root,"日常有氧")!=null
                &&text(root,"舒缓恢复")==null&&!hasDemoCopy(root),"history displays only the real ride");
            check(store.get(previousDemo)!=null&&store.get(previousDemo).demo,"history excludes demo rows injected into the current test database");
        });
    }
    private int progressCount(View view){int n=view instanceof Visuals.Profile?1:0;if(view instanceof ViewGroup){ViewGroup g=(ViewGroup)view;for(int i=0;i<g.getChildCount();i++)n+=progressCount(g.getChildAt(i));}return n;}
    private void noHorizontalOverflow(View view){
        if(view instanceof TextView&&view.getVisibility()==View.VISIBLE&&view.getWidth()>0){
            TextView t=(TextView)view;android.text.Layout layout=t.getLayout();
            if(layout!=null)for(int i=0;i<layout.getLineCount();i++)check(layout.getLineWidth(i)<=t.getWidth()-t.getCompoundPaddingLeft()-t.getCompoundPaddingRight()+3,"text fits width: "+t.getText());
        }
        if(view instanceof ViewGroup){ViewGroup g=(ViewGroup)view;for(int i=0;i<g.getChildCount();i++)noHorizontalOverflow(g.getChildAt(i));}
    }
    private Activity openRide()throws Exception{
        if(activity==null){shell("am start -W -n com.spinfit.bike/.ui.MainActivity");Thread.sleep(350);}
        ActivityMonitor monitor=addMonitor(RideActivity.class.getName(),null,false);
        ui(()->getTargetContext().startActivity(new Intent(getTargetContext(),RideActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK)));
        Activity a=waitForMonitorWithTimeout(monitor,5000);removeMonitor(monitor);
        if(a==null)throw new AssertionError("ride activity launch");Thread.sleep(850);activity=a;return a;
    }
    private Activity openMain()throws Exception{
        if(activity==null){shell("am start -W -n com.spinfit.bike/.ui.MainActivity");Thread.sleep(350);}
        ActivityMonitor monitor=addMonitor(MainActivity.class.getName(),null,false);
        ui(()->getTargetContext().startActivity(new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK)));
        Activity a=waitForMonitorWithTimeout(monitor,5000);removeMonitor(monitor);
        check(a!=null,"home activity launch");Thread.sleep(650);activity=a;return a;
    }
    private Dialog picker()throws Exception{Field f=MainActivity.class.getDeclaredField("coursePicker");f.setAccessible(true);return (Dialog)f.get(activity);}
    private void openPicker(){TextView start=text(activity.getWindow().getDecorView(),"选择课程");check(start!=null,"home start button");start.performClick();}
    private void checkSheet()throws Exception{
        View root=picker().getWindow().getDecorView();noHorizontalOverflow(root);
        TextView action=text(root,"查看课程");Rect bounds=new Rect();
        check(action!=null&&action.getGlobalVisibleRect(bounds)&&bounds.height()>=Ui.dp(activity,48),"fixed sheet action visible at current display settings");
        check(action.getWidth()>=Ui.dp(activity,48),"sheet action touch width");
    }
    private void checkSheetOnMain(){try{checkSheet();}catch(Exception error){throw new RuntimeException(error);}}
    private void nextCourse(String expected)throws Exception{
        ActivityMonitor monitor=addMonitor(ProgramDetailActivity.class.getName(),null,false);
        ui(()->{try{text(picker().getWindow().getDecorView(),"查看课程").performClick();}catch(Exception e){throw new RuntimeException(e);}});
        Activity detail=waitForMonitorWithTimeout(monitor,5000);removeMonitor(monitor);
        check(detail!=null&&expected.equals(detail.getIntent().getStringExtra("id")),"chooser routes selected course to details: "+expected);activity=detail;
    }
    private void capture(String name)throws Exception{
        Thread.sleep(300);
        File file=new File(getTargetContext().getExternalFilesDir("validation"),"ui282-"+name+".png");
        Bitmap bitmap=getUiAutomation().takeScreenshot();check(bitmap!=null,"screenshot "+name);
        try(FileOutputStream out=new FileOutputStream(file)){bitmap.compress(Bitmap.CompressFormat.PNG,100,out);}bitmap.recycle();
        result.putString(name,file.getAbsolutePath());Bundle progress=new Bundle();progress.putString("ui_case",name);sendStatus(0,progress);
    }
    @Override public void onCreate(Bundle b){super.onCreate(b);start();}
    @Override public void onStart(){int code=-1;try{
        font=shell("settings get system font_scale");rotation=shell("settings get system user_rotation");accelerometer=shell("settings get system accelerometer_rotation");size=shell("wm size");rotationMode=shell("wm user-rotation");fixedRotation=shell("wm fixed-to-user-rotation");
        windowAnim=shell("settings get global window_animation_scale");transitionAnim=shell("settings get global transition_animation_scale");durationAnim=shell("settings get global animator_duration_scale");
        Context target=getTargetContext();target.deleteDatabase(DB);target.deleteSharedPreferences(PREF);store=new WorkoutStore(target,DB);
        Settings prefs=new Settings(new ContextWrapper(target){@Override public android.content.SharedPreferences getSharedPreferences(String n,int mode){return getBaseContext().getSharedPreferences(PREF,mode);}});
        prefs.setResistanceMax(100);prefs.setTimeScale(1);prefs.setAutoResistance(true);
        owner=BikeSession.get();owner.init(prefs);field(owner,"context",target);field(owner,"store",store);
        shell("settings put system accelerometer_rotation 0");shell("wm fixed-to-user-rotation enabled");shell("wm user-rotation lock 0");shell("settings put system font_scale 1.0");
        shell("settings put global window_animation_scale 1");shell("settings put global transition_animation_scale 1");shell("settings put global animator_duration_scale 1");
        checkPublicRideOnly();
        openMain();
        ui(()->{
            Visuals.Hero wheel=viewOfType(activity.getWindow().getDecorView(),Visuals.Hero.class);
            check(wheel!=null,"home has a flywheel");
            wheel.spin();
            ValueAnimator motion=value(wheel,"spinAnimator",ValueAnimator.class);
            check(motion!=null&&motion.isRunning(),"flywheel animates with system motion enabled");
        });
        Thread.sleep(750);
        ui(()->{
            Visuals.Hero wheel=viewOfType(activity.getWindow().getDecorView(),Visuals.Hero.class);
            check(!value(wheel,"spinAnimator",ValueAnimator.class).isRunning(),"flywheel settles without looping");
        });
        capture("home");ui(()->{openPicker();try{View root=picker().getWindow().getDecorView();for(TrainingProgram p:ProgramLibrary.all())check(root.findViewWithTag(p.id)!=null,"picker lists course "+p.id);check(root.findViewWithTag("free").isSelected(),"new picker defaults to free ride");}catch(Exception error){throw new RuntimeException(error);}});
        Thread.sleep(350);ui(this::checkSheetOnMain);capture("course-picker");
        ui(()->{try{View card=picker().getWindow().getDecorView().findViewWithTag("hiit30");card.requestRectangleOnScreen(new Rect(0,0,card.getWidth(),card.getHeight()),true);}catch(Exception error){throw new RuntimeException(error);}});Thread.sleep(250);
        ui(()->{try{View root=picker().getWindow().getDecorView(),card=root.findViewWithTag("hiit30");Rect bounds=new Rect();check(card.getGlobalVisibleRect(bounds)&&bounds.height()==card.getHeight(),"last course is reachable in scroll area above fixed footer");card.performClick();check(card.isSelected()&&!root.findViewWithTag("free").isSelected(),"card selection is exclusive");check(text(root,"已选 · HIIT 30 分钟")!=null,"footer reflects selected course");
            Visuals.Profile preview=viewOfType(card,Visuals.Profile.class);
            ValueAnimator reveal=value(preview,"effect",ValueAnimator.class);
            check(reveal!=null&&reveal.isRunning(),"new course selection animates its workout profile");}catch(Exception error){throw new RuntimeException(error);}});Thread.sleep(150);capture("picker-selected");
        ActivityMonitor recreateMonitor=addMonitor(MainActivity.class.getName(),null,false);ui(()->activity.recreate());Activity recreated=waitForMonitorWithTimeout(recreateMonitor,5000);removeMonitor(recreateMonitor);check(recreated!=null,"home recreated while sheet open");activity=recreated;Thread.sleep(650);
        ui(()->{try{check(picker().isShowing()&&picker().getWindow().getDecorView().findViewWithTag("hiit30").isSelected(),"open sheet preserves selection across activity recreation");}catch(Exception error){throw new RuntimeException(error);}});nextCourse("hiit30");Thread.sleep(600);
        ui(()->{View root=activity.getWindow().getDecorView();
            check(text(root,"训练阶段")!=null&&text(root,"高强度 1/6")!=null,"course detail lists its real training phases");
            check(text(root,"训练原则与资料来源")==null,"course detail has no four-week plan entry");
            check(text(root,"连接单车后开始")!=null&&!hasDemoCopy(root),"course requires a connected bike");
        });
        capture("course-detail");
        openMain();
        ui(()->((View)text(activity.getWindow().getDecorView(),"课程").getParent()).performClick());
        Thread.sleep(400);
        ui(()->{
            View root=activity.getWindow().getDecorView();
            check(root.findViewWithTag("recovery")!=null&&root.findViewWithTag("endurance")!=null,"course library has rest and endurance courses");
            check(text(root,"4 周入门路线")==null,"course library has no plan section");
            text(root,"有氧耐力").performClick();
            check(root.findViewWithTag("endurance")!=null&&root.findViewWithTag("recovery")==null,"endurance filter keeps only its category");
        });
        Thread.sleep(350);capture("course-library");
        openMain();ui(()->{openPicker();try{check(picker().getWindow().getDecorView().findViewWithTag("free").isSelected(),"fresh picker does not retain the previous HIIT selection");picker().dismiss();openPicker();check(picker().getWindow().getDecorView().findViewWithTag("free").isSelected(),"cancel and reopen defaults to free ride");}catch(Exception error){throw new RuntimeException(error);}});nextCourse("free");
        shell("settings put global window_animation_scale 0");shell("settings put global transition_animation_scale 0");shell("settings put global animator_duration_scale 0");
        shell("settings put system font_scale 2.0");Thread.sleep(500);openMain();
        ui(()->{
            Visuals.Hero wheel=viewOfType(activity.getWindow().getDecorView(),Visuals.Hero.class);
            check(!Ui.motionEnabled(),"system motion is disabled before opening picker");
            wheel.spin();
            check(value(wheel,"spinAnimator",ValueAnimator.class)==null,"flywheel stays still with animations disabled");
            openPicker();
            CoursePicker dialog=value(activity,"coursePicker",CoursePicker.class);
            View card=dialog.getWindow().getDecorView().findViewWithTag("beginner");
            card.performClick();
            Visuals.Profile profile=viewOfType(card,Visuals.Profile.class);
            check(card.isSelected()&&value(profile,"effect",ValueAnimator.class)==null,
                "disabled motion still applies course selection immediately");
        });Thread.sleep(350);ui(this::checkSheetOnMain);capture("picker-large-text");ui(()->{try{picker().dismiss();}catch(Exception e){throw new RuntimeException(e);}});
        shell("settings put system font_scale 1.0");Thread.sleep(500);openMain();
        orientActivity(Configuration.ORIENTATION_LANDSCAPE);ui(this::openPicker);Thread.sleep(350);ui(()->{check(activity.getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE,
            "course picker uses a landscape display");checkSheetOnMain();});capture("picker-landscape");ui(()->{try{picker().dismiss();}catch(Exception e){throw new RuntimeException(e);}});
        orientActivity(Configuration.ORIENTATION_PORTRAIT);
        shell("wm size 990x1920");Thread.sleep(500);openMain();ui(this::openPicker);Thread.sleep(350);ui(this::checkSheetOnMain);capture("picker-small-phone");ui(()->{try{picker().dismiss();}catch(Exception e){throw new RuntimeException(e);}});
        shell("wm size reset");Thread.sleep(500);
        shell("settings put global window_animation_scale 1");shell("settings put global transition_animation_scale 1");shell("settings put global animator_duration_scale 1");
        ui(()->owner.connectDemo());Thread.sleep(1000);
        ui(()->{owner.startProgram(ProgramLibrary.byId("hiit30"));owner.engine().advance(420,200,90,150,15);owner.applyAuto();});Thread.sleep(1500);
        openMain();ActivityMonitor resumeMonitor=addMonitor(RideActivity.class.getName(),null,false);
        ui(()->{TextView resume=text(activity.getWindow().getDecorView(),"继续训练");check(resume!=null,"active ride shows resume instead of course picker");resume.performClick();});
        Activity resumed=waitForMonitorWithTimeout(resumeMonitor,5000);removeMonitor(resumeMonitor);check(resumed!=null,"home resume opens active ride directly");activity=resumed;
        Thread.sleep(1000);Activity a=resumed;
        ui(()->{
            View root=activity.getWindow().getDecorView();TextView resistance=text(root,"阻力控制"),phase=text(root,owner.engine().currentSegment().name);
            check(resistance!=null&&phase!=null,"HIIT and resistance are shown");int[] r=new int[2],p=new int[2];resistance.getLocationOnScreen(r);phase.getLocationOnScreen(p);check(p[1]<r[1],"active phase is above resistance on a phone: "+p[1]+" vs "+r[1]);
            check(text(root,"第 2 / 14 段 · 主训练")!=null&&text(root,"本段剩余")!=null,"current section and remaining time are labelled");
            check(text(root,"下一段  主动恢复 1/6 · 02:00")!=null,"next section is visible");
            check(text(root,"心率 / bpm  ›")==null,"ride has no heart-rate metric");
            TextView plus=text(root,"+");Rect visible=new Rect();check(plus!=null&&plus.getGlobalVisibleRect(visible)&&visible.height()>=Ui.dp(activity,48),"resistance control is visible and touchable without scrolling");
            noHorizontalOverflow(root);
        });capture("portrait");
        ui(()->text(activity.getWindow().getDecorView(),"暂停训练").performClick());
        int pausedAt=owner.engine().snapshot().elapsedSec;Thread.sleep(1200);
        ui(()->{check(owner.engine().snapshot().elapsedSec==pausedAt,"pause freezes the timer");
            check(text(activity.getWindow().getDecorView(),"第 2 / 14 段 · 主训练 · 已暂停")!=null,"pause keeps phase context");
            text(activity.getWindow().getDecorView(),"继续训练").performClick();
            Metrics state=owner.engine().snapshot();
            owner.engine().advance(state.stageRemainingSec-5,200,90,0,15);
        });
        Thread.sleep(650);
        ui(()->{
            TextView upcoming=text(activity.getWindow().getDecorView(),"即将进入  主动恢复 1/6 · 02:00");
            check(upcoming!=null&&upcoming.getCurrentTextColor()==Ui.ACCENT,"last ten seconds emphasize the next phase");
            owner.engine().advance(10,200,75,0,15);});
        Thread.sleep(650);
        ui(()->{View root=activity.getWindow().getDecorView();
            check(text(root,"第 3 / 14 段 · 恢复")!=null&&text(root,"主动恢复 1/6")!=null,"stage transition refreshes phase and name");
            check(text(root,"下一段  高强度 2/6 · 01:00")!=null,"upcoming phase advances too");
            check(value(activity,"phaseTint",ValueAnimator.class)!=null,"stage handoff ran the surface color transition");});
        capture("recovery");
        shell("settings put global window_animation_scale 0");shell("settings put global transition_animation_scale 0");shell("settings put global animator_duration_scale 0");
        shell("settings put system font_scale 2.0");Thread.sleep(650);openRide();ui(()->{check(!Ui.motionEnabled(),"system animation setting disables custom transitions");noHorizontalOverflow(activity.getWindow().getDecorView());check(text(activity.getWindow().getDecorView(),"结束").getLineCount()==1,"end button stays on one line at maximum text size");});capture("large-text");
        shell("settings put system font_scale 1.0");Thread.sleep(650);openRide();
        orientActivity(Configuration.ORIENTATION_LANDSCAPE);ui(()->{View root=activity.getWindow().getDecorView();
            check(activity.getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE,
                "ride uses a landscape display");
            noHorizontalOverflow(root);
            Rect bounds=new Rect();check(text(root,"本段剩余").getGlobalVisibleRect(bounds),"landscape keeps timer in view");
            TextView upcoming=text(root,"下一段  高强度 2/6 · 01:00");
            check(upcoming!=null&&upcoming.getGlobalVisibleRect(bounds)&&bounds.height()==upcoming.getHeight(),
                "landscape keeps the full next-stage label in view");
            check(text(root,"+").getGlobalVisibleRect(bounds)&&bounds.height()>=Ui.dp(activity,48),"landscape resistance remains visible without scrolling");});capture("landscape");
        orientActivity(Configuration.ORIENTATION_PORTRAIT);
        shell("wm size 990x1920");Thread.sleep(650);openRide();ui(()->noHorizontalOverflow(activity.getWindow().getDecorView()));capture("small-phone");
        shell("wm size reset");Thread.sleep(600);
        ui(()->{owner.finishWorkout();owner.startProgram(ProgramLibrary.byId("free"));});openRide();ui(()->{View root=activity.getWindow().getDecorView();
            check(progressCount(root)==0&&text(root,"不限时")!=null&&text(root,"进行中")!=null,"free ride shows its true status without a course timeline");});capture("free-ride");
        ActivityMonitor summaryMonitor=addMonitor(SummaryActivity.class.getName(),null,false);
        ui(()->text(activity.getWindow().getDecorView(),"结束").performClick());
        ui(()->{
            try{
                Field field=RideActivity.class.getDeclaredField("endConfirmation");
                field.setAccessible(true);
                AlertDialog dialog=(AlertDialog)field.get(activity);
                check(dialog!=null&&dialog.isShowing(),"end confirmation window is active");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            }catch(ReflectiveOperationException error){throw new AssertionError(error);}
        });
        Activity summary=waitForMonitorWithTimeout(summaryMonitor,5000);removeMonitor(summaryMonitor);
        check(summary!=null,"ending the ride opens the saved summary");activity=summary;Thread.sleep(500);
        ui(()->{View root=activity.getWindow().getDecorView();
            check(text(root,"心率")==null&&text(root,"平均心率")==null&&text(root,"功率")!=null,"summary omits heart rate and keeps power chart");});
        capture("summary");
        result.putString("result","PASS: "+checks+" UI assertions (portrait, large text, landscape, small phone, free ride)");
    }catch(Throwable error){code=0;result.putString("failure",android.util.Log.getStackTraceString(error));}
    finally{
        try{if(owner!=null)ui(()->{if(owner.active())owner.finishWorkout();owner.disconnect();if(activity!=null)activity.finish();});}catch(Throwable ignored){}
        try{restore("system","font_scale",font);restore("system","user_rotation",rotation);restore("system","accelerometer_rotation",accelerometer);
            if(rotationMode!=null&&rotationMode.matches("(free|lock [0-3])"))shell("wm user-rotation "+rotationMode);
            if(fixedRotation!=null&&fixedRotation.matches("default|enabled|disabled"))shell("wm fixed-to-user-rotation "+fixedRotation);
            restore("global","window_animation_scale",windowAnim);restore("global","transition_animation_scale",transitionAnim);restore("global","animator_duration_scale",durationAnim);
            if(size!=null){String marker="Override size: ";shell(size.contains(marker)?"wm size "+size.substring(size.indexOf(marker)+marker.length()).trim():"wm size reset");}
        }catch(Throwable error){code=0;result.putString("restore_failure",error.toString());}
        if(store!=null)store.close();getTargetContext().deleteDatabase(DB);getTargetContext().deleteSharedPreferences(PREF);
    }
    finish(code,result);}
}
