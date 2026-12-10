package com.spinfit.bike.tests;
import android.app.Instrumentation;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;import android.os.Bundle;import com.spinfit.bike.app.*;import com.spinfit.bike.core.*;import com.spinfit.bike.ble.*;import java.lang.reflect.*;import java.util.*;
public class DeviceChecks extends Instrumentation{
 static void field(Object object,String name,Object value)throws Exception{Field f=object.getClass().getDeclaredField(name);f.setAccessible(true);f.set(object,value);}
 int count;void check(boolean b,String message){if(!b)throw new AssertionError(message);count++;}
 void near(float a,float b,String msg){check(Math.abs(a-b)<.02,msg+" "+a);}
 @Override public void onCreate(Bundle b){super.onCreate(b);start();}
 @Override public void onStart(){Bundle result=new Bundle();WorkoutStore store=null;try{
  String db="spinfit_isolated_tests.db";getTargetContext().deleteDatabase(db);store=new WorkoutStore(getTargetContext(),db);
  TrainingProgram p=ProgramLibrary.byId("beginner");long id=store.begin(p,"TEST",false),demo=store.begin(p,"TEST DEMO",true);
  check(store.list(false).size()==1&&store.list(true).size()==1,"real and demo isolation");
  SessionEngine engine=new SessionEngine(p,180,190,68,32);engine.start();Metrics m=engine.advance(3,100,80,120,6);TelemetryStats stats=new TelemetryStats();stats.add(3,100,80,120);stats.addSpeed(1,12);stats.addSpeed(2,24);stats.counters(5,10,false);stats.counters(5.03f,11,true);BikeSource.Sample x=BikeSource.Sample.measured();x.powerValid=true;x.powerW=100;x.cadenceValid=true;x.cadenceRpm=80;x.speedValid=true;x.speedKph=24;x.distanceValid=true;x.hrValid=true;x.heartRate=120;x.hrExternal=true;x.hrSource="Test Watch";
  store.checkpoint(id,m,stats,"active",x);WorkoutStore.Ride ride=store.get(id);check(ride.seconds==3,"duration checkpoint");near(ride.avgPower,100,"power persisted");near(ride.distance,.03f,"delta persisted");check(ride.maxHr==120,"measured max hr");near(ride.avgSpeed,20,"weighted speed persisted");near(ride.maxSpeed,24,"max speed persisted");near(store.points(id,"speed").get(0)[1],24,"speed curve persisted");near(store.points(id,"distance").get(0)[1],.03f,"distance curve persisted");check(ride.hrDevice.equals("Test Watch"),"heart device persisted");
  BikeSource.Sample noData=BikeSource.Sample.measured();store.checkpoint(demo,m,new TelemetryStats(),"active",noData);check(store.points(demo,"hr").get(0)[1]==-1,"missing heart series NULL");check(store.points(demo,"speed").get(0)[1]==-1,"missing speed series NULL");check(store.points(demo,"distance").get(0)[1]==-1,"missing distance series NULL");store.close();
  store=new WorkoutStore(getTargetContext(),db);check(store.get(id).seconds==3,"data survives reopen");store.recover();check(store.get(id).status.equals("interrupted"),"interrupted checkpoint recovered");check(store.get(demo).status.equals("interrupted"),"demo interruption recovered");
  store.checkpoint(id,m,stats,"saved",null);store.recover();check(store.get(id).status.equals("saved"),"saved state preserved");check(store.points(id,"power").size()==1,"final save does not duplicate samples");
  final BikeSource.Sample[] out=new BikeSource.Sample[1];BleBike bike=new BleBike(getTargetContext(),"00:00:00:00:00:00","fixture",BikeSource.TYPE_FTMS);bike.setListener(new BikeSource.Listener(){public void onState(int a,String b){}public void onLog(String l){}public void onData(BikeSource.Sample s){out[0]=s;}});
  Field features=BleBike.class.getDeclaredField("targetSettingFeatures");features.setAccessible(true);features.setLong(bike,4);check(bike.supportsResistanceTarget()&&!bike.supportsPowerTarget(),"resistance target bit 2");features.setLong(bike,8);check(!bike.supportsResistanceTarget()&&bike.supportsPowerTarget(),"power target bit 3");
  Method parse=BleBike.class.getDeclaredMethod("parse",java.util.UUID.class,byte[].class);parse.setAccessible(true);
  byte[] frame={0x74,3,0x60,9,(byte)0xa0,0,0x39,0x30,0,12,0,(byte)180,0,(byte)250,0,0,0,0,(byte)140};
  parse.invoke(bike,BleBike.INDOOR_BIKE,frame);waitForIdleSync();check(out[0]!=null&&!out[0].simulated,"measured frame emitted");near(out[0].powerW,180,"power decode");near(out[0].cadenceRpm,80,"cadence decode");near(out[0].speedKph,24,"speed decode");near(out[0].distanceKm,12.345f,"distance decode");check(out[0].heartRate==140&&out[0].resistance==12,"heart and resistance decode");near(out[0].calories,250,"energy decode");
  frame[9]=60;parse.invoke(bike,BleBike.INDOOR_BIKE,frame);waitForIdleSync();check(out[0].resistance==60&&bike.displayResistance()==60,"actual resistance 60 never displayed as 19");check(bike.resistanceScale().maximum()==100,"real bike range independent of legacy 32 setting");
  checkResistanceTransport();
  BleHeartRate hr=new BleHeartRate(getTargetContext(),"00:00:00:00:00:01","Fixture Watch",null);check(hr.bpm()==-1&&!hr.connected()&&!hr.busy(),"unconnected heart has no stale reading");check(hr.samePeer("rotated","Fixture Watch"),"same selected sensor recognized after address rotation");
  Method machineStatus=BleBike.class.getDeclaredMethod("handleMachineStatus",byte[].class);machineStatus.setAccessible(true);machineStatus.invoke(bike,(Object)new byte[]{7,(byte)150,0});check(bike.actualResistance()==60,"target-status 15 cannot overwrite actual telemetry 60");
  Field commandField=BleBike.class.getDeclaredField("resistanceCommand");commandField.setAccessible(true);ResistanceCommandState command=(ResistanceCommandState)commandField.get(bike);command.request(15,1);command.written(15,2);command.measured(15,3);command.measured(16,4);
  BikeSession owner=BikeSession.get();TrainingProgram free=ProgramLibrary.byId("free");SessionEngine handoff=new SessionEngine(free,180,190,68,100);handoff.start();handoff.setAutoResistance(true);BikeSource.Sample knob=BikeSource.Sample.measured();knob.resistance=16;knob.resistanceValid=true;
  field(bike,"state",BikeSource.STATE_CONNECTED);field(owner,"source",bike);field(owner,"ble",bike);field(owner,"engine",handoff);field(owner,"program",free);field(owner,"context",getTargetContext());field(owner,"store",store);field(owner,"stats",new TelemetryStats());field(owner,"sample",knob);field(owner,"sampleAt",android.os.SystemClock.elapsedRealtime());field(owner,"lastTick",android.os.SystemClock.elapsedRealtime());field(owner,"recordId",id);owner.tick();check(!handoff.isAutoResistance()&&handoff.getManualResistance()==16,"physical knob hands auto ride to manual at actual resistance");
  final String prefsName="spinfit_stage_test_settings";
  android.content.Context isolatedSettings=new android.content.ContextWrapper(getTargetContext()){
   @Override public android.content.SharedPreferences getSharedPreferences(String n,int mode){return getBaseContext().getSharedPreferences(prefsName,mode);}
  };
  Settings testSettings=new Settings(isolatedSettings);testSettings.setResistanceMax(100);owner.init(testSettings);field(owner,"ble",null);
  TrainingProgram hiit=ProgramLibrary.byId("hiit30");
  SessionEngine transitions=new SessionEngine(hiit,180,190,68,100);transitions.start();
  RecordingBike recorder=new RecordingBike();field(owner,"source",recorder);field(owner,"engine",transitions);
  field(owner,"program",hiit);field(owner,"sentTarget",Float.NaN);owner.applyAuto();
  transitions.advance(421,100,80,130,15);transitions.pause();transitions.advance(2,100,80,130,15);owner.applyAuto();
  check(recorder.targets.equals(Arrays.asList(15f))&&transitions.snapshot().elapsedSec==421,"pause freezes ramp and prevents early increase");
  transitions.resume();field(owner,"sampleAt",android.os.SystemClock.elapsedRealtime());field(owner,"lastTick",android.os.SystemClock.elapsedRealtime()-1000);field(owner,"stats",new TelemetryStats());owner.tick();
  check(recorder.targets.equals(Arrays.asList(15f,23f))&&transitions.snapshot().stageIndex==1,"session timer sends first increase two seconds into the hard stage");
  owner.setAuto(false);transitions.advance(182,100,80,130,23);owner.applyAuto();
  check(recorder.targets.size()==2&&!transitions.isAutoResistance(),"manual mode survives later course phases without automatic writes");
  owner.setAuto(true);check(recorder.targets.equals(Arrays.asList(15f,23f,30f)),"automatic control resumes at the current point of the ramp");
  // Exercise production startProgram with an isolated store and a service stub: no real BLE or timer.
  android.content.Context serviceContext=new android.content.ContextWrapper(getTargetContext()){
   @Override public android.content.ComponentName startForegroundService(android.content.Intent i){return i.getComponent();}
   @Override public android.content.ComponentName startService(android.content.Intent i){return i.getComponent();}
   @Override public boolean stopService(android.content.Intent i){return true;}
  };
  transitions.stop();field(owner,"context",serviceContext);field(owner,"demo",null);field(owner,"demoMode",false);
  testSettings.setAutoResistance(false);
  checkAllCourses(owner,store,0,100,1);
  checkAllCourses(owner,store,10,20,0.5f);
  checkAllCourses(owner,store,1,8,1);
  RecordingBike preparing=new RecordingBike();
  preparing.scaleReady=false;
  field(owner,"source",preparing);field(owner,"sample",knob);field(owner,"sampleAt",android.os.SystemClock.elapsedRealtime());owner.startProgram(hiit);
  check(preparing.targets.isEmpty(),"no guessed level is sent before the bike's range is known");
  preparing.scale=new ResistanceScale(10,20,.5f);preparing.scaleReady=true;owner.applyAuto();
  check(preparing.targets.equals(Arrays.asList(11.5f)),"first write uses the final reported bike range");
  owner.finishWorkout();
  TrainingProgram fixed=new TrainingProgram("fixed_fixture","Fixed fixture","","",false,new Segment[]{new Segment("A","",60,50,25,70,1),new Segment("B","",60,80,25,90,3)});
  RecordingBike startup=new RecordingBike();field(owner,"source",startup);field(owner,"sampleAt",android.os.SystemClock.elapsedRealtime());owner.startProgram(fixed);
  check(!owner.engine().isAutoResistance()&&startup.targets.equals(Arrays.asList(25f)),"fixed course sets target once on startup in manual mode");
  owner.engine().advance(61,100,80,130,25);owner.applyAuto();owner.applyAuto();check(startup.targets.size()==1,"fixed course never repeats a successful startup write at later phases");
  owner.adjustBy(1);owner.adjustBy(1);
  check(startup.targets.equals(Arrays.asList(25f,17f,18f)),"manual adjustment starts at actual resistance and rapid taps retain pending intent");
  owner.applyAuto();check(startup.targets.size()==3,"manual takeover cancels pending fixed startup target");owner.finishWorkout();
  field(owner,"context",new android.content.ContextWrapper(getTargetContext()){
   @Override public android.content.ComponentName startForegroundService(android.content.Intent i){throw new IllegalStateException("fixture service denied");}
  });
  startup=new RecordingBike();field(owner,"source",startup);boolean denied=false;
  try{owner.startProgram(hiit);}catch(IllegalStateException expected){denied=true;}
  check(denied&&!owner.active()&&store.get(owner.recordId()).status.equals("interrupted"),"service failure records an interrupted start");
  check(startup.starts==0&&startup.stops==0&&startup.targets.isEmpty(),"failed service startup sends no bike commands");
  field(owner,"context",getTargetContext());
  getTargetContext().deleteSharedPreferences(prefsName);
  final BikeSource.Sample[] missing=new BikeSource.Sample[1];BleBike minimal=new BleBike(getTargetContext(),"00:00:00:00:00:00","fixture",1);minimal.setListener(new BikeSource.Listener(){public void onState(int a,String b){}public void onLog(String l){}public void onData(BikeSource.Sample v){missing[0]=v;}});parse.invoke(minimal,BleBike.INDOOR_BIKE,new byte[]{0,0,0,0});waitForIdleSync();check(missing[0].speedValid&&!missing[0].powerValid&&!missing[0].hrValid&&!missing[0].caloriesValid&&!missing[0].distanceValid,"unreported fields not fabricated");
  String migration="spinfit_migration_tests.db";getTargetContext().deleteDatabase(migration);android.database.sqlite.SQLiteDatabase legacy=getTargetContext().openOrCreateDatabase(migration,0,null);
  legacy.execSQL("CREATE TABLE rides(id INTEGER PRIMARY KEY AUTOINCREMENT,started INTEGER,name TEXT,program TEXT,device TEXT,demo INTEGER,status TEXT,seconds INTEGER DEFAULT 0,distance REAL,calories REAL,avg_power REAL,avg_cad REAL,avg_hr REAL,max_power REAL,max_hr REAL)");
  legacy.execSQL("CREATE TABLE points(id INTEGER PRIMARY KEY,ride INTEGER,second INTEGER,power REAL,cadence REAL,hr REAL,speed REAL,resistance REAL,target REAL)");
  legacy.execSQL("INSERT INTO rides(id,started,name,program,device,demo,status,seconds,distance,avg_power) VALUES(1,123,'Legacy Ride','free','Real Bike',0,'saved',54,0.21,37)");legacy.execSQL("INSERT INTO points(ride,second,speed) VALUES(1,1,10),(1,2,20),(1,3,NULL)");
  legacy.execSQL("INSERT INTO rides(id,started,name,program,device,demo,status,seconds) VALUES(2,124,'Legacy Ride','free','Real Bike',1,'completed',90)");
  legacy.execSQL("INSERT INTO points(ride,second,speed) VALUES(2,1,12)");
  legacy.setVersion(1);legacy.close();
  WorkoutStore migrated=new WorkoutStore(getTargetContext(),migration);WorkoutStore.Ride older=migrated.get(1);check(older.seconds==54&&older.status.equals("saved"),"legacy record survives migration");near(older.distance,.21f,"legacy total distance retained");near(older.avgPower,37,"legacy power retained");near(older.avgSpeed,15,"legacy sample average speed backfilled");near(older.maxSpeed,20,"legacy maximum speed backfilled");check(older.speedBasis.equals("legacy_samples"),"legacy averaging method explicit");check(migrated.points(1,"distance").get(0)[1]==-1,"missing historical distance not fabricated");check(migrated.points(1,"speed").size()==3,"legacy speed curve preserved");check(migrated.get(2)==null&&migrated.points(2,"speed").isEmpty(),"v1 demo ride and samples are removed without a foreign key");migrated.close();getTargetContext().deleteDatabase(migration);
  checkVersionTwoDemoCleanup();
  result.putString("result","PASS: "+count+" Android assertions (8 full courses + free ride on 3 resistance ranges, SQLite persistence, protocol fixtures)");finish(-1,result);
 }catch(Throwable e){result.putString("failure",android.util.Log.getStackTraceString(e));finish(0,result);}finally{if(store!=null)store.close();getTargetContext().deleteDatabase("spinfit_isolated_tests.db");}}

