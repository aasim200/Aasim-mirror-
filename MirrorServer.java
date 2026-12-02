package com.aasimmirror.app;

import android.content.Context;
import fi.iki.elonen.NanoHTTPD;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class MirrorServer extends NanoHTTPD {
    private final Context context; private final File slidesDir;
    private static volatile byte[] latestFrame;
    private JSONObject state=new JSONObject(); private final JSONArray slides=new JSONArray();
    public static void setLatestFrame(byte[] b){latestFrame=b;}
    public MirrorServer(Context c)throws IOException{
        super("0.0.0.0",8765);context=c;slidesDir=new File(c.getFilesDir(),"slides");slidesDir.mkdirs();
        try{state.put("mode","mirror");state.put("text","Aasim Mirror");state.put("interval",5);state.put("version",1);}catch(Exception ignored){}
        File[] fs=slidesDir.listFiles();if(fs!=null){Arrays.sort(fs);for(File f:fs)if(f.isFile())slides.put(f.getName());}
    }
    private String body(IHTTPSession s)throws Exception{
        int len=Integer.parseInt(s.getHeaders().getOrDefault("content-length","0"));
        if(len>12*1024*1024)throw new IOException("Payload too large");
        byte[] b=new byte[len];new DataInputStream(s.getInputStream()).readFully(b);return new String(b,StandardCharsets.UTF_8);
    }
    @Override public Response serve(IHTTPSession s){
        String u=s.getUri();
        try{
            if(u.equals("/")||u.equals("/control.html"))return asset("control.html","text/html");
            if(u.equals("/screen"))return asset("screen.html","text/html");
            if(u.equals("/api/state")){
                JSONObject o; synchronized(this){o=new JSONObject(state.toString());o.put("slides",new JSONArray(slides.toString()));}
                o.put("mirroring",latestFrame!=null);
                return newFixedLengthResponse(Response.Status.OK,"application/json",o.toString());
            }
            if(u.equals("/api/frame.jpg")){
                byte[] f=latestFrame;
                if(f==null)return newFixedLengthResponse(Response.Status.NO_CONTENT,"image/jpeg","");
                return newFixedLengthResponse(Response.Status.OK,"image/jpeg",new ByteArrayInputStream(f),f.length);
            }
            if(u.equals("/api/action")&&s.getMethod()==Method.POST){
                JSONObject in=new JSONObject(body(s));
                synchronized(this){
                    if(in.has("mode"))state.put("mode",in.getString("mode"));
                    if(in.has("text"))state.put("text",in.getString("text"));
                    if(in.has("interval"))state.put("interval",Math.max(2,Math.min(120,in.getInt("interval"))));
                    state.put("version",state.optInt("version",0)+1);
                }
                return ok();
            }
            if(u.equals("/api/upload")&&s.getMethod()==Method.POST){
                JSONObject in=new JSONObject(body(s));String d=in.getString("data");String name=in.optString("name","image.jpg").toLowerCase(Locale.ROOT);
                String ext=name.endsWith(".png")?"png":name.endsWith(".webp")?"webp":"jpg";
                byte[] b=android.util.Base64.decode(d.substring(d.indexOf(",")+1),android.util.Base64.DEFAULT);
                if(b.length>8*1024*1024)return newFixedLengthResponse(Response.Status.BAD_REQUEST,"text/plain","Max image size is 8MB");
                String fn="photo_"+System.currentTimeMillis()+"."+ext;
                try(FileOutputStream out=new FileOutputStream(new File(slidesDir,fn))){out.write(b);}
                synchronized(this){slides.put(fn);state.put("version",state.optInt("version",0)+1);}
                return ok();
            }
            if(u.startsWith("/slides/")){
                String fn=u.substring(8).replaceAll("[^A-Za-z0-9_.-]","");File f=new File(slidesDir,fn);
                if(!f.exists())return newFixedLengthResponse(Response.Status.NOT_FOUND,"text/plain","Not found");
                String mime=fn.endsWith(".png")?"image/png":fn.endsWith(".webp")?"image/webp":"image/jpeg";
                return newChunkedResponse(Response.Status.OK,mime,new FileInputStream(f));
            }
            return newFixedLengthResponse(Response.Status.NOT_FOUND,"text/plain","Not found");
        }catch(Exception e){return newFixedLengthResponse(Response.Status.INTERNAL_ERROR,"text/plain",e.toString());}
    }
    private Response ok(){return newFixedLengthResponse(Response.Status.OK,"application/json","{\"ok\":true}");}
    private Response asset(String n,String mime)throws IOException{return newChunkedResponse(Response.Status.OK,mime,context.getAssets().open(n));}
}
