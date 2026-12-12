package com.armis.music;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Bundle;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import java.util.*;
import androidx.media3.common.*;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.session.*;

@androidx.annotation.OptIn(markerClass = androidx.media3.common.util.UnstableApi.class)
public final class PlaybackService extends MediaSessionService {
    private MediaSession session;
    @Override public void onCreate(){super.onCreate();
        ExoPlayer player=new ExoPlayer.Builder(this).build();
        player.setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),true);
        player.setHandleAudioBecomingNoisy(true);
        player.setWakeMode(C.WAKE_MODE_NETWORK);
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        final Library library=new Library(this);
        player.addListener(new Player.Listener(){
            @Override public void onMediaItemTransition(MediaItem item,int reason){
                if(item==null)return;
                try { Bundle b=item.mediaMetadata.extras; if(b==null)return;
                    library.add("recent",new Track(b.getString("provider"),b.getString("id"),String.valueOf(item.mediaMetadata.title),String.valueOf(item.mediaMetadata.artist),b.getString("audio"),b.getLong("duration")));
                } catch(RuntimeException ignored){}
            }
        });
        session=new MediaSession.Builder(this,player).setSessionActivity(open).setCallback(new MediaSession.Callback(){
            @Override public ListenableFuture<List<MediaItem>> onAddMediaItems(MediaSession session,MediaSession.ControllerInfo controller,List<MediaItem> items){
                if(!getPackageName().equals(controller.getPackageName()))return Futures.immediateFailedFuture(new SecurityException("Only Armis Music can supply audio sources"));
                List<MediaItem> resolved=new ArrayList<>();
                for(MediaItem item:items){
                    Bundle b=item.mediaMetadata.extras;
                    String source=b==null?null:b.getString("audio");
                    if(b==null||source==null||!Track.validSource(b.getString("provider"),source))return Futures.immediateFailedFuture(new IllegalArgumentException("Invalid audio source"));
                    resolved.add(item.buildUpon().setUri(source).build());
                }
                return Futures.immediateFuture(resolved);
            }
        }).build();
    }
    @Override public MediaSession onGetSession(MediaSession.ControllerInfo controllerInfo){return session;}
    @Override public void onDestroy(){if(session!=null){session.getPlayer().release();session.release();session=null;}super.onDestroy();}
}
