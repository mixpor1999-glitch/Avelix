package com.avelix.school;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.*;
import android.graphics.Color;
import android.os.SystemClock;
import android.view.View;
import android.widget.RemoteViews;
import org.json.*;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

public class Widgets extends AppWidgetProvider {
 public static class Timer extends Widgets {} public static class Next extends Widgets {} public static class Day extends Widgets {} public static class Progress extends Widgets {}
 public static class Refresh extends BroadcastReceiver { @Override public void onReceive(Context c, Intent i){refreshAll(c);} }
 private static final Class<?>[] TYPES={Timer.class,Next.class,Day.class,Progress.class};
 private static final int[] LAYOUT={R.layout.widget_timer,R.layout.widget_next,R.layout.widget_day,R.layout.widget_progress};
 private static final String[] NAMES={"ТАЙМЕР","ДАЛЕЕ","РАСПИСАНИЕ","УЧЕБНЫЙ ДЕНЬ"};
 @Override public void onUpdate(Context c,AppWidgetManager a,int[] ids){refreshAll(c);}
 @Override public void onDeleted(Context c,int[] ids){refreshAll(c);}
 @Override public void onDisabled(Context c){refreshAll(c);}
 @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager a,int id,android.os.Bundle b){refreshAll(c);}
 private static JSONObject load(Context c){try{String s=c.getSharedPreferences("avelix",0).getString("state","");if(!s.isEmpty())return new JSONObject(s);try(InputStream in=c.getAssets().open("default.json")){ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);return new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));}}catch(Exception e){return new JSONObject();}}
 private static class Lesson {String name,detail,time; int start,end;}
 private static int minutes(String s){String[] a=s.split(":");return Integer.parseInt(a[0])*60+Integer.parseInt(a[1]);}
 private static ArrayList<Lesson> today(JSONObject state,Calendar d){ArrayList<Lesson> out=new ArrayList<>();int wd=d.get(Calendar.DAY_OF_WEEK)-Calendar.MONDAY;if(wd<0||wd>4)return out;try{JSONObject day=state.getJSONArray("days").getJSONObject(wd);JSONArray names=day.getJSONArray("lessons"), slots=day.getJSONArray("slots"), details=day.getJSONArray("details");for(int i=0;i<names.length();i++){JSONObject slot=slots.getJSONObject(i);Lesson l=new Lesson();l.name=names.getString(i).trim();if(l.name.isEmpty())l.name="Урок "+slot.getInt("n");l.time=slot.getString("start");l.start=minutes(l.time);l.end=minutes(slot.getString("end"));if(l.start<0||l.end<=l.start||l.end>1440)continue;l.detail=details.optString(i);String g=state.optString("group","all");if(!g.equals("all")&&l.detail.contains(" группа:")){for(String part:l.detail.split(" · "))if(part.startsWith(g+" группа:")){l.detail=part;break;}}out.add(l);}}catch(Exception ignored){}Collections.sort(out,(a,b)->Integer.compare(a.start,b.start));return out;}
 private static PendingIntent alarm(Context c){return PendingIntent.getBroadcast(c,17,new Intent(c,Refresh.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 public static void refreshAll(Context c){AppWidgetManager manager=AppWidgetManager.getInstance(c);JSONObject state=load(c);Calendar d=Calendar.getInstance();ArrayList<Lesson> lessons=today(state,d);int now=d.get(Calendar.HOUR_OF_DAY)*60+d.get(Calendar.MINUTE),sec=d.get(Calendar.SECOND);Lesson current=null,next=null;int done=0;for(Lesson l:lessons){if(now>=l.end)done++;if(now>=l.start&&now<l.end)current=l;if(next==null&&now<l.start)next=l;}
 JSONObject theme=state.optJSONObject("theme");String mode=theme==null?"glass":theme.optString("mode","glass");int bg=R.drawable.widget_glass,fg=Color.WHITE,accent=Color.rgb(201,177,255);switch(mode){case"light":bg=R.drawable.widget_light;fg=Color.rgb(37,30,55);accent=Color.rgb(94,63,178);break;case"dark":bg=R.drawable.widget_dark;break;case"standoff":bg=R.drawable.widget_standoff;accent=Color.rgb(255,193,124);break;case"fortnite":bg=R.drawable.widget_fortnite;accent=Color.rgb(255,237,115);break;}
 boolean any=false;PendingIntent open=PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
 for(int k=0;k<TYPES.length;k++){int[] ids=manager.getAppWidgetIds(new ComponentName(c,TYPES[k]));if(ids.length==0)continue;any=true;RemoteViews v=new RemoteViews(c.getPackageName(),LAYOUT[k]);v.setInt(R.id.root,"setBackgroundResource",bg);v.setOnClickPendingIntent(R.id.root,open);v.setTextViewText(R.id.header,"AX · "+state.optString("className","7В")+" · "+NAMES[k]);v.setTextColor(R.id.header,accent);v.setTextColor(R.id.title,fg);v.setTextColor(R.id.value,k==2?fg:accent);v.setTextColor(R.id.footer,fg);String title="",value="",footer="";
 if(k==0){int target=current!=null?current.end:next!=null?next.start:-1;title=current!=null?current.name:next!=null?(done>0?"Перемена":"До начала уроков"):lessons.isEmpty()?"Нет уроков":"Уроки закончились";footer=current!=null?"До конца урока":next!=null?"До следующего урока":"Можно отдохнуть";v.setViewVisibility(R.id.clock,target<0?View.GONE:View.VISIBLE);v.setViewVisibility(R.id.value,target<0?View.VISIBLE:View.GONE);v.setTextColor(R.id.clock,accent);if(target>=0){long remaining=(target-now)*60000L-sec*1000L-d.get(Calendar.MILLISECOND);v.setChronometerCountDown(R.id.clock,true);v.setChronometer(R.id.clock,SystemClock.elapsedRealtime()+Math.max(0,remaining),null,true);}else{v.setChronometer(R.id.clock,SystemClock.elapsedRealtime(),null,false);value="—";}}
 if(k==1){title=next==null?"Больше нет уроков":next.name;value=next==null?"—":next.time;footer=next==null?"Сегодня":next.detail;}
 if(k==2){title=state.optString("className","7В")+" · "+new java.text.SimpleDateFormat("dd.MM",Locale.ROOT).format(d.getTime());StringBuilder b=new StringBuilder();for(Lesson l:lessons){if(b.length()>0)b.append('\n');b.append(l.time).append(l==current?"  ▸  ":"   ").append(l.name);}value=lessons.isEmpty()?"Нет уроков сегодня":b.toString();footer=lessons.size()+" уроков";}
 if(k==3){title="Завершено уроков";value=done+" / "+lessons.size();v.setProgressBar(R.id.progress,Math.max(1,lessons.size()),done,false);int left=lessons.size()-done;int rem=left==0?0:Math.max(0,lessons.get(lessons.size()-1).end-now);footer=left==0?"Свободное время":"Осталось "+left+" · "+rem/60+" ч "+rem%60+" мин";}
 v.setTextViewText(R.id.title,title);v.setTextViewText(R.id.value,value);v.setTextViewText(R.id.footer,footer);manager.updateAppWidget(ids,v);}
 AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);if(am!=null){PendingIntent p=alarm(c);am.cancel(p);if(any){long when=System.currentTimeMillis()+60000L-(System.currentTimeMillis()%60000L);am.setAndAllowWhileIdle(AlarmManager.RTC,when,p);}}
 }
}