 private void checkResistanceTransport()throws Exception{
  BleBike standard=new BleBike(getTargetContext(),"00:00:00:00:00:00","Standard",BikeSource.TYPE_FTMS);
  BleBike legacy=new BleBike(getTargetContext(),"00:00:00:00:00:00","YS_M2M_08482",BikeSource.TYPE_FTMS);
  Field cb=BleBike.class.getDeclaredField("cb");cb.setAccessible(true);
  BluetoothGattCharacteristic range=new BluetoothGattCharacteristic(BleBike.RES_RANGE,BluetoothGattCharacteristic.PROPERTY_READ,0);
  range.setValue(new byte[]{100,0,(byte)200,0,5,0});
  ((BluetoothGattCallback)cb.get(standard)).onCharacteristicRead(null,range,BluetoothGatt.GATT_SUCCESS);
  near(standard.resistanceScale().fromPercent(45),14.5f,"2AD6 standard limit and fractional increment are applied");
  range.setValue(new byte[]{1,32,1});
  ((BluetoothGattCallback)cb.get(legacy)).onCharacteristicRead(null,range,BluetoothGatt.GATT_SUCCESS);
  near(legacy.resistanceScale().fromPercent(45),15f,"2AD6 legacy integer range is applied");
  Method decode=BleBike.class.getDeclaredMethod("decodeResistanceCommand",byte[].class);decode.setAccessible(true);
  near((float)decode.invoke(standard,(Object)new byte[]{4,(byte)145,0}),14.5f,"fractional in-flight level is preserved");
  near((float)decode.invoke(legacy,(Object)new byte[]{4,15}),15f,"legacy in-flight level is preserved");

  Field queueField=BleBike.class.getDeclaredField("pendingControl");queueField.setAccessible(true);
  @SuppressWarnings("unchecked")
  Queue<byte[]> queue=(Queue<byte[]>)queueField.get(standard);
  byte[] recovery=ResistanceScale.encode("Standard",11.5f);
  queue.add(recovery);
  Field timeoutField=BleBike.class.getDeclaredField("controlTimeout");timeoutField.setAccessible(true);
  field(standard,"waitingOpcode",4);field(standard,"writingControl",true);field(standard,"inFlightResistance",14.5f);
  runOnMainSync((Runnable)timeoutField.get(standard));
  check(queue.peek()==recovery,"timeout of earlier hard target preserves queued recovery target");
  BluetoothGattCharacteristic control=new BluetoothGattCharacteristic(BleBike.FM_CONTROL,BluetoothGattCharacteristic.PROPERTY_WRITE,0);
  field(standard,"waitingOpcode",4);field(standard,"writingControl",true);
  ((BluetoothGattCallback)cb.get(standard)).onCharacteristicWrite(null,control,BluetoothGatt.GATT_FAILURE);
  waitForIdleSync();
  check(queue.peek()==recovery,"async write failure preserves queued recovery target");
  standard.cancelPendingResistance();
  check(queue.isEmpty(),"pausing or switching to manual can cancel a pending resistance write");
 }

