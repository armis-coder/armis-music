package com.armis.music;

import java.util.*;

/** Pure Java orchestration rules, also exercised without Android. */
public final class Catalog {
    private Catalog() {}
    public static List<Track> unique(List<Track> tracks) {
        Map<String,Track> unique = new LinkedHashMap<>();
        for (Track t: tracks) unique.putIfAbsent(t.key(),t);
        return new ArrayList<>(unique.values());
    }
    public static List<Track> matching(List<Track> tracks, String query) {
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<Track> out = new ArrayList<>();
        for (Track t: tracks) {
            String text = (t.title+" "+t.artist).toLowerCase(Locale.ROOT);
            boolean all=true;
            for (String part:q.split("\\s+")) if (!text.contains(part)) { all=false; break; }
            if (all) out.add(t);
        }
        return out;
    }
}
