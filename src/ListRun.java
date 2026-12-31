package local.shopcheck;
import android.content.*;
import android.widget.Toast;
import android.graphics.*;
import android.os.*;
import android.view.accessibility.*;
import android.accessibilityservice.GestureDescription;
import java.util.*;
import org.json.*;
final class ListRun {
 static String pref(String store){return "cols:"+store;}
 static LinkedHashMap<String,Boolean> config(SharedPreferences p,String store){
  LinkedHashMap<String,Boolean> c=new LinkedHashMap<>();
  try{JSONArray a=new JSONArray(p.getString(pref(store),"[]"));for(int i=0;i<a.length();i++){JSONArray pair=a.getJSONArray(i);c.put(pair.getString(0),pair.getBoolean(1));}}catch(JSONException ignored){}
  return c;
 }
 static void saveConfig(SharedPreferences p,String s,Map<String,Boolean> c){
  JSONArray a=new JSONArray();for(String n:c.keySet())a.put(new JSONArray().put(n).put(c.get(n)));p.edit().putString(pref(s),a.toString()).apply();
 }
 static List<String[]> rows(SharedPreferences p,String id){
  List<String[]> out=new ArrayList<>();
  try{JSONArray data=new JSONArray(p.getString("list:"+id,"[]"));for(int i=0;i<data.length();i++){
   JSONArray a=data.getJSONArray(i);out.add(new String[]{a.getString(0),a.getString(1),a.getString(2),a.getString(3),a.optString(4),a.optString(5),a.optString(6)});
  }}catch(JSONException ignored){}
  return out;
 }
 final Reader r;final SharedPreferences p;final List<String[]> stores;final boolean fetch;
 String id=String.valueOf(System.currentTimeMillis());
 final Catalog items=new Catalog();
 final LinkedHashSet<String> found=new LinkedHashSet<>(),notes=new LinkedHashSet<>(),missing=new LinkedHashSet<>(),complete=new LinkedHashSet<>();
 List<String> targets=new ArrayList<>(),words=new ArrayList<>();
 String shop,cat="",sig="",message="进入门店";int pos,index,mode,repeats,steps,shopStart;
 boolean entered;
 ListRun(Reader reader,List<String[]> plan,boolean only){
  r=reader;p=r.getSharedPreferences("data",0);stores=plan;fetch=only;
 }
 long started;boolean incomplete;int strategy;Set<String> retry13=new HashSet<>(),covered=new HashSet<>();
 Tasks.Plan jobs;boolean named;
 void autoCatalog(){
  if(jobs==null||!jobs.list||jobs.retry||items.data.isEmpty())return;
  Set<String> requested=new HashSet<>();for(String[] a:jobs.records)if(a[2].equals(shop))requested.add(a[17]);
  Map<String,String[]> added=new LinkedHashMap<>();
  for(Catalog.Item it:items.data.values())if(it.store.equals(shop)){
   List<String[]> hits=new ArrayList<>();List<Integer> scores=new ArrayList<>();
   String normalized=Batch.normal(it.title);
   for(String[] rule:jobs.library){
    if((Integer.parseInt(rule[12])&1)!=0&&!normalized.contains(Batch.normal(rule[15])))continue;
    int score=Batch.match(rule,it.title);if(score>0){hits.add(rule);scores.add(score);}
   }
   for(int j=0;j<hits.size();j++){
    String[] rule=hits.get(j);String uid=rule[16];if(requested.contains(uid))continue;
    String[] a=added.get(uid);
    if(a==null){
     a=new String[18];Arrays.fill(a,"");a[0]="列表指定 "+jobs.id;a[1]=it.time;a[2]=shop;a[5]=jobs.templates.get(uid)[0];a[6]=rule[1];a[17]=uid;
     a[7]=it.title;a[9]="¥"+it.price;a[11]=it.sales;a[13]=hits.size()==1&&scores.get(j)>=85?Core.decide(96,0):"需人工复核";a[14]="栏目匹配";a[15]=it.title;
     added.put(uid,a);
    }else{a[13]="需人工复核";a[14]="多个候选";}
    Review.add(a,it.title,"¥"+it.price,it.sales,it.title);
   }
  }
  for(String[] a:added.values()){Review.memory(p,a);jobs.records.add(a);}
 }
 void specified(){
  autoCatalog();
  if(jobs==null||jobs.rules.get(shop).isEmpty()){nextStore("");return;}
  named=true;message="指定商品";r.results=jobs.results.get(shop);
  r.visited.clear();r.searched.clear();r.categories.clear();r.misses.clear();
  r.turns=r.sideSteps=0;r.searching=false;r.last=r.pending=r.submitted=r.group="";r.cutoff=Integer.MAX_VALUE;
  List<String[]> rules=jobs.rules.get(shop);
  Set<String> needed=new HashSet<>();
  for(int k=0;k<rules.size();k++){
   String[] a=r.results.get(k);String[] rule=rules.get(k);if(!a[13].equals("未执行")&&!a[14].startsWith("历史缓存"))continue;boolean cached=a[14].startsWith("历史缓存");
   int matches=0;
   for(Catalog.Item it:items.data.values())if(it.store.equals(shop)){
    int score=Batch.score(jobs.list?jobs.library:rules,rule,it.title);if(score>0&&Review.remembered(p,a,it.title))score=96;if(score==0)continue;
    if(matches==0){a[16]="";a[11]="";a[1]=it.time;}
    Review.add(a,it.title,"¥"+it.price,it.sales,it.title);
    matches++;
    if(matches==1){a[7]=it.title;a[9]="¥"+it.price;a[11]=it.sales;a[12]=""+score;a[13]=score>=85?Core.decide(score,0):"需人工复核";a[14]="栏目候选";a[15]=it.title;}
    else{a[13]="需人工复核";a[14]="多个候选";a[15]+="\n"+it.title+" ¥"+it.price;}
   }
   if(matches==0&&cached)continue;
   Review.memory(p,a);if(matches==0){
    if(covered.stream().anyMatch(c->Batch.brand(rule[5],c))||strategy==3&&!jobs.list&&covered.stream().anyMatch(c->(c.contains("套套")?"避孕套":Spec.types[Spec.type(c)]).equals(rule[11])&&!rule[11].equals("其他"))){
     a[13]=incomplete?"查询失败":"未匹配";a[14]=incomplete?"栏目未读全":"栏目内未找到";a[1]=Flow.time(Flow.now());
    }else needed.add(rule[5]);
   }
  }

  for(String[] rule:rules)if(!needed.contains(rule[5]))r.visited.add(rule[5]);
  int start=Core.remaining(r.results);
  if(start<0){completeNamed();return;}
  r.use(start);save();if(strategy==1){for(String[] rule:rules)if(!rule[6].isEmpty()&&!rule[5].contains(rule[6]))rule[5]+=rule[6];r.next(10);}else r.next(3);
 }
 void completeNamed(){
  for(String[] a:r.results){
   if(a[13].equals("未执行")){a[13]="查询失败";a[14]="未完成搜索";}
   if(jobs.list&&Batch.kind(a)==1&&!a[9].isEmpty()){
    boolean reused=a[14].equals("栏目候选");
    if(!reused){items.stamped(shop,"指定商品",a[7],a[9],a[1],Flow.source(a));items.sales(shop,a[7],a[9],a[11]);}
   }else if(jobs.list&&Batch.kind(a)!=1)notes.add(shop+" · "+a[6]+" · "+Batch.state(a));
  }
  named=false;nextStore("");
 }
 void select(){named=false;
  started=Flow.now();incomplete=false;covered.clear();shop=stores.get(pos)[0];
  if(jobs!=null){id=""+jobs.id;strategy=jobs.manual.getOrDefault(shop,2);
   if(pos==0)for(String[] x:rows(p,id))if(p.getBoolean("done13:"+id+":"+x[0],false)||x[5].equals("历史缓存")&&stores.stream().noneMatch(s->s[0].equals(x[0])))for(String col:x[1].split("、")){items.stamped(x[0],col,x[2],x[3],x[4],x[5]);items.sales(x[0],x[2],x[3],x[6]);}}
  Main.shop=stores.get(pos);r.shopIndex=pos;r.row=new String[18];r.row[2]=shop;
  r.confirmed=false;r.tried=r.offset=r.scrollCount=0;r.adjusting=false;r.stableHeader="";r.group="";
  found.clear();targets.clear();words.clear();cat="";index=0;shopStart=items.data.size();entered=false;message="核对店名";
  if(jobs!=null)words.addAll(jobs.cols.get(shop));else for(Map.Entry<String,Boolean> e:config(p,shop).entrySet())if(e.getValue())words.add(e.getKey());
  if(fetch)reset(0);
  else{
   found.addAll(config(p,shop).keySet());
   LinkedHashSet<String> saved=new LinkedHashSet<>();
   try{
    JSONArray a=new JSONArray(p.getString("catalog:"+shop,"[]"));
    for(int j=0;j<a.length();j++)saved.add(a.getString(j));
   }catch(JSONException ignored){}
   if(saved.isEmpty())saved.addAll(found);
   found.clear();found.addAll(saved);
   targets=Catalog.select(saved,words);
   for(String word:words)if(!Catalog.key(word).isEmpty()&&Catalog.select(saved,Collections.singleton(word)).isEmpty())targets.add(word);
   if(jobs!=null)targets.removeIf(c->{String k="part13:"+id+":"+shop+"\n"+c;if(!p.contains(k))return false;
    JSONArray savedPart=Flow.read(p,k);for(int i=0;i<savedPart.length();i++){JSONArray x=savedPart.optJSONArray(i);items.stamped(shop,c,x.optString(0),x.optString(1),x.optString(2),"实际读取");items.sales(shop,x.optString(0),x.optString(1),x.optString(3));}covered.add(c);return true;});
   reset(1);
  }
 }
 void reset(int value){generation++;sample=null;mode=value;sig="";repeats=steps=0;}
 void save(){
  SharedPreferences.Editor e=p.edit();
  if(jobs!=null){jobs.save(p);if(jobs.list)e.putString("map:"+id,"列表指定 "+jobs.id);}
  if(jobs!=null&&!jobs.list){e.putString("lastStop",shop+" · "+message).apply();return;}
  if(!fetch){
   JSONArray data=new JSONArray();for(Catalog.Item it:items.data.values())data.put(new JSONArray().put(it.store).put(String.join("、",it.groups)).put(it.title).put(it.price).put(it.time).put(it.source).put(it.sales));
   e.putString("list:"+id,data.toString()).putString("notes:"+id,String.join("\n",notes)).putString("lastList",id);
  }
  e.putString("listState",shop+" · "+message).apply();
 }
 void finish(String status,String why){
  if(!status.equals("批次结束")&&!fetch)notes.add(shop+" · "+cat+" 查询中断");
  message=status+" · "+why;save();if(!fetch)Radar.sync(p,id);if(jobs!=null&&!jobs.list){SharedPreferences.Editor ed=p.edit().putString("uxStop:"+id,message);if(status.equals("批次结束"))ed.putLong("uxReady",jobs.id).putLong("uxTime:"+id,Math.max(0,(Flow.now()-jobs.id)/1000));ed.apply();}if(jobs!=null&&status.equals("批次结束"))p.edit().putString("state13:"+id,"已完成").apply();
  if(jobs!=null&&jobs.list&&status.equals("批次结束")&&p.getBoolean("notify15",true))notifyDone();
 }
 void notifyDone(){
  try{
   android.app.NotificationManager nm=(android.app.NotificationManager)r.getSystemService(android.content.Context.NOTIFICATION_SERVICE);
   String ch="shopcheck_list_done";
   if(android.os.Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(new android.app.NotificationChannel(ch,"列表查询完成",android.app.NotificationManager.IMPORTANCE_DEFAULT));
   android.content.Intent it=new android.content.Intent(r,Main.class).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK|android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP|android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP);
   android.app.PendingIntent pi=android.app.PendingIntent.getActivity(r,(int)(jobs.id%100000),it,android.app.PendingIntent.FLAG_UPDATE_CURRENT|android.app.PendingIntent.FLAG_IMMUTABLE);
   int total=jobs.records.size();
   android.app.Notification.Builder b=new android.app.Notification.Builder(r,ch);
   b.setSmallIcon(android.R.drawable.stat_notify_more).setContentTitle("列表查询完成").setContentText("共 "+total+" 件指定商品记录").setContentIntent(pi).setAutoCancel(true);
   nm.notify((int)(jobs.id%100000),b.build());
  }catch(Exception ignored){}
 }
 void nextStore(String why){
  if(!why.isEmpty()){
   notes.add(shop+" · "+why);
   if(jobs!=null)for(String[] a:jobs.results.get(shop))if(a[13].equals("未执行")){a[13]="查询失败";a[14]=why;}
  }
  save();if(jobs!=null)Flow.finishStore(this,why.isEmpty()&&!incomplete);save();
  if(++pos>=stores.size()){
   r.finishRun("批次结束",jobs!=null&&!jobs.list?"商品记录 "+jobs.records.size()+" 条":fetch?(why.isEmpty()?"获取 "+found.size()+" 个栏目":why):"已保存 "+items.data.size()+" 件 · 提示 "+notes.size()+" 条");return;
  }
  boolean back=r.stage!=7;select();
  if(back&&!r.performGlobalAction(Reader.GLOBAL_ACTION_BACK)){r.finishRun("切换失败","未返回搜索结果");return;}
  r.next(12);
 }
 String rid(AccessibilityNodeInfo n){String v=n.getViewIdResourceName();return v==null?"":v.substring(v.lastIndexOf('/')+1);}
 String name(AccessibilityNodeInfo n){return r.label(n).trim();}
 void later(long ms){if(r.panel!=null)r.panel.refresh();r.h.postDelayed(r.loop,ms);}
 void waitFor(String why){
  if(SystemClock.elapsedRealtime()<r.until){later(500);return;}
  if(mode==0)nextStore(why);else done(why);
 }
 void done(String why){
  if(!why.isEmpty()&&why.matches(".*(未切换|超时|未读到|未识别|加载).*")&&retry13.add(shop+"\n"+cat)){pick();return;}
  if(jobs!=null&&why.isEmpty()&&!complete.isEmpty()&&missing.isEmpty()){
   covered.add(cat);Flow.column(this);JSONArray part=new JSONArray();
   for(Catalog.Item it:items.data.values())if(it.store.equals(shop)&&it.groups.contains(cat))part.put(new JSONArray().put(it.title).put(it.price).put(it.time).put(it.sales));
   p.edit().putString("part13:"+id+":"+shop+"\n"+cat,part.toString()).apply();
  }else incomplete=true;
  if(!why.isEmpty())notes.add(shop+" · "+cat+" · "+why);
  if(!missing.isEmpty())notes.add(shop+" · "+cat+" · "+missing.size()+" 件价格未读全");
  if(complete.isEmpty()&&why.isEmpty())notes.add(shop+" · "+cat+" · 未读到商品");
  if(++index>=targets.size()){specified();return;}
  pick();
 }
 void pick(){
  turned=reverse=false;cat=targets.get(index);reset(1);complete.clear();missing.clear();message="定位 "+cat;save();r.next(14);
 }
 void discovered(){
  LinkedHashMap<String,Boolean> c=config(p,shop);
  LinkedHashMap<String,Boolean> next=new LinkedHashMap<>();
  if(found.isEmpty()||steps>=60){next.putAll(c);for(String item:found)next.putIfAbsent(item,false);}
  else{for(String item:found)next.put(item,Boolean.TRUE.equals(c.get(item)));}
  p.edit().putString("catalog:"+shop,new JSONArray(found).toString()).apply();
  saveConfig(p,shop,next);
  int added=0,removed=0;for(String s:found)if(!c.containsKey(s))added++;for(String s:c.keySet())if(!found.contains(s))removed++;
  String msg=(found.isEmpty()||steps>=60)?("读取不完整，保留原栏目，仅追加 "+added+" 个新栏目"):("获取 "+found.size()+" 个栏目：新增 "+added+"、移除 "+removed);
  Toast.makeText(r,msg,Toast.LENGTH_LONG).show();
  nextStore("");
 }
 void swipe(Rect box,boolean down, String signature){
  int x=box.centerX(),a=box.top+(int)(box.height()*.82),b=box.top+(int)(box.height()*(mode==3?.39:.38));
  if(r.avoid(new Rect(x-1,b,x+1,a)))return;
  Path path=new Path();path.moveTo(x,down?a:b);path.lineTo(x,down?b:a);
  if(!r.dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,Flow.speed(p,shop,900))).build(),null,null)){r.finishRun("列表中断","滑动失败");return;}
  sig=signature;steps++;r.until=SystemClock.elapsedRealtime()+10000;later(1250+Flow.speed(p,shop,900));
 }
 boolean stable(String s){if(!sig.equals(s)){repeats=0;return false;}return ++repeats>=2;}
 boolean turned,reverse,already,bright;
 int generation;
 String before="",sample,stableView="";
 boolean matchesHeader(List<AccessibilityNodeInfo> h,String target){
  return !h.isEmpty()&&name(h.get(0)).equals(target);
 }
 boolean confirmShade(List<AccessibilityNodeInfo> labels,Rect side,String current){
  int[] ys=new int[labels.size()];int count=0,target=-1;
  for(AccessibilityNodeInfo n:labels){
   Rect b=r.bounds(n);
   if(!Shade.visible(b.centerY(),side.top,side.bottom,side.width()))continue;
   if(name(n).equals(cat)){target=count;if(r.avoid(b))return false;}
   ys[count++]=b.centerY();
  }
  if(target<0||count<3){waitFor("栏目边界不明");return false;}
  String key=current+side+Arrays.toString(ys)+target;
  if(key.equals(sample)){
   sample=null;
   if(!bright){waitFor("未确认栏目高亮");return false;}
   if(mode==2&&before.equals(current)&&!already&&!key.equals(stableView)){
    stableView=key;later(800);return false;
   }
   return true;
  }
  if(SystemClock.elapsedRealtime()>r.until){done("背景确认超时");return false;}
  int token=++generation;
  int[] centers=Arrays.copyOf(ys,count);
  final int selected=target;
  Runnable timeout=()->{if(token==generation&&r.listing==this&&!r.paused){generation++;waitFor("截图超时");}};
  r.h.postDelayed(timeout,2500);
  try{
   r.takeScreenshot(0,r.getMainExecutor(),new android.accessibilityservice.AccessibilityService.TakeScreenshotCallback(){
    void result(boolean ok,boolean active){
     r.h.removeCallbacks(timeout);
     if(token!=generation||r.listing!=ListRun.this||r.paused||!r.busy)return;
     if(!ok){waitFor("无法读取栏目背景");return;}
     sample=key;bright=active;later(180);
    }
    public void onFailure(int code){result(false,false);}
    public void onSuccess(android.accessibilityservice.AccessibilityService.ScreenshotResult shot){
     Bitmap gpu=null,cpu=null;boolean ok=false,active=false;
     try(android.hardware.HardwareBuffer buffer=shot.getHardwareBuffer()){
      if(token!=generation||r.listing!=ListRun.this||r.paused)return;
      gpu=Bitmap.wrapHardwareBuffer(buffer,shot.getColorSpace());
      if(gpu!=null&&side.right<=gpu.getWidth()&&side.bottom<=gpu.getHeight()){
       cpu=gpu.copy(Bitmap.Config.ARGB_8888,false);
       if(cpu!=null){active=Shade.active(cpu::getPixel,side.left,side.width(),centers,selected);ok=true;}
      }
     }catch(RuntimeException ignored){}finally{
      if(cpu!=null)cpu.recycle();if(gpu!=null)gpu.recycle();
     }
     result(ok,active);
    }
   });
  }catch(RuntimeException ex){r.h.removeCallbacks(timeout);waitFor("截图能力未开启");}
  return false;
 }
 void tick(){
  if(!entered){entered=true;if(!fetch){if(targets.isEmpty())specified();else pick();return;}message="读取左侧栏目";r.next(14);return;}
  Rect side=null,right=null;
  List<AccessibilityNodeInfo> labels=new ArrayList<>(),headers=new ArrayList<>(),cards=new ArrayList<>();
  for(AccessibilityNodeInfo n:r.nodes){
   switch(rid(n)){
    case "poi_dish_categories":side=r.bounds(n);break;
    case "priority_scrollview":right=r.bounds(n);break;
    case "txt_category_name_1":if(!name(n).isEmpty())labels.add(n);break;
    case "txt_category_name":headers.add(n);break;
    case "ll_stickyfoodList_adapter_food_food":cards.add(n);break;
   }
  }
  if(side==null||right==null||labels.isEmpty()||side.height()<300||right.height()<300){waitFor("栏目结构未识别");return;}
  Comparator<AccessibilityNodeInfo> order=Comparator.comparingInt(n->r.bounds(n).top);
  labels.sort(order);headers.sort(order);cards.sort(order);
  StringBuilder content=new StringBuilder();
  for(AccessibilityNodeInfo n:r.nodes){
   String id=rid(n);
   if(id.equals("takeout_txt_tab")||id.equals("txt_stickyfoodList_adapter_food_name"))content.append(name(n)).append('|');
  }
  String current=content.toString();
  if(mode<=1){
   StringBuilder sb=new StringBuilder();AccessibilityNodeInfo hit=null;
   for(AccessibilityNodeInfo n:labels){
    String s=name(n);if(mode==0)found.add(s);sb.append(s).append('@').append(r.bounds(n).top/7);
    if(s.equals(cat))hit=n;
    else if(hit==null&&mode==1&&(!found.contains(cat)||!found.contains(s))&&Catalog.matches(s,cat))hit=n;
   }
   if(mode==0)message="已发现 "+found.size()+" 个栏目";
   if(mode==1&&hit!=null&&Shade.visible(r.bounds(hit).centerY(),side.top,side.bottom,side.width())){
    if(r.avoid(r.bounds(hit)))return;
    stableView="";before=current;already=matchesHeader(headers,cat);
    if(!r.click(hit)){waitFor("栏目不可点击");return;}
    cat=name(hit);reset(2);message="确认 "+cat;r.next(14);return;
   }
   if(stable(sb.toString())||steps>=60){
    if(mode==0){if(steps>=60)notes.add(shop+" · 栏目可能不完整");discovered();}
    else if(!turned&&steps<60){turned=true;reverse=!reverse;sig="";repeats=0;later(300);}
    else done("未定位栏目");return;
   }
   List<String> all=new ArrayList<>(found);
   boolean forward=mode==0||(hit!=null?r.bounds(hit).centerY()>side.centerY():!reverse);
   if(mode==1&&hit==null&&steps==0){
    for(AccessibilityNodeInfo n:labels)if(all.contains(name(n))){forward=all.indexOf(cat)>all.indexOf(name(n));break;}
    reverse=!forward;
   }
   swipe(side,forward,sb.toString());return;
  }
  boolean titleOK=matchesHeader(headers,cat);
  if(!titleOK){
   if(!headers.isEmpty()&&(cards.isEmpty()||r.bounds(headers.get(0)).top<=r.bounds(cards.get(0)).top)){
    if(mode==2)waitFor("栏目未切换");else done("栏目已切换，末屏待核对");return;
   }
   if(cards.isEmpty()||current.isEmpty()){waitFor("未读到商品");return;}
   if(Build.VERSION.SDK_INT<30){waitFor("系统不支持背景判断");return;}
   if(!confirmShade(labels,side,current))return;
  }
  if(mode==2){reset(3);message="采集 "+cat;}
  int boundary=Integer.MAX_VALUE;
  int before=complete.size(),read=0,partial=0;
  for(AccessibilityNodeInfo n:headers)if(!name(n).equals(cat))boundary=Math.min(boundary,r.bounds(n).top);
  StringBuilder key=new StringBuilder();
  for(AccessibilityNodeInfo n:cards){
   Rect box=r.bounds(n);if(box.top>=boundary)break;
   List<AccessibilityNodeInfo> children=new ArrayList<>();r.collect(n,0,children);
   String title="",price="",sales="";
   for(AccessibilityNodeInfo ch:children){
    String rid=rid(ch);
    if(rid.equals("txt_stickyfoodList_adapter_food_name"))title=name(ch);
    if(sales.isEmpty()&&!rid.equals("txt_stickyfoodList_adapter_food_name"))sales=Pulse.sold(name(ch));
    if(rid.equals("txt_unique_price"))price=Catalog.price(name(ch));
   }
   key.append(title).append('|').append(price).append('@').append(box.top/8);
   if(title.isEmpty()||price.isEmpty())partial++;
   if(title.isEmpty())continue;
   if(price.isEmpty()){if(!complete.contains(title))missing.add(title);continue;}
   read++;
   missing.remove(title);complete.add(title);items.add(shop,cat,title,price);items.sales(shop,title,price,sales);
  }
  int added=complete.size()-before;
  message=cat+" · "+complete.size()+" 件\n本屏新增 "+added+(p.getBoolean("dup15",true)?" · 重复 "+(read-added):"")
     +(partial>0?" · 未读全 "+partial:"");
  save();
  if(boundary!=Integer.MAX_VALUE){done("");return;}
  if(key.length()==0){waitFor("未识别商品卡片");return;}
  if(stable(key.toString())){done("");return;}
  if(steps>=200){done("达到浏览上限");return;}
  swipe(right,true,key.toString());
 }
}


