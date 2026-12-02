package com.aasimmirror.app;

import android.app.*;
import android.content.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;

public class CaptureService extends Service {
    private MediaProjection projection;
    private VirtualDisplay display;
    private ImageReader reader;
    private HandlerThread thread;
    private Handler handler;
    private int density;
    @Override public void onCreate(){
        super.onCreate();
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel ch=new NotificationChannel("aasim_capture","Aasim Mirror capture",NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
            Notification n=new Notification.Builder(this,"aasim_capture").setContentTitle("Aasim Mirror is sharing your screen").setSmallIcon(android.R.drawable.ic_menu_view).build();
            startForeground(42,n);
        }
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent==null)return START_NOT_STICKY;
        int code=intent.getIntExtra("resultCode",Activity.RESULT_CANCELED);
        Intent data=intent.getParcelableExtra("data");
        if(data==null){stopSelf();return START_NOT_STICKY;}
        try{
            MediaProjectionManager m=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
            projection=m.getMediaProjection(code,data);
            android.util.DisplayMetrics dm=getResources().getDisplayMetrics();
            int w=Math.min(dm.widthPixels,1280), h=(int)(w*(dm.heightPixels/(float)dm.widthPixels));
            density=dm.densityDpi;
            reader=ImageReader.newInstance(w,h, android.graphics.PixelFormat.RGBA_8888,2);
            thread=new HandlerThread("AasimFrameCapture");thread.start();handler=new Handler(thread.getLooper());
            reader.setOnImageAvailableListener(r->{
                Image image=null;
                try{
                    image=r.acquireLatestImage(); if(image==null)return;
                    Image.Plane plane=image.getPlanes()[0]; ByteBuffer buf=plane.getBuffer();
                    int pixelStride=plane.getPixelStride(), rowStride=plane.getRowStride();
                    int rowPadding=rowStride-pixelStride*w;
                    android.graphics.Bitmap bmp=android.graphics.Bitmap.createBitmap(w+rowPadding/pixelStride,h,android.graphics.Bitmap.Config.ARGB_8888);
                    bmp.copyPixelsFromBuffer(buf);
                    android.graphics.Bitmap cropped=android.graphics.Bitmap.createBitmap(bmp,0,0,w,h);
                    ByteArrayOutputStream out=new ByteArrayOutputStream();
                    cropped.compress(android.graphics.Bitmap.CompressFormat.JPEG,65,out);
                    MirrorServer.setLatestFrame(out.toByteArray());
                    bmp.recycle(); cropped.recycle(); out.close();
                }catch(Exception ignored){}finally{if(image!=null)image.close();}
            },handler);
            display=projection.createVirtualDisplay("AasimMirror",w,h,density,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,handler);
            projection.registerCallback(new MediaProjection.Callback(){@Override public void onStop(){stopSelf();}},handler);
        }catch(Exception e){stopSelf();}
        return START_NOT_STICKY;
    }
    @Override public void onDestroy(){
        if(display!=null)display.release(); if(reader!=null)reader.close();
        if(projection!=null)projection.stop(); if(thread!=null)thread.quitSafely();
        MirrorServer.setLatestFrame(null); super.onDestroy();
    }
    @Override public IBinder onBind(Intent i){return null;}
}
