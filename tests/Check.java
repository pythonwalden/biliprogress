package cn.huangzhenyang.biliprogress;
import org.json.*;
public class Check {
    static int count;
    static void check(boolean ok){if(!ok)throw new AssertionError("case "+(count+1));count++;}
    public static void main(String[] args)throws Exception{
        Course c=Course.manual("示例\n60:00 A\n30:00 B\n1:30:00 C\n60:00 D");
        check(c.total(false)==14400);
        c.current().advance(4000);c.list.get(1).advance(1800);c.list.get(2).advance(2700);
        check(!c.list.get(2).advance(90));
        check(c.percent().equals("56.2%"));
        check(c.total(true)==8100);
        check(Course.load(c.save()).total(true)==8100);
        check(c.match("A",3600000)==0);
        check(c.match("A",3400000)==-1);
        check(Course.manual("T\n1:00 A\n1:00 A").match("A",60000)==-1);
        try{Course.seconds("12:70");throw new AssertionError();}catch(IllegalArgumentException e){count++;}
        Course series=Course.parse(new JSONObject("{code:0,data:{ugc_season:{title:'S',id:1,ep_count:2,sections:[{episodes:[{title:'A',bvid:'BV1',cid:1,page:{duration:45}},{title:'B',bvid:'BV2',cid:2,arc:{duration:55}}]}]}}}"));
        check(series.total(false)==100);
        JSONObject history=new JSONObject("{data:{list:[{history:{business:'archive',bvid:'BV1',cid:1},progress:-1},{history:{business:'archive',bvid:'BV2',cid:9},progress:23}]}}");
        check(series.history(history)==1);
        check(series.total(true)==45);
        check(series.history(history)==0);
        check(c.matchMedia("未知","B",null,1800000)==1);
        check(c.matchMedia(null,null,"C",5400000)==2);
        check(c.matchMedia("A","B",null,0)==-1);
        check(c.matchMedia(null,null,null,60000)==-1);
        c.index=1;
        check(c.timeline(298)==3898);
        check(c.timeline(9999)==5400);
        check(c.timeline(-20)==3600);
        check(c.total(true)==8100);
        check("tv.danmaku.bili".equals(FollowPolicy.target("tv.danmaku.bili",true,true,true)));
        check(FollowPolicy.target("tv.danmaku.bilibilihd",true,true,true)!=null);
        check(FollowPolicy.target("com.miui.home",true,true,true)==null);
        check(FollowPolicy.target("tv.danmaku.bili",false,true,true)==null);
        check(FollowPolicy.target("tv.danmaku.bili",true,false,true)==null);
        check(FollowPolicy.target("tv.danmaku.bili",true,true,false)==null);
        check(FollowPolicy.delay(5708,536000,1)==1000);
        check(FollowPolicy.delay(5708,537000,1)==6000);
        check(FollowPolicy.delay(5708,537000,2)==3000);
        check(FollowPolicy.delay(5708,537000,0)==0);
        check(FollowPolicy.transientView("android.view.View"));
        check(FollowPolicy.transientView("android.widget.FrameLayout"));
        check(!FollowPolicy.transientView("com.miui.home.launcher.Launcher"));
        check(c.current().remember(245));
        check(!c.current().remember(245));
        check(Course.load(c.save()).current().cursor==245);
        check(c.total(true)==8100);
        JSONObject old=c.save();old.getJSONArray("list").getJSONArray(1).remove(5);
        check(Course.load(old).current().cursor==-1);
        System.out.println(count+" offline assertions passed");
        if(args.length>0){
            Course live=args[0].startsWith("av")?Course.byAid(args[0].substring(2)):Course.fetch(args[0]);
            System.out.println(live.title+" / "+live.list.size()+" / "+live.total(false)+" s");
            if(args[0].equals("BV1qW4y1a7fU"))check(live.list.size()==164 && live.total(false)==114020);
        }
    }
}