 private void checkAllCourses(BikeSession owner,WorkoutStore store,float min,float max,float step)throws Exception{
  for(TrainingProgram course:ProgramLibrary.all()){
   RecordingBike device=new RecordingBike();
   device.scale=new ResistanceScale(min,max,step);
   BikeSource.Sample sample=BikeSource.Sample.measured();
   sample.resistanceValid=true;sample.resistance=min+3*step;
   field(owner,"source",device);field(owner,"sample",sample);field(owner,"sampleAt",android.os.SystemClock.elapsedRealtime());
   owner.startProgram(course);
   check(owner.active()&&device.starts==1,"course starts its device once: "+course.id);
   check(owner.engine().isAutoResistance()==!course.freeRide,"startup mode follows course: "+course.id);
   int duration=course.freeRide?180:course.totalSeconds();
   for(int second=1;second<duration;second++){
    owner.engine().advance(1,200,90,0,0);
    owner.applyAuto();
   }
   if(course.freeRide){
    check(device.targets.isEmpty()&&owner.engine().getManualResistance()==sample.resistance,
        "free ride holds physical resistance without motor writes");
    owner.finishWorkout();
    continue;
   }
   List<Float> expectedTargets=new ArrayList<>();
   List<Integer> expectedTimes=new ArrayList<>();
   for(float[] change:referenceTimeline(course.id)){
    float target=(float)(min+step*Math.round((max-min)*change[1]/(100d*step)));
    if(expectedTargets.isEmpty()||expectedTargets.get(expectedTargets.size()-1)!=target){
     expectedTimes.add((int)change[0]);expectedTargets.add(target);
    }
   }
   field(owner,"sampleAt",android.os.SystemClock.elapsedRealtime());field(owner,"lastTick",android.os.SystemClock.elapsedRealtime()-1000);
   owner.tick();
   String fixture=course.id+" on "+min+".."+max+" in "+step+" steps";
   check(device.targets.equals(expectedTargets),fixture+" physical targets: "+device.targets+" expected "+expectedTargets);
   check(device.seconds.equals(expectedTimes),fixture+" write timing: "+device.seconds+" expected "+expectedTimes);
   WorkoutStore.Ride ride=store.get(owner.recordId());
   check(owner.engine().isFinished()&&device.stops==1&&ride.seconds==duration&&ride.status.equals("completed"),fixture+" completes at full duration");
  }
 }

