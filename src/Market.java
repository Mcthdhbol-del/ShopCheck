package local.shopcheck;
import java.util.*;
import java.math.*;
import java.time.*;
final class Market {
 static final long NONE=Long.MIN_VALUE;
 static long cents(String s){
  try{return new BigDecimal(s.replaceAll("[¥￥,\\s]","")).setScale(2,RoundingMode.HALF_UP).movePointRight(2).longValueExact();}
  catch(Exception e){return NONE;}
 }
 static String price(long x){return x==NONE?"—":BigDecimal.valueOf(x,2).toPlainString();}
 static String signed(long x){return x==NONE?"—":(x>0?"+":"")+price(x);}
 static long day(LocalDate d){return d.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();}
 static long baseline(long t,int ref,long custom){
  if(ref==0)return t-1;
  if(ref==3)return Math.min(t-1,custom);
  return Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).minusDays(ref==1?7:30).toInstant().toEpochMilli();
 }
 static class Point {
  long time,value;String sales,source;
  Point(long t,long v,String s,String src){time=t;value=v;sales=s;source=src;}
 }
 static class Series extends TreeMap<Long,Point> {
  void add(long t,long value,String sales,String source){
   if(t<=0||value<0)return;
   Point prev=get(t);
   if(prev==null||!sales.isEmpty()||prev.sales.isEmpty())put(t,new Point(t,value,sales,source));
  }
  Point at(long end){Map.Entry<Long,Point> x=floorEntry(end);return x==null?null:x.getValue();}
 }
 static class Item{
  String name,code;long own,margin,maxGap=NONE,maxSale=-1;
  int kind,count,up,down;List<Quote> quotes=new ArrayList<>();
  Item(String name,String code,long own,long margin){this.name=name;this.code=code;this.own=own;this.margin=margin;}
  void finish(){
   int mask=0;
   for(Quote q:quotes)if(q.valid){
    count++;if(q.change>0)up++;if(q.change!=NONE&&q.change<0)down++;
    maxSale=Math.max(maxSale,q.sold);
    if(own==NONE)continue;
    q.diff=q.point.value-own;maxGap=Math.max(maxGap,Math.abs(q.diff));
    mask|=q.diff>margin?2:q.diff< -margin?1:4;
   }
   kind=mask==0?5:mask==1?1:mask==2?2:mask==4?4:3;
  }
  boolean accepts(int select){return select==0||select==kind||select==6&&up>0||select==7&&down>0||select==8&&kind!=5;}
 }
 static class Quote {
  String shop;Point point;long diff=NONE,change=NONE,sold=-1;boolean valid,expired,missing;
  Quote(String s,Series series,long start,long end,long batchTime,long now,long ttl,boolean stale,boolean missing,int ref,long cutoff){
   shop=s;this.missing=missing;point=batchTime==0?series.at(end):series.get(batchTime);
   if(point==null||point.time<start){point=null;return;}
   expired=now-point.time>=ttl;valid=(!expired||stale)&&!missing;
   java.util.regex.Matcher m=java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)?)(万?)").matcher(point.sales);
   if(m.find())sold=(long)(Double.parseDouble(m.group(1))*(m.group(2).isEmpty()?1:10000));
   Point before=series.at(baseline(point.time,ref,cutoff));
   if(before!=null&&(ref!=3||cutoff<point.time))change=point.value-before.value;
  }
 }
}
