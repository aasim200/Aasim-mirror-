package com.aasimmirror.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.text.format.Formatter;
import android.webkit.*;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int CAPTURE_REQUEST = 4107;
    private WebView web;
    private MirrorServer server;
    private MediaProjectionManager projectionManager;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        projectionManager=(MediaProjectionManager)getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        try { server=new MirrorServer(this); server.start(); }
        catch(Exception e){ Toast.makeText(this,"Local server error: "+e.getMessage(),Toast.LENGTH_LONG).show(); }
        web=new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient());
        web.addJavascriptInterface(new Bridge(), "Aasim");
        setContentView(web);
        web.loadUrl("http://127.0.0.1:8765/control.html");
    }
    class Bridge {
        @JavascriptInterface public String ip(){
            try { WifiManager wm=(WifiManager)getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                return Formatter.formatIpAddress(wm.getConnectionInfo().getIpAddress()); }
            catch(Exception e){return "Connect phone to Wi-Fi";}
        }
        @JavascriptInterface public void requestScreenCapture(){
            runOnUiThread(()->startActivityForResult(projectionManager.createScreenCaptureIntent(),CAPTURE_REQUEST));
        }
        @JavascriptInterface public void stopCapture(){
            runOnUiThread(()->{stopService(new Intent(MainActivity.this, CaptureService.class));});
        }
    }
    @Override protected void onActivityResult(int req,int res,Intent data){
        super.onActivityResult(req,res,data);
        if(req==CAPTURE_REQUEST){
            if(res==RESULT_OK && data!=null){
                Intent i=new Intent(this,CaptureService.class);
                i.putExtra("resultCode",res); i.putExtra("data",data);
                if(android.os.Build.VERSION.SDK_INT>=26) startForegroundService(i); else startService(i);
                Toast.makeText(this,"Screen capture started",Toast.LENGTH_SHORT).show();
            } else Toast.makeText(this,"Screen capture permission was not granted",Toast.LENGTH_LONG).show();
        }
    }
    @Override protected void onDestroy(){ if(server!=null)server.stop(); super.onDestroy(); }
}