 private static float[][] referenceTimeline(String id){
  switch(id){
   case "beginner": return new float[][]{{0,12},{300,22},{900,10}};
   case "recovery": return new float[][]{{0,10},{300,17},{600,10}};
   case "endurance": return new float[][]{{0,15},{300,27},{780,18},{1020,30},{1500,10}};
   case "zone2": return new float[][]{{0,15},{300,30},{2400,10}};
   case "tempo": return new float[][]{{0,15},{420,38},{960,15},{1260,38},{1800,10}};
   case "sweetspot": return new float[][]{{0,18},{600,40},{1080,15},{1320,40},{1800,10}};
   case "interval": return intervalTimeline(480,240,4,new float[]{21.75f,28.5f,35.25f,42});
   case "hiit30": return intervalTimeline(420,180,6,new float[]{22.5f,30,37.5f,45});
   default: throw new AssertionError("Missing course fixture: "+id);
  }
 }

 private static float[][] intervalTimeline(int start,int roundDuration,int rounds,float[] rise){
  List<float[]> changes=new ArrayList<>();
  changes.add(new float[]{0,15});
  for(int round=0;round<rounds;round++){
   int on=start+round*roundDuration;
   for(int i=0;i<rise.length;i++)changes.add(new float[]{on+2*(i+1),rise[i]});
   changes.add(new float[]{on+60,15});
  }
  changes.add(new float[]{start+rounds*roundDuration,10});
  return changes.toArray(new float[0][]);
 }

