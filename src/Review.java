package local.shopcheck;
import java.util.*;
import android.app.*;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import android.content.*;
import org.json.*;
class Review {
 static String key(String[] a){return "pair:"+a[2]+"\n"+a[5]+"\n"+a[6];}
 static String title(String t){return t.replaceAll("[¥￥]?\\d+(?:\\.\\d+)?元$","").trim();}
 static boolean remembered(SharedPreferences p,String[] a,String t){return !title(t).isEmpty()&&title(t).equals(p.getString(key(a),""));}
 static void manage(Main a){
  List<String> ks=new ArrayList<>(),names=new ArrayList<>();for(String k:a.p.getAll().keySet())if(k.startsWith("pair:")){ks.add(k);names.add(k.substring(5)+"\n→ "+a.p.getString(k,""));}
  if(ks.isEmpty()){a.msg("暂无已记住的同款");return;}
  a.mine.choose("点击解除同款关系",names.toArray(new String[0]),i->new AlertDialog.Builder(a).setMessage("解除这条关系？历史记录保留。").setPositiveButton("解除",(d,j)->a.p.edit().remove(ks.get(i)).apply()).setNegativeButton("取消",null).show());
 }
 static JSONArray candidates(String[] a){
  try{return new JSONArray(a[16]);}catch(Exception e){return new JSONArray();}
 }
 static void add(String[] a,String t,String price,String sales,String raw){
  JSONArray arr=candidates(a);
  for(int i=0;i<arr.length();i++){JSONArray x=arr.optJSONArray(i);if(x!=null&&title(x.optString(0)).equals(title(t))&&x.optString(1).equals(price))return;}
  arr.put(new JSONArray().put(t).put(price).put(sales).put(raw));a[16]=arr.toString();
 }
 static void apply(String[] a,JSONArray x){a[7]=x.optString(0);a[9]=x.optString(1);a[11]=x.optString(2);a[15]=x.optString(3);a[8]="";a[12]="";}
 static void memory(SharedPreferences p,String[] a){
  JSONArray arr=candidates(a);int found=-1;
  for(int i=0;i<arr.length();i++){JSONArray x=arr.optJSONArray(i);if(x!=null&&remembered(p,a,x.optString(0))&&!x.optString(1).isEmpty()){if(found>=0){a[13]="需人工复核";return;}found=i;}}
  if(found>=0){apply(a,arr.optJSONArray(found));a[13]="人工确认";a[14]="记忆同款";}
  else if(p.contains(key(a))&&!a[7].isEmpty()){a[13]="需人工复核";a[14]="商品名称或规格变化";}
 }
 static Goods.Row own(Main a,String[] r){
  for(Goods.Row x:a.mine.g.rows)if(x.uid.equals(r[17])||!r[5].isEmpty()&&x.v(Goods.UPC).equals(r[5]))return x;
  return null;
 }
 static TextView label(Main a,LinearLayout l,String text,int size,int color){
  TextView v=new TextView(a);v.setText(text);v.setTextSize(size);v.setTextColor(color);v.setPadding(12,10,12,10);l.addView(v);return v;
 }
 static void show(Main a,List<String> batch,String id){
  String[] r=a.record(id);Goods.Row own=own(a,r);
  if(candidates(r).length()==0){
   add(r,r[7],r[9],r[11],r[15]);
   String[] extras=r[15].split("其他候选：");for(int j=1;j<extras.length;j++){String t=extras[j].trim();add(r,t.split("\n")[0],Batch.price(t),Spec.find("已售\\s*[0-9+]+",t),t);}
  }
  JSONArray arr=candidates(r);
  if(own!=null){String[] vals=a.tasks.values(own),rule=Spec.rule(own,vals,a.tasks.mask(own,vals));List<JSONArray> sorted=new ArrayList<>();
   for(int i=0;i<arr.length();i++)sorted.add(arr.optJSONArray(i));
   sorted.sort(Comparator.comparingInt((JSONArray x)->Spec.match(rule,x.optString(0))*2+(Spec.type(x.optString(0))==7?0:1)).reversed());arr=new JSONArray(sorted);}
  final JSONArray choices=arr;int[] pick={arr.length()==1?0:-1};
  Dialog d=new Dialog(a,android.R.style.Theme_Material_Light_NoActionBar);LinearLayout root=a.mine.form();
  Upc u=a.upc;String price=a.showing?u.own(r):own==null?"":own.v(Goods.PRICE);
  root.setBackgroundColor(Upc.B);LinearLayout head=u.row(root);u.tap(head,"‹  ",Upc.I,d::dismiss).setTextSize(30);u.left(head,"人工复核",22,Upc.I);
  int total=0,pos=0;for(String k:batch){String[] x=a.record(k);if(x[2].equals(r[2])&&Batch.kind(x)==2){total++;if(k.equals(id))pos=total;}}u.txt(head,pos+" / "+total,16,Upc.G);
  LinearLayout me=u.card(root);GradientDrawable ownBg=u.bg(0xffeaf9f2,13);ownBg.setStroke(2,Upc.G);me.setBackground(ownBg);u.txt(me,"我的商品",14,Upc.G);
  label(a,me,r[6]+"\nUPC "+r[5]+"     "+u.money(price),17,a.mine.ink).setTypeface(null,1);
  label(a,root,r[2],17,a.mine.green).setTypeface(null,1);
  label(a,root,"复核原因  "+Batch.reason(r)+"    ·    "+arr.length()+" 个候选",14,0xffa15a13);
  LinearLayout sort=u.row(root);u.left(sort,"相似商品 ("+arr.length()+")",16,Upc.I);TextView order=u.tap(sort,"匹配度优先 ﹀",Upc.S,()->{});
  ScrollView sc=new ScrollView(a);LinearLayout content=new LinearLayout(a);content.setOrientation(1);sc.addView(content);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
  List<LinearLayout> cards=new ArrayList<>();List<TextView> marks=new ArrayList<>();
  order.setOnClickListener(v->a.mine.choose("排序",new String[]{"匹配度优先","价格从低到高","价格从高到低"},mode->{List<Integer> ids=new ArrayList<>();for(int i=0;i<cards.size();i++)ids.add(i);
   if(mode!=0)ids.sort(Comparator.comparingDouble(i->{String n=Compare.amount(choices.optJSONArray(i).optString(1));return n.isEmpty()?Double.MAX_VALUE:Double.parseDouble(n)*(mode==1?1:-1);}));
   order.setText(new String[]{"匹配度优先","低价优先","高价优先"}[mode]+" ﹀");content.removeAllViews();for(int i:ids)content.addView(cards.get(i));sc.scrollTo(0,0);}));
  Runnable paint=()->{for(int i=0;i<cards.size();i++){GradientDrawable g=new GradientDrawable();boolean on=pick[0]==i;marks.get(i).setText("候选 "+(i+1)+(on?"    ◉":"    ○"));g.setColor(-1);g.setCornerRadius(a.dp(10));g.setStroke(a.dp(on?2:1),on?a.mine.green:0xffd9e4e2);cards.get(i).setBackground(g);}};
  for(int i=0;i<arr.length();i++){
   int j=i;JSONArray x=arr.optJSONArray(i);String t=x.optString(0);
   LinearLayout card=new LinearLayout(a);card.setOrientation(1);cards.add(card);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=a.dp(10);content.addView(card,lp);
   u.pad(card,9,8);marks.add(label(a,card,"候选 "+(i+1),14,Upc.G));label(a,card,t,16,a.mine.ink).setTypeface(null,1);
   LinearLayout stats=u.row(card);String delta=u.delta(x.optString(1),price);u.metric(stats,"门店现价",u.money(x.optString(1)),Upc.I);u.metric(stats,"差价",delta,delta.startsWith("-")?Upc.R:Upc.G);u.metric(stats,"销量",x.optString(2).isEmpty()?"—":x.optString(2),Upc.I);
   if(own!=null){String[] v=a.tasks.values(own);int mask=a.tasks.mask(own,v);LinearLayout tags=new LinearLayout(a);card.addView(tags);
    for(int k=0;k<3;k++)if((mask&(1<<k))!=0){
     boolean ok=!v[k].isEmpty()&&Spec.canonical(t).contains(Spec.canonical(v[k]));
     if(k==2)ok=Spec.find("(?<!\\d)"+java.util.regex.Pattern.quote(v[k])+"(?!\\d)",t).length()>0;
     TextView tag=u.left(tags,(ok?"✓":"?")+new String[]{"品牌","系列","规格"}[k]+(ok?"一致":"待确认"),12,ok?Upc.G:Upc.O);tag.setGravity(17);tag.setBackground(u.bg(ok?Upc.L:0xfffff4de,6));
    }
   }
   card.setOnClickListener(v->{pick[0]=j;paint.run();});
   TextView toggle=label(a,card,"查看原始信息",13,0xff626e6b),raw=label(a,card,x.optString(3),13,0xff526a65);raw.setVisibility(8);
   toggle.setOnClickListener(v->{raw.setVisibility(raw.getVisibility()==0?8:0);toggle.setText(raw.getVisibility()==0?"收起原文":"查看原始信息");});
  }
  paint.run();CheckBox remember=a.tasks.box(root,"记住本店的匹配关系",a.p.contains(key(r)));LinearLayout buttons=new LinearLayout(a);root.addView(buttons);
  int scroll=a.sc.getScrollY();Runnable next=()->{d.dismiss();a.render();a.sc.post(()->a.sc.scrollTo(0,scroll));};
  a.control(buttons,"都不是同款",false,()->{r[13]="候选不符";r[7]=r[9]=r[11]="";a.p.edit().remove(key(r)).putString(id,String.join("\ue001",r)).apply();next.run();});
  a.control(buttons,"暂时跳过",false,next);
  a.control(buttons,"确认同款",true,()->{
   JSONArray x=choices.optJSONArray(pick[0]);if(x==null||x.optString(1).isEmpty()){a.msg("请选择带价格的候选");return;}
   for(String k:batch){String[] other=a.record(k);if(!k.equals(id)&&other[2].equals(r[2])&&Batch.kind(other)==1&&title(other[7]).equals(title(x.optString(0)))){a.msg("该商品已匹配 "+other[6]);return;}}
   apply(r,x);r[13]="人工确认";r[14]="已核对";Flow.confirm(a.p,r);SharedPreferences.Editor ed=a.p.edit();if(remember.isChecked())ed.putString(key(r),title(r[7]));else ed.remove(key(r));ed.putString(id,String.join("\ue001",r)).apply();String batchId=r[0].substring(r[0].lastIndexOf(' ')+1);if(batchId.matches("[0-9]+"))Radar.sync(a.p,batchId);next.run();
  });
  d.setContentView(root);d.getWindow().setSoftInputMode(3);root.setOnApplyWindowInsetsListener((v,w)->{v.setPadding(a.dp(14),w.getSystemWindowInsetTop()+20,a.dp(14),w.getSystemWindowInsetBottom()+20);return w;});d.show();
 }
}


