package cn.huangzhenyang.biliprogress;
import android.content.*;
import java.util.*;
import org.json.*;
class Library {
    static ArrayList<Course> all=new ArrayList<>();
    static SharedPreferences prefs;
    static Course active(){return all.isEmpty()?null:all.get(0);}
    static void init(Context ctx){
        if(prefs!=null)return;
        prefs=ctx.getSharedPreferences("courses",0);
        try{
            JSONArray a=new JSONArray(prefs.getString("data","[]"));
            for(int i=0;i<a.length();i++)all.add(Course.load(a.getJSONObject(i)));
        }catch(JSONException e){throw new IllegalStateException(e);}
    }
    static void select(Course c){
        for(Course old:all)if(old.id.equals(c.id)){c=old;break;}
        all.remove(c);all.add(0,c);save();
    }
    static void save(){
        try{
            JSONArray a=new JSONArray();
            for(Course c:all)a.put(c.save());
            prefs.edit().putString("data",a.toString()).apply();
        }catch(JSONException e){throw new IllegalStateException(e);}
    }
}
