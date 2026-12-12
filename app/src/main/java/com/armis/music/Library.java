package com.armis.music;
import android.content.*;
import org.json.*;
import java.util.*;

final class Library {
    private final SharedPreferences prefs;
    Library(Context c) { prefs=c.getSharedPreferences("library",Context.MODE_PRIVATE); }
    String clientId(){return prefs.getString("jamendo", "");}
    void clientId(String id){prefs.edit().putString("jamendo",id).apply();}
    List<Track> get(String group) {
        List<Track> out=new ArrayList<>();
        try { JSONArray a=new JSONArray(prefs.getString(group,"[]"));
            for(int i=0;i<a.length();i++) { try { JSONObject t=a.getJSONObject(i); out.add(new Track(t.getString("provider"),t.getString("id"),t.getString("title"),t.getString("artist"),t.getString("audio"),t.getLong("duration"))); } catch(Exception ignored){} }
        } catch(JSONException ignored){} return out;
    }
    boolean contains(String group,Track t){for(Track x:get(group)) if(x.key().equals(t.key())) return true; return false;}
    void toggle(String group,Track t){List<Track> a=get(group); boolean removed=a.removeIf(x->x.key().equals(t.key())); if(!removed)a.add(0,t);save(group,a);}
    void add(String group,Track t){List<Track>a=get(group); a.removeIf(x->x.key().equals(t.key())); a.add(0,t); if("recent".equals(group)&&a.size()>100)a=a.subList(0,100);save(group,a);}
    private void save(String group,List<Track>a){JSONArray arr=new JSONArray();for(Track t:a){try{JSONObject j=new JSONObject();j.put("provider",t.provider);j.put("id",t.id);j.put("title",t.title);j.put("artist",t.artist);j.put("audio",t.audio);j.put("duration",t.durationSeconds);arr.put(j);}catch(JSONException ignored){}}prefs.edit().putString(group,arr.toString()).apply();}
}
