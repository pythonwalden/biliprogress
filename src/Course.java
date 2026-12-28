package cn.huangzhenyang.biliprogress;

import org.json.*;
import java.util.*;
import java.util.regex.*;
import java.net.*;
import java.io.*;

class Course {
    static class Lesson {
        String name,bv,cid;
        int duration,seen,cursor=-1;
        boolean remember(long seconds){
            int next=(int)Math.max(0,Math.min(duration,seconds));
            boolean changed=cursor!=next;
            cursor=next;
            return advance(next)||changed;
        }
        Lesson(String name,int duration,String bv,String cid){
            if(duration<=0) throw new IllegalArgumentException("缺少有效时长");
            this.name=name; this.duration=duration; this.bv=bv; this.cid=cid;
        }
        boolean advance(long seconds){
            int next=(int)Math.min(duration,seconds);
            if(next<=seen)return false;
            seen=next;return true;
        }
    }
    String title,id;
    int index;
    ArrayList<Lesson> list=new ArrayList<>();
    Course(String title,String id){this.title=title;this.id=id;}
    Lesson current(){return list.get(index);}
    long total(boolean learned){
        long sum=0;
        for(Lesson l:list)sum+=learned?l.seen:l.duration;
        return sum;
    }
    long timeline(int position){
        long result=Math.max(0,Math.min(position,current().duration));
        for(int k=0;k<index;k++)result+=list.get(k).duration;
        return result;
    }
    String percent(long value){return String.format(Locale.US,"%.1f%%",Math.floor(value*1000.0/total(false))/10);}
    String percent(){return String.format(Locale.US,"%.1f%%",Math.floor(total(true)*1000.0/total(false))/10);}
    static String time(long s){return String.format(Locale.US,"%02d:%02d:%02d",s/3600,s/60%60,s%60);}
    static int seconds(String input){
        String[] parts=input.trim().replace('：',':').split(":",-1);
        if(parts.length>3)throw new IllegalArgumentException();
        long n=0;
        for(int i=0;i<parts.length;i++){
            if(!parts[i].matches("[0-9]{1,8}"))throw new IllegalArgumentException();
            int a=Integer.parseInt(parts[i]);
            if(i>0 && a>=60)throw new IllegalArgumentException();
            n=n*60+a;
        }
        if(n>Integer.MAX_VALUE)throw new IllegalArgumentException();
        return (int)n;
    }
    static Course manual(String input){
        String[] lines=input.trim().split("\\r?\\n");
        if(lines.length<2)throw new IllegalArgumentException();
        Course c=new Course(lines[0].trim(),UUID.randomUUID().toString());
        for(int i=1;i<lines.length;i++){
            String[] p=lines[i].trim().split("\\s+",2);
            c.list.add(new Lesson(p.length==1?"第 "+i+" 讲":p[1],seconds(p[0]),"",""));
        }
        return c;
    }
    JSONObject save()throws JSONException{
        JSONArray a=new JSONArray();
        for(Lesson l:list)a.put(new JSONArray().put(l.name).put(l.duration).put(l.bv).put(l.cid).put(l.seen).put(l.cursor));
        return new JSONObject().put("title",title).put("id",id).put("index",index).put("list",a);
    }
    static Course load(JSONObject o)throws JSONException{
        Course c=new Course(o.getString("title"),o.getString("id"));
        c.index=o.getInt("index");
        JSONArray a=o.getJSONArray("list");
        for(int i=0;i<a.length();i++){
            JSONArray x=a.getJSONArray(i);
            Lesson l=new Lesson(x.getString(0),x.getInt(1),x.getString(2),x.getString(3));
            l.advance(x.getInt(4));l.cursor=x.optInt(5,-1);c.list.add(l);
        }
        return c;
    }
    int history(JSONObject data)throws JSONException{
        JSONArray rows=data.getJSONObject("data").getJSONArray("list");
        int count=0;
        for(int i=0;i<rows.length();i++){
            JSONObject row=rows.getJSONObject(i),h=row.optJSONObject("history");
            if(h==null || !"archive".equals(h.optString("business")))continue;
            for(Lesson l:list){
                if(l.bv.isEmpty() || !l.bv.equals(h.optString("bvid")) || !l.cid.equals(h.optString("cid")))continue;
                int pos=row.optInt("progress",-2);
                if(l.advance(pos==-1?l.duration:pos))count++;
            }
        }
        return count;
    }
    int matchMedia(String title,String subtitle,String display,long ms){
        int found=-1;
        for(String text:new String[]{title,subtitle,display}){
            int index=match(text,ms);
            if(index<0)continue;
            if(found>=0 && found!=index)return -1;
            found=index;
        }
        return found;
    }
    int match(String name,long ms){
        if(name==null || name.trim().isEmpty())return -1;
        int found=-1;
        for(int i=0;i<list.size();i++){
            Lesson l=list.get(i);
            if(ms>0 && Math.abs(l.duration-ms/1000)>3)continue;
            boolean courseWithDuration=ms>0 && title.trim().equalsIgnoreCase(name.trim());
            if(!courseWithDuration && !l.name.trim().equalsIgnoreCase(name.trim()) && !(title+" - "+l.name).equalsIgnoreCase(name.trim()))continue;
            if(found!=-1)return -1;
            found=i;
        }
        return found;
    }
    static Course parse(JSONObject response)throws Exception{
        if(response.optInt("code",-1)!=0)throw new IOException("B 站返回 "+response.optString("message"));
        JSONObject v=response.getJSONObject("data"),season=v.optJSONObject("ugc_season");
        Course c;
        if(season!=null && season.has("sections")){
            c=new Course(season.getString("title"),"s"+season.get("id").toString());
            JSONArray sections=season.getJSONArray("sections");
            Set<String> used=new HashSet<>();
            int count=0;
            for(int i=0;i<sections.length();i++){
                JSONArray eps=sections.getJSONObject(i).getJSONArray("episodes");
                for(int j=0;j<eps.length();j++){
                    count++;
                    JSONObject ep=eps.getJSONObject(j),page=ep.optJSONObject("page"),arc=ep.optJSONObject("arc");
                    String bv=ep.getString("bvid"),cid=ep.optString("cid",page==null?"":page.optString("cid"));
                    if(!used.add(bv+":"+cid))continue;
                    int d=page==null?0:page.optInt("duration");
                    if(d<=0 && arc!=null)d=arc.optInt("duration");
                    if(bv.equals(v.optString("bvid")) && cid.equals(v.optString("cid")))c.index=c.list.size();
                    c.list.add(new Lesson(ep.getString("title"),d,bv,cid));
                }
            }
            if(count<season.optInt("ep_count"))throw new IOException("合集目录不完整，请手动录入");
        }else{
            String bv=v.getString("bvid");
            c=new Course(v.getString("title"),bv);
            JSONArray pages=v.getJSONArray("pages");
            for(int i=0;i<pages.length();i++){
                JSONObject p=pages.getJSONObject(i);
                c.list.add(new Lesson(pages.length()==1?c.title:p.getString("part"),p.getInt("duration"),bv,p.optString("cid")));
            }
        }
        if(season==null && c.list.size()<v.optInt("videos"))throw new IOException("分 P 目录不完整");
        if(c.list.isEmpty())throw new IOException("未找到课程目录");
        return c;
    }
    static Course fetch(String input)throws Exception{
        Matcher shortUrl=Pattern.compile("https?://b23\\.tv/([a-zA-Z0-9]+)").matcher(input);
        if(shortUrl.find()){
            HttpURLConnection h=open("https://b23.tv/"+shortUrl.group(1));
            try{input=h.getHeaderField("Location");if(input==null)throw new IOException("短链接解析失败，请粘贴 BV 号");}
            finally{h.disconnect();}
        }
        Matcher m=Pattern.compile("BV[a-zA-Z0-9]{10}").matcher(input);
        if(!m.find())throw new IOException("请输入 BV 号或视频分享链接");
        String bv=m.group();
        try{return parse(new JSONObject(download("https://api.bilibili.com/x/web-interface/view?bvid="+bv)));}
        catch(Exception api){
            try{return webpage(download("https://www.bilibili.com/video/"+bv+"/"),bv);}
            catch(Exception page){throw new IOException("接口与网页均未返回完整目录，请手动录入。"+api.getMessage());}
        }
    }
    static Course byAid(String aid)throws Exception{
        if(!aid.matches("[1-9][0-9]{0,17}"))throw new IOException("视频编号无效");
        try{
            JSONObject result=new JSONObject(download("https://api.bilibili.com/x/web-interface/view?aid="+aid));
            if(!aid.equals(result.getJSONObject("data").optString("aid")))throw new IOException("视频编号不符");
            return parse(result);
        }catch(Exception e){
            return webpage(download("https://www.bilibili.com/video/av"+aid+"/"),"av"+aid);
        }
    }
    static Course webpage(String html,String bv)throws Exception{
        String marker="__INITIAL_STATE__=";
        int start=html.indexOf(marker);
        if(start<0)throw new IOException("无网页数据");
        JSONObject v=new JSONObject(new JSONTokener(html.substring(start+marker.length()))).getJSONObject("videoData");
        if(!bv.equals(v.optString("bvid")) && !bv.equals("av"+v.optString("aid")))throw new IOException("视频不匹配");
        return parse(new JSONObject().put("code",0).put("data",v));
    }
    static String download(String url)throws Exception{
        HttpURLConnection h=open(url);
        h.setRequestProperty("Accept-Encoding","gzip");
        try{
            if(h.getResponseCode()!=200)throw new IOException("HTTP "+h.getResponseCode());
            try(BufferedInputStream raw=new BufferedInputStream(h.getInputStream());ByteArrayOutputStream out=new ByteArrayOutputStream()){
                raw.mark(2);
                boolean gzip=raw.read()==31&&raw.read()==139;
                raw.reset();
                try(InputStream in=gzip?new java.util.zip.GZIPInputStream(raw):raw){
                    byte[] b=new byte[8192];int n;
                    while((n=in.read(b))!=-1){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();out.write(b,0,n);if(out.size()>12000000)throw new IOException("目录过大");}
                }
                return out.toString("UTF-8");
            }
        }finally{h.disconnect();}
    }
    static HttpURLConnection open(String url)throws Exception{
        if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
        HttpURLConnection h=(HttpURLConnection)new URL(url).openConnection();
        h.setInstanceFollowRedirects(false);h.setConnectTimeout(8000);h.setReadTimeout(12000);
        h.setRequestProperty("Referer","https://www.bilibili.com/");
        return h;
    }
}