 private void checkVersionTwoDemoCleanup(){
  String name="spinfit_v2_cleanup_tests.db";
  getTargetContext().deleteDatabase(name);
  WorkoutStore fixture=new WorkoutStore(getTargetContext(),name);
  try {
   TrainingProgram course=ProgramLibrary.byId("hiit30");
   long real=fixture.begin(course,"Same Device",false);
   long completedDemo=fixture.begin(course,"Same Device",true);
   long activeDemo=fixture.begin(course,"Same Device",true);
   long unknown=fixture.begin(course,"Legacy Device",false);
   SQLiteDatabase db=fixture.getWritableDatabase();
   db.execSQL("UPDATE rides SET status='completed',seconds=1800,distance=7.25,avg_power=130 WHERE id IN (?,?)",
       new Object[]{real,completedDemo});
   db.execSQL("UPDATE rides SET demo=NULL WHERE id=?",new Object[]{unknown});
   for(long ride:new long[]{real,completedDemo,activeDemo,unknown}){
    db.execSQL("INSERT INTO points(ride,second,power,speed,distance) VALUES(?,1,130,24.5,0.25)",new Object[]{ride});
   }
   String realRides="SELECT * FROM rides WHERE demo=0 OR demo IS NULL ORDER BY id";
   String realPoints="SELECT p.* FROM points p JOIN rides r ON r.id=p.ride WHERE r.demo=0 OR r.demo IS NULL ORDER BY p.id";
   List<List<String>> previousRides=readRows(db,realRides),previousPoints=readRows(db,realPoints);
   // Version 3 changes the data only; version 2 has the same table definitions.
   db.setVersion(2);
   fixture.close();

   try(WorkoutStore upgraded=new WorkoutStore(getTargetContext(),name)){
    SQLiteDatabase migrated=upgraded.getWritableDatabase();
    check(migrated.getVersion()==3,"v2 database is upgraded on open");
    check(upgraded.list(true).isEmpty(),"completed and active v2 demo rides are deleted");
    check(upgraded.points(completedDemo,"speed").isEmpty()&&upgraded.points(activeDemo,"power").isEmpty(),
        "all v2 demo samples are deleted");
    check(previousRides.equals(readRows(migrated,realRides)),"real and unclassified ride rows are unchanged");
    check(previousPoints.equals(readRows(migrated,realPoints)),"real and unclassified sample rows are unchanged");
    check(upgraded.get(real).id==real,"real ride retains its record ID");
   }
   try(WorkoutStore reopened=new WorkoutStore(getTargetContext(),name)){
    check(reopened.list(true).isEmpty()&&reopened.points(real,"distance").size()==1,
        "subsequent launches retain the clean data and real samples");
   }
  }finally{
   fixture.close();
   getTargetContext().deleteDatabase(name);
  }
 }

