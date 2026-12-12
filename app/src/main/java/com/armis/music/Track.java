package com.armis.music;

import java.net.URI;
import java.util.Objects;

/** Source identity is deliberately separate from title/artist metadata. */
public final class Track {
    public final String provider, id, title, artist, audio;
    public final long durationSeconds;
    public Track(String provider, String id, String title, String artist, String audio, long durationSeconds) {
        this.provider = Objects.requireNonNull(provider);
        this.id = Objects.requireNonNull(id);
        this.title = Objects.requireNonNull(title);
        this.artist = Objects.requireNonNull(artist);
        this.audio = Objects.requireNonNull(audio);
        this.durationSeconds = Math.max(0, durationSeconds);
        if (id.trim().isEmpty() || title.trim().isEmpty() || !validSource(provider,audio)) throw new IllegalArgumentException("Invalid track source");
    }
    public String key() { return provider + ":" + id; }
    public static boolean validSource(String provider, String audio) {
        try {
            URI uri = URI.create(audio);
            if ("Local".equals(provider)) return "content".equals(uri.getScheme()) && uri.getAuthority()!=null;
            if (!"https".equals(uri.getScheme()) || uri.getHost()==null || uri.getUserInfo()!=null) return false;
            if ("Audius".equals(provider)) return "api.audius.co".equalsIgnoreCase(uri.getHost()) && uri.getPath().matches("/v1/tracks/[A-Za-z0-9]+/stream");
            return "Jamendo".equals(provider);
        } catch (RuntimeException e) { return false; }
    }
}
