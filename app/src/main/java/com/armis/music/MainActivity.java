package com.armis.music;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import androidx.media3.common.*;
import androidx.media3.session.*;
import androidx.media3.session.MediaController;
import com.google.common.util.concurrent.ListenableFuture;
import java.util.*;
import java.util.concurrent.*;

@androidx.annotation.OptIn(markerClass = androidx.media3.common.util.UnstableApi.class)
public final class MainActivity extends Activity {
    private static final int BG=0xff101413, PANEL=0xff202825, GREEN=0xff55d69a, WHITE=0xfff3f6f4, MUTED=0xffaebcb5;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final ExecutorService network=Executors.newFixedThreadPool(2);
    private Library library; private LinearLayout content, results, tabs;
    private TextView status, now, elapsed; private Button play, shuffle, repeat;
    private SeekBar seek; private EditText search; private MediaController controller;
    private ListenableFuture<MediaController> future;
    private int request=0; private boolean dragging=false, destroyed=false;
    private String page="Home", query="", lastError="";
    private List<Track> displayed=new ArrayList<>();
    private final Runnable ticker=new Runnable(){public void run(){if(!destroyed){updatePlayer();handler.postDelayed(this,1000);}}};
    private final Player.Listener listener=new Player.Listener(){
        @Override public void onEvents(Player p, Player.Events e){updatePlayer();}
        @Override public void onPlayerError(PlaybackException e){lastError="Playback unavailable ("+e.getErrorCodeName()+"). Try another source or Retry.";updatePlayer();toast(lastError);}
        @Override public void onMediaItemTransition(MediaItem item,int reason){lastError="";updatePlayer();}
    };
    @Override public void onCreate(Bundle state){super.onCreate(state); library=new Library(this);createUi();show("Home");}
    @Override protected void onStart(){super.onStart();
        SessionToken token=new SessionToken(this,new ComponentName(this,PlaybackService.class));
        final ListenableFuture<MediaController> f=new MediaController.Builder(this,token).buildAsync(); future=f;
        f.addListener(()->{if(future!=f||destroyed)return;try{controller=f.get();controller.addListener(listener);updatePlayer();}catch(Exception ex){toast("Could not connect to player.");}},getMainExecutorCompat());
        handler.post(ticker);
    }
    private Executor getMainExecutorCompat(){return command->handler.post(command);}
    @Override protected void onStop(){handler.removeCallbacks(ticker);if(controller!=null){controller.removeListener(listener);controller=null;}if(future!=null){MediaController.releaseFuture(future);future=null;}super.onStop();}
    @Override protected void onDestroy(){destroyed=true;request++;network.shutdownNow();handler.removeCallbacksAndMessages(null);super.onDestroy();}
    private int dp(float x){return (int)(getResources().getDisplayMetrics().density*x+.5f);}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private Button button(String s,Runnable action){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(13);b.setTextColor(WHITE);b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(5),0,dp(5),0);b.setBackgroundTintList(ColorStateList.valueOf(PANEL));b.setOnClickListener(v->action.run());return b;}
    private void weighted(LinearLayout r,View v){r.addView(v,new LinearLayout.LayoutParams(0,dp(48),1));}
    private void createUi(){
        LinearLayout root=column();root.setBackgroundColor(BG);root.setPadding(dp(12),dp(8),dp(12),dp(8));
        if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars());v.setPadding(dp(12)+bars.left,dp(8)+bars.top,dp(12)+bars.right,dp(8)+bars.bottom);return insets;});
        setContentView(root);
        LinearLayout header=row();TextView logo=text("ARMIS MUSIC",23,GREEN);logo.setTypeface(null,Typeface.BOLD);header.addView(logo,new LinearLayout.LayoutParams(0,dp(48),1));logo.setGravity(Gravity.CENTER_VERTICAL);header.addView(button("Settings",this::settings));root.addView(header);
        tabs=row();root.addView(tabs);for(String name:new String[]{"Home","Search","Library"})weighted(tabs,button(name,()->show(name)));
        content=column();root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout player=column();player.setBackground(bg(PANEL,12));player.setPadding(dp(10),dp(8),dp(10),dp(6));
        now=text("Nothing playing",15,WHITE);now.setMaxLines(3);player.addView(now);
        seek=new SeekBar(this);seek.setMax(1000);seek.setContentDescription("Playback position");player.addView(seek);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){dragging=true;}public void onStopTrackingTouch(SeekBar s){if(controller!=null&&controller.getDuration()>0&&controller.getDuration()!=C.TIME_UNSET)controller.seekTo(controller.getDuration()*s.getProgress()/1000);dragging=false;}public void onProgressChanged(SeekBar s,int p,boolean fromUser){}});
        elapsed=text("0:00 / 0:00",12,MUTED);player.addView(elapsed);
        LinearLayout r=row();weighted(r,button("Prev",()->{if(ready())controller.seekToPrevious();}));play=button("Play",()->{if(!ready())return;if(controller.getMediaItemCount()==0){toast("Choose a track first");return;}if(controller.isPlaying()||(controller.getPlayWhenReady()&&controller.getPlaybackState()==Player.STATE_BUFFERING))controller.pause();else{if(controller.getPlaybackState()==Player.STATE_IDLE)controller.prepare();if(controller.getPlaybackState()==Player.STATE_ENDED)controller.seekToDefaultPosition();controller.play();}});weighted(r,play);weighted(r,button("Next",()->{if(ready())controller.seekToNext();}));player.addView(r);
        LinearLayout modes=row();shuffle=button("Shuffle off",()->{if(ready())controller.setShuffleModeEnabled(!controller.getShuffleModeEnabled());});weighted(modes,shuffle);repeat=button("Repeat off",()->{if(ready())controller.setRepeatMode((controller.getRepeatMode()+1)%3);});weighted(modes,repeat);weighted(modes,button("Queue",this::queue));weighted(modes,button("Retry",()->{if(ready()&&controller.getMediaItemCount()>0){lastError="";controller.prepare();controller.play();}}));player.addView(modes);root.addView(player);
    }
    private boolean ready(){if(controller==null){toast("Player connecting; try again");return false;}return true;}
    private void show(String name){page=name;request++;content.removeAllViews();
        for(int i=0;i<tabs.getChildCount();i++)((Button)tabs.getChildAt(i)).setTextColor(name.equals(new String[]{"Home","Search","Library"}[i])?GREEN:WHITE);
        if(name.equals("Search")){
            LinearLayout bar=row();search=new EditText(this);search.setSingleLine(true);search.setText(query);search.setHint("Song or artist");search.setTextColor(WHITE);search.setTextSize(16);search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);bar.addView(search,new LinearLayout.LayoutParams(0,dp(52),1));bar.addView(button("Go",this::searchNow));content.addView(bar);search.setOnEditorActionListener((v,a,event)->{if(a==android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH){searchNow();return true;}return false;});
        }else{
            TextView heading=text(name.equals("Home")?"Discover music":"Your library",22,WHITE);heading.setTypeface(null,Typeface.BOLD);heading.setPadding(0,dp(10),0,dp(8));content.addView(heading);
            LinearLayout r=row();if(name.equals("Home")){weighted(r,button("Trending",()->load("")));weighted(r,button("Recently played",()->{request++;render(library.get("recent"),"Recently played");}));}else{weighted(r,button("Liked",()->render(library.get("liked"),"Liked songs")));weighted(r,button("Local files",()->render(library.get("local"),"Local files")));weighted(r,button("Import",this::importAudio));}content.addView(r);
        }
        status=text("",13,MUTED);status.setPadding(0,dp(6),0,dp(6));content.addView(status);
        ScrollView scroll=new ScrollView(this);results=column();scroll.addView(results);content.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(name.equals("Home"))load("");else if(name.equals("Library"))render(library.get("liked"),"Liked songs");else if(!query.isEmpty())load(query);else render(Collections.emptyList(),"Search online or imported music.");
    }
    private void searchNow(){query=search.getText().toString().trim();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(search.getWindowToken(),0);if(query.isEmpty()){request++;render(Collections.emptyList(),"Enter a song or artist.");}else load(query);}
    private void load(String q){
        final int ticket=++request;final String client=library.clientId();final List<Track> local=q.isEmpty()?Collections.emptyList():Catalog.matching(library.get("local"),q);
        render(local,"Searching sources…");
        final List<Track> accumulated=new ArrayList<>(local);final List<String> messages=new ArrayList<>(); final int[] pending={client.isEmpty()?1:2};
        if(client.isEmpty())messages.add("Jamendo not configured");
        network.execute(()->{try{List<Track> a=Providers.audius(q);handler.post(()->complete(ticket,accumulated,messages,pending,a,"Audius: "+a.size()));}catch(Exception e){handler.post(()->complete(ticket,accumulated,messages,pending,Collections.emptyList(),"Audius unavailable ("+e.getClass().getSimpleName()+")"));}});
        if(!client.isEmpty())network.execute(()->{try{List<Track> a=Providers.jamendo(q,client);handler.post(()->complete(ticket,accumulated,messages,pending,a,"Jamendo: "+a.size()));}catch(Exception e){handler.post(()->complete(ticket,accumulated,messages,pending,Collections.emptyList(),"Jamendo unavailable ("+e.getClass().getSimpleName()+")"));}});
    }
    private void complete(int ticket,List<Track>a,List<String>m,int[] pending,List<Track> newTracks,String message){if(destroyed||ticket!=request)return;a.addAll(newTracks);m.add(message);pending[0]--;render(Catalog.unique(a),String.join(" · ",m)+(pending[0]>0?" · searching…":""));}
    private void render(List<Track> tracks,String message){displayed=new ArrayList<>(tracks);status.setText(message+" · "+tracks.size()+" tracks");results.removeAllViews();if(tracks.isEmpty()){TextView empty=text("No tracks to display. Try a different search, configure Jamendo, or import music you own.",15,MUTED);empty.setPadding(dp(4),dp(12),dp(4),0);results.addView(empty);return;}
        for(int i=0;i<tracks.size();i++){final int index=i;Track t=tracks.get(i);LinearLayout line=row();line.setPadding(0,dp(4),0,dp(4));LinearLayout label=column();TextView title=text(t.title,16,WHITE);title.setMaxLines(2);label.addView(title);label.addView(text(t.artist+" · "+t.provider+(t.durationSeconds>0?" · "+time(t.durationSeconds*1000):""),12,MUTED));label.setMinimumHeight(dp(54));label.setGravity(Gravity.CENTER_VERTICAL);label.setContentDescription("Play "+t.title+" by "+t.artist);label.setOnClickListener(v->start(tracks,index));line.addView(label,new LinearLayout.LayoutParams(0,-2,1));Button like=button(library.contains("liked",t)?"♥":"♡",()->{library.toggle("liked",t);if(page.equals("Library")&&status.getText().toString().startsWith("Liked songs"))render(library.get("liked"),"Liked songs");else render(displayed,status.getText().toString().replaceFirst(" · \\d+ tracks$",""));});like.setContentDescription("Toggle like for "+t.title);line.addView(like,new LinearLayout.LayoutParams(dp(46),dp(48)));Button add=button("+",()->{if(ready()){controller.addMediaItem(item(t));toast("Added to queue");}});add.setContentDescription("Queue "+t.title);line.addView(add,new LinearLayout.LayoutParams(dp(42),dp(48)));results.addView(line);View sep=new View(this);sep.setBackgroundColor(0xff29332f);results.addView(sep,new LinearLayout.LayoutParams(-1,dp(1)));}
    }
    private MediaItem item(Track t){Bundle extras=new Bundle();extras.putString("provider",t.provider);extras.putString("id",t.id);extras.putString("audio",t.audio);extras.putLong("duration",t.durationSeconds);return new MediaItem.Builder().setMediaId(t.key()).setUri(t.audio).setRequestMetadata(new MediaItem.RequestMetadata.Builder().setMediaUri(Uri.parse(t.audio)).build()).setMediaMetadata(new MediaMetadata.Builder().setTitle(t.title).setArtist(t.artist).setExtras(extras).build()).build();}
    private Track fromItem(MediaItem item){try{MediaMetadata m=item.mediaMetadata;Bundle b=m.extras;if(b==null)return null;return new Track(b.getString("provider"),b.getString("id"),String.valueOf(m.title),String.valueOf(m.artist),b.getString("audio"),b.getLong("duration"));}catch(Exception e){return null;}}
    private void start(List<Track> tracks,int index){if(!ready())return;List<MediaItem> items=new ArrayList<>();for(Track t:tracks)items.add(item(t));lastError="";controller.setMediaItems(items,index,0);controller.prepare();controller.play();}
    private void updatePlayer(){if(controller==null){play.setText("Play");return;}MediaItem item=controller.getCurrentMediaItem();String title=item==null?"Nothing playing":String.valueOf(item.mediaMetadata.title)+" — "+String.valueOf(item.mediaMetadata.artist);now.setText(title+(lastError.isEmpty()?(controller.getPlaybackState()==Player.STATE_BUFFERING?"\nBuffering…":""):"\n"+lastError));play.setText(controller.getPlayWhenReady()&&controller.getPlaybackState()!=Player.STATE_ENDED&&controller.getPlaybackState()!=Player.STATE_IDLE?"Pause":"Play");long d=controller.getDuration(),p=controller.getCurrentPosition();if(!dragging)seek.setProgress(d>0&&d!=C.TIME_UNSET?(int)Math.min(1000,p*1000/d):0);seek.setEnabled(d>0&&d!=C.TIME_UNSET);elapsed.setText(time(p)+" / "+time(d));shuffle.setText(controller.getShuffleModeEnabled()?"Shuffle on":"Shuffle off");repeat.setText(controller.getRepeatMode()==Player.REPEAT_MODE_ONE?"Repeat one":controller.getRepeatMode()==Player.REPEAT_MODE_ALL?"Repeat all":"Repeat off");}
    private String time(long ms){if(ms<0)return "0:00";long s=ms/1000;return String.format(Locale.ROOT,"%d:%02d",s/60,s%60);}
    private void queue(){if(!ready())return;int n=controller.getMediaItemCount();if(n==0){toast("Queue is empty");return;}String[] entries=new String[n];for(int i=0;i<n;i++)entries[i]=(i==controller.getCurrentMediaItemIndex()?"▶ ":"")+controller.getMediaItemAt(i).mediaMetadata.title;new AlertDialog.Builder(this).setTitle("Playback queue").setItems(entries,(d,i)->{if(ready()&&i<controller.getMediaItemCount()){controller.seekToDefaultPosition(i);controller.prepare();controller.play();}}).setNegativeButton("Close",null).setNeutralButton("Clear",(d,w)->{if(ready()){controller.stop();controller.clearMediaItems();}}).show();}
    private void settings(){EditText input=new EditText(this);input.setSingleLine(true);input.setHint("Jamendo client ID (optional)");input.setText(library.clientId());LinearLayout pane=column();pane.setPadding(dp(20),0,dp(20),0);pane.addView(text("Audius uses public API access. Enter your own Jamendo application client ID to enable its catalogue. Search terms are sent directly to enabled providers. No account or audio downloads are required.\n\nCreate a client ID at devportal.jamendo.com.",14,MUTED));pane.addView(input);new AlertDialog.Builder(this).setTitle("Music sources").setView(pane).setPositiveButton("Save",(d,w)->{library.clientId(input.getText().toString().trim());show(page);}).setNegativeButton("Cancel",null).show();}
    private void importAudio(){Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("audio/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(intent,41);}
    @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(req!=41||result!=RESULT_OK||data==null)return;List<Uri> uris=new ArrayList<>();if(data.getClipData()!=null)for(int i=0;i<data.getClipData().getItemCount();i++)uris.add(data.getClipData().getItemAt(i).getUri());else if(data.getData()!=null)uris.add(data.getData());int count=0;for(Uri uri:uris){try{getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);String name=uri.getLastPathSegment();try(Cursor c=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())name=c.getString(0);}if(name==null||name.trim().isEmpty())name="Local audio";library.add("local",new Track("Local",uri.toString(),name,"Local file",uri.toString(),0));count++;}catch(Exception ignored){}}show("Library");render(library.get("local"),"Imported "+count+" of "+uris.size()+" files");}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}
