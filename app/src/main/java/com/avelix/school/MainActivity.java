package com.avelix.school;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.webkit.*;
import android.graphics.Color;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
public class MainActivity extends Activity {
 private WebView web; private ValueCallback<Uri[]> chooser; private String backup;
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(Color.rgb(19,15,32));getWindow().setNavigationBarColor(Color.rgb(19,15,32));
 web=new WebView(this);web.setBackgroundColor(Color.rgb(19,15,32));setContentView(web);
 WebSettings settings=web.getSettings();settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);settings.setAllowFileAccess(false);settings.setAllowContentAccess(true);settings.setAllowFileAccessFromFileURLs(false);settings.setAllowUniversalAccessFromFileURLs(false);settings.setBlockNetworkLoads(true);
 web.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return !r.getUrl().toString().equals("file:///android_asset/index.html");}});
 web.setWebChromeClient(new WebChromeClient(){@Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> c,FileChooserParams p){if(chooser!=null)chooser.onReceiveValue(null);chooser=c;try{startActivityForResult(p.createIntent(),11);}catch(Exception e){chooser.onReceiveValue(null);chooser=null;}return true;}});
 web.addJavascriptInterface(new Bridge(),"AvelixNative");web.loadUrl("file:///android_asset/index.html");Widgets.refreshAll(this);}
 @Override public void onBackPressed(){web.evaluateJavascript("window.avelixBack && window.avelixBack()", result->{if(!"true".equals(result))super.onBackPressed();});}
 @Override protected void onResume(){super.onResume();Widgets.refreshAll(this);}
 public class Bridge {
 @JavascriptInterface public String loadState(){return getSharedPreferences("avelix",0).getString("state","");}
 @JavascriptInterface public void saveState(String s){if(s==null||s.length()>3200000)return;try{new org.json.JSONObject(s);if(!s.equals(loadState())){getSharedPreferences("avelix",0).edit().putString("state",s).apply();runOnUiThread(()->Widgets.refreshAll(MainActivity.this));}}catch(Exception ignored){}}
 @JavascriptInterface public void exportSchedule(String s){exportJson(s,"Avelix-schedule.json");}
 @JavascriptInterface public void exportBackup(String s){exportJson(s,"Avelix-backup.json");}
 private void exportJson(String s,String name){if(s==null||s.length()>3200000)return;runOnUiThread(()->{backup=s;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/json");i.putExtra(Intent.EXTRA_TITLE,name);try{startActivityForResult(i,12);}catch(Exception e){backup=null;}});}
 }
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==11&&chooser!=null){chooser.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result,data));chooser=null;}if(request==12){if(result==RESULT_OK&&data!=null&&data.getData()!=null&&backup!=null){try(OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out!=null)out.write(backup.getBytes(StandardCharsets.UTF_8));}catch(Exception ignored){}}backup=null;}}
}
