package com.armis.music;

import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class Providers {
    private static String encode(String s) throws Exception { return URLEncoder.encode(s,"UTF-8"); }
    static JSONObject get(String url) throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        c.setConnectTimeout(8000); c.setReadTimeout(10000); c.setInstanceFollowRedirects(false);
        c.setRequestProperty("Accept","application/json"); c.setRequestProperty("User-Agent","ArmisMusic/0.1.0");
        try {
            int status=c.getResponseCode();
            if(status!=200) throw new IOException("HTTP "+status);
            try(InputStream in=c.getInputStream(); ByteArrayOutputStream out=new ByteArrayOutputStream()) {
                byte[] b=new byte[8192]; int n;
                while((n=in.read(b))!=-1) { if(out.size()+n>2_000_000) throw new IOException("Response too large"); out.write(b,0,n); }
                return new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));
            }
        } finally { c.disconnect(); }
    }
    static List<Track> audius(String q) throws Exception {
        JSONObject root=get("https://api.audius.co/v1/tracks/"+(q.isEmpty()?"trending?limit=20":"search?limit=30&query="+encode(q))+"&app_name=ArmisMusic");
        return parseAudius(root);
    }
    static List<Track> parseAudius(JSONObject root) throws JSONException {
        JSONArray a=root.getJSONArray("data"); List<Track> out=new ArrayList<>();
        for(int i=0;i<a.length();i++) {
            JSONObject t=a.optJSONObject(i); if(t==null) continue;
            if(t.optBoolean("is_stream_gated",false)||t.optBoolean("is_unlisted",false)||t.optBoolean("is_delete",false)||!t.optBoolean("is_streamable",true)||t.optBoolean("is_preview",false)) continue;
            String id=t.optString("id",""); if(!id.matches("[A-Za-z0-9]+")) continue;
            JSONObject u=t.optJSONObject("user");
            try { out.add(new Track("Audius",id,t.optString("title",""),u==null?"Unknown artist":u.optString("name","Unknown artist"),"https://api.audius.co/v1/tracks/"+id+"/stream?app_name=ArmisMusic",t.optLong("duration"))); } catch(IllegalArgumentException ignored) {}
        }
        return out;
    }
    static List<Track> jamendo(String q,String clientId) throws Exception {
        if(clientId.trim().isEmpty()) return Collections.emptyList();
        return parseJamendo(get("https://api.jamendo.com/v3.0/tracks/?client_id="+encode(clientId)+"&format=json&limit=30&audioformat=mp32&"+(q.isEmpty()?"order=popularity_week":"search="+encode(q))));
    }
    static List<Track> parseJamendo(JSONObject root) throws JSONException {
        JSONObject h=root.getJSONObject("headers"); if(!"success".equals(h.optString("status"))) throw new JSONException("Jamendo rejected request");
        JSONArray a=root.getJSONArray("results"); List<Track> out=new ArrayList<>();
        for(int i=0;i<a.length();i++) {
            JSONObject t=a.optJSONObject(i); if(t==null) continue;
            try { out.add(new Track("Jamendo",t.optString("id",""),t.optString("name",""),t.optString("artist_name","Unknown artist"),t.optString("audio",""),t.optLong("duration"))); } catch(IllegalArgumentException ignored) {}
        } return out;
    }
}
