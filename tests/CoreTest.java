import com.armis.music.*;
import java.util.*;
public class CoreTest {
    private static int count=0;
    private static void check(boolean b,String msg){count++;if(!b)throw new AssertionError(msg);}
    public static void main(String[] args){
        Track a=new Track("Audius","A1","Night Drive","Artist One","https://api.audius.co/v1/tracks/A1/stream?app_name=ArmisMusic",240);
        Track b=new Track("Jamendo","A1","Night Drive","Artist Two","https://example.org/audio.mp3",200);
        Track c=new Track("Local","local","Morning","Local file","content://provider/document/123",-1);
        check(!a.key().equals(b.key()),"provider-qualified key");
        check(Catalog.unique(Arrays.asList(a,a,b,c)).size()==3,"dedup only within provider");
        check(Catalog.matching(Arrays.asList(a,b,c),"NIGHT one").equals(Arrays.asList(a)),"case-insensitive multiword match");
        check(Catalog.matching(Arrays.asList(a,b,c),"not present").isEmpty(),"no match");
        check(Catalog.matching(Arrays.asList(a,b,c)," ").size()==3,"blank query");
        check(c.durationSeconds==0,"negative duration normalized");
        check(!Track.validSource("Audius","https://evil.com/v1/tracks/A1/stream"),"wrong host");
        check(!Track.validSource("Audius","https://api.audius.co/v1/tracks/A1/download"),"reject download endpoint");
        check(!Track.validSource("Jamendo","http://example.org/audio.mp3"),"reject HTTP");
        check(!Track.validSource("Jamendo","file:///etc/passwd"),"reject file scheme");
        check(!Track.validSource("Local","https://example.org/a"),"reject remote local source");
        check(!Track.validSource("Other","https://example.org/a"),"reject unknown provider");
        check(!Track.validSource("Jamendo","https://user@example.org/a"),"reject embedded credentials");
        check(!Track.validSource("Local","content:/abc"),"reject invalid content URI");
        check(Track.validSource("Local","content://provider/a"),"accept local content URI");
        try{new Track("Audius","","Title","Artist",a.audio,10);throw new AssertionError("empty id accepted");}catch(IllegalArgumentException expected){count++;}
        System.out.println(count+" core assertions passed.");
    }
}
