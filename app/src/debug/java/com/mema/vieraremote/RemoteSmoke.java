package com.mema.vieraremote;
import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
public class RemoteSmoke extends Instrumentation {
 Activity a;
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 View find(View v,String text){if(v instanceof TextView && ((TextView)v).getText().toString().equals(text))return v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View f=find(g.getChildAt(i),text);if(f!=null)return f;}}return null;}
 EditText input(View v){if(v instanceof EditText)return (EditText)v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){EditText f=input(g.getChildAt(i));if(f!=null)return f;}}return null;}
 void click(String t){runOnMainSync(()->{View v=find(a.getWindow().getDecorView(),t);if(v==null||!v.isEnabled())throw new AssertionError("Missing/disabled "+t);v.performClick();});}
 void await(String t)throws Exception{long end=System.currentTimeMillis()+8000;while(System.currentTimeMillis()<end){boolean[] found={false};runOnMainSync(()->found[0]=find(a.getWindow().getDecorView(),t)!=null);if(found[0])return;Thread.sleep(100);}throw new AssertionError("Missing "+t);}
 @Override public void onStart(){Bundle result=new Bundle();try{
  a=startActivitySync(new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));waitForIdleSync();
  runOnMainSync(()->{if(find(a.getWindow().getDecorView(),"Menu").isEnabled())throw new AssertionError("Disconnected controls active");input(a.getWindow().getDecorView()).setText("10.0.2.2");});
  click("Connect");await("Connected · TX-50DX750B");click("Menu");await("Sent · MENU");click("▼");await("Sent · DOWN");click("◀");await("Sent · LEFT");click("OK");await("Sent · ENTER");
  runOnMainSync(()->a.recreate());Thread.sleep(600);waitForIdleSync();
  result.putString("result","PASS: disconnected gating, connect, Menu, Down, Left, OK over real HTTP");finish(-1,result);
 }catch(Throwable e){result.putString("error",e.toString());finish(0,result);}}
}