 private static List<List<String>> readRows(SQLiteDatabase database,String query){
  List<List<String>> result=new ArrayList<>();
  try(Cursor rows=database.rawQuery(query,null)){
   while(rows.moveToNext()){
    List<String> row=new ArrayList<>();
    for(int column=0;column<rows.getColumnCount();column++)row.add(rows.getString(column));
    result.add(row);
   }
  }
  return result;
 }

 static final class RecordingBike implements BikeSource{
  int starts,stops;
  ResistanceScale scale=ResistanceScale.DEFAULT;
  boolean scaleReady=true;
  final List<Float> targets=new ArrayList<>();
  final List<Integer> seconds=new ArrayList<>();
  public void setListener(Listener l){} public void connect(){} public void disconnect(){}
  public boolean isConnected(){return true;} public int type(){return TYPE_FTMS;}
  public String name(){return "Isolated stage fixture";} public String address(){return "00:00:00:00:00:00";}
  public ResistanceScale resistanceScale(){return scale;}
  public boolean resistanceScaleReady(){return scaleReady;}
  public WriteResult writeResistance(float level){
   if(level!=scale.snap(level))throw new AssertionError("unsupported physical level "+level);
   targets.add(level);seconds.add(BikeSession.get().engine().snapshot().elapsedSec);return new WriteResult(true,true,level,"");
  }
  public boolean writeTargetPower(int watts){return false;}public boolean startWorkout(){starts++;return true;}public boolean pauseWorkout(){return true;}public boolean stopWorkout(){stops++;return true;}
  public boolean supportsResistanceTarget(){return true;}public boolean hasControl(){return true;}public float actualResistance(){return Float.NaN;}public String diagnostics(){return "Fixture";}
 }

}
