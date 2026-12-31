package local.shopcheck;
import java.util.*;
import java.lang.reflect.Proxy;
import android.content.SharedPreferences;
class Check13 {
 public static void main(String[] args)throws Exception{
  SharedPreferences p=(SharedPreferences)Proxy.newProxyInstance(Check13.class.getClassLoader(),new Class[]{SharedPreferences.class},(o,m,x)->x[1]);
  assert Flow.speed(p,786)==786 && Flow.speed(p,900)==900;
  assert Flow.ttl(p,0)==86400000L&&Flow.ttl(p,1)==604800000L;
  assert Flow.part("price:shop\n123")==4&&Flow.part("column13:shop\nX")==5&&Flow.part("job13:1")==6&&Flow.part("trend:x")==7;
  String[] a=new String[18];Arrays.fill(a,"");a[2]="店1";a[5]="001";String k=Flow.key(a);a[2]="店2";assert !Flow.key(a).equals(k);
  Goods.Row g=new Goods.Row();g.put(Goods.NAME,"[谜姬]润滑液60ml");String[] r=Spec.rule(g,Spec.auto(g),5);
  for(String t:new String[]{"[谜姬]锁精环","[谜姬]震动器","[谜姬]名器","[谜姬]润滑液100ml","[谜姬]润滑避孕套60ml"})assert Spec.match(r,t)==0:t;
  assert Spec.match(r,"[谜姬]护理液60ml")==60;
  assert Spec.match(r,"[谜姬]人体润滑剂60毫升")==96;
  assert Spec.match(r,"[谜姬]水溶性润滑液")==60;
  assert Flow.stamp(Flow.time(1700000000000L))==1700000000000L;
  System.out.println("v0.13 speed, TTL, backup keys, shop isolation, candidate filtering, timestamps OK");
 }
}
