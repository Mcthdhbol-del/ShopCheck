package local.shopcheck;
import android.app.*;
import android.content.*;
import android.widget.*;
import java.util.*;
import java.time.*;
import org.json.*;
final class Flow {
 static long now(){return System.currentTimeMillis();}
 static String time(long n){return Instant.ofEpochMilli(n).atZone(ZoneId.systemDefault()).toLocalDateTime().withNano(0).toString();}
 static long stamp(String t){try{return LocalDateTime.parse(t).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();}catch(Exception e){return 0;}}
 static JSONArray read(SharedPreferences p,String k){try{return new JSONArray(p.getString(k,"[]"));}catch(Exception e){return new JSONArray();}}
 static String[] strings(JSONArray a){String[] s=new String[a.length()];for(int i=0;i<s.length;i++)s[i]=a.optString(i);return s;}
 static String[] labels={"价格缓存有效小时","栏目历史有效天数","任务保留天数","价格明细保留天数"};
 static int[] def={24,7,30,365};
 static long ttl(SharedPreferences p,int i){return p.getInt("ttl"+i,def[i])*(i==0?3600000L:86400000L);}
 static int[] rates={50,75,100,125,150};
 static int speed(SharedPreferences p,int base){return base*100/rates[p.getInt("rate13",2)];}
 static int speed(SharedPreferences p,String store,int base){int r=p.getInt("ls15:"+store+":rate",p.getInt("ls15::rate",p.getInt("rate13",2)));return base*100/rates[Math.max(0,Math.min(rates.length-1,r))];}
 static void settings(Main a){
  LinearLayout l=a.mine.form();EditText[] fields=new EditText[4];
  for(int i=0;i<4;i++){fields[i]=a.mine.field(l,labels[i],""+a.p.getInt("ttl"+i,def[i]));fields[i].setInputType(2);}
  CheckBox smart=a.tasks.box(l,"根据加载状态自动延长等待",a.p.getBoolean("smart13",true));
  Spinner sp=new Spinner(a);sp.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,new String[]{"0.5×","0.75×","1.0× 原速度","1.25×","1.5×"}));sp.setSelection(a.p.getInt("rate13",2));l.addView(sp);
  Button clear=new Button(a);clear.setText("按店铺清理价格缓存");l.addView(clear);clear.setOnClickListener(v->clear(a));
  AlertDialog d=a.mine.dialog("数据管理与查询速度",l,"保存");
  d.getButton(-1).setOnClickListener(v->{SharedPreferences.Editor e=a.p.edit();
   try{for(int i=0;i<4;i++){int n=Integer.parseInt(fields[i].getText().toString());if(n<1||n>87600)throw new Exception();e.putInt("ttl"+i,n);}}catch(Exception ex){a.msg("请输入 1 至 87600 的整数");return;}
   e.putInt("rate13",sp.getSelectedItemPosition()).putBoolean("smart13",smart.isChecked()).apply();d.dismiss();clean(a);a.render();});
 }
 static void clear(Main a){
  List<String> names=new ArrayList<>();names.add("全部店铺");for(String[] s:Main.shops)names.add(s[0]);
  a.mine.choose("清理价格缓存，保留历史",names.toArray(new String[0]),i->new AlertDialog.Builder(a).setMessage("清理 "+names.get(i)+" 的价格缓存？").setNegativeButton("取消",null).setPositiveButton("清理",(d,j)->{
   SharedPreferences.Editor e=a.p.edit();for(String k:a.p.getAll().keySet())if((k.startsWith("price:")||k.startsWith("raw13:"))&&(i==0||k.substring(k.indexOf(':')+1).startsWith(names.get(i)+"\n")))e.remove(k);e.apply();}).show());
 }
 static String source(String[] r){return r[14].startsWith("历史缓存")?"历史缓存":Batch.kind(r)==1?"实际读取":"查询记录";}
 static String key(String[] r){return r[2]+"\n"+(r[5].isEmpty()?r[17]:r[5]);}
 static void confirm(SharedPreferences p,String[] r){
  if(!source(r).equals("历史缓存")&&Batch.kind(r)==1&&!Catalog.price(r[9]).isEmpty()){
   String k=key(r),price=Catalog.price(r[9]);long t=stamp(r[1]);JSONArray old=read(p,"trend:"+k);if(t<=0||t<old.optLong(2))return;
   double v=Double.parseDouble(price);JSONArray changes=old.optJSONArray(6);if(changes==null)changes=new JSONArray();
   if(!price.equals(old.optString(3)))changes.put(new JSONArray().put(t).put(price));
   JSONArray log=new JSONArray().put(r[6]).put(old.optLong(1,t)).put(t).put(price).put(""+Math.min(v,old.optDouble(4,v))).put(""+Math.max(v,old.optDouble(5,v))).put(changes);
   if(old.optLong(2)>0&&t>old.optLong(2))p.edit().putString("last14:"+k,new JSONArray().put(old.optLong(2)).put(old.optString(3)).toString()).apply();
   p.edit().putString("trend:"+k,log.toString()).putString("price:"+k,new JSONArray(rAsList(r)).toString()).remove("miss13:"+k).apply();
  }
 }
 static List<String> rAsList(String[] r){return Arrays.asList(r);}
 static void prices(Main a){
  List<String> keys=new ArrayList<>();for(String k:a.p.getAll().keySet())if(k.startsWith("trend:"))keys.add(k.substring(6));
  if(keys.isEmpty()){a.msg("暂无价格历史");return;}
  Collections.sort(keys);List<String> names=new ArrayList<>();
  for(String k:keys){JSONArray x=read(a.p,"trend:"+k);int miss=a.p.getInt("miss13:"+k,0);
   names.add(k.split("\n")[0]+" · "+x.optString(0)+"  ¥"+x.optString(3)+"\n"+time(x.optLong(2))+"  "+(miss>=3?"疑似下架":miss>0?"连续未找到 "+miss+" 次":a.p.contains("price:"+k)&&now()-x.optLong(2)<ttl(a.p,0)?"有效":"无有效缓存"));}
  a.mine.choose("历史价格 · "+keys.size()+" 件",names.toArray(new String[0]),i->{JSONArray x=read(a.p,"trend:"+keys.get(i)),c=x.optJSONArray(6);
   String s="首次 "+time(x.optLong(1))+"\n最后读取 "+time(x.optLong(2))+"\n最低 ¥"+x.optString(4)+"   最高 ¥"+x.optString(5)+"\n";
   for(int j=c.length()-1;j>=0;j--){JSONArray v=c.optJSONArray(j);s+="\n"+time(v.optLong(0))+"   ¥"+v.optString(1);}
   new AlertDialog.Builder(a).setTitle(x.optString(0)).setMessage(s).setPositiveButton("关闭",null).show();});
 }
 static String[] modes={"智能混合","单商品","品牌集中","相关栏目"};
 static int mode(SharedPreferences p,Tasks.Plan b,String shop,int count){
  int sel=b.manual.getOrDefault(shop,0);if(sel!=0)return sel;
  if(b.list){int pref=p.getInt("ls15:"+shop+":mode",p.getInt("ls15::mode",0));if(pref>0&&pref<modes.length)return pref;}
  Set<String> brands=new HashSet<>();for(int i=0;i<b.rules.get(shop).size();i++){
   String[] rule=b.rules.get(shop).get(i);if(b.force||!hit(p,b.results.get(shop).get(i),rule,false))brands.add(rule[5]);}
  int cols=ListRun.config(p,shop).size();
  if(count<=2)return 1;
  long cost=p.getLong("cost13:"+shop+":3",0),brand=p.getLong("cost13:"+shop+":2",0);
  int c=p.getInt("success13:"+shop+":3",100),d=p.getInt("success13:"+shop+":2",100);
  return cols>0&&brands.size()>=3&&count>=Math.max(10,cols/2)&&(cost==0||brand==0||cost<=brand*1.25)&&c+15>=d?3:2;
 }
 static boolean relevant(SharedPreferences p,String shop,String col,List<String[]> rules){
  int type=Spec.type(col);if(col.contains("套套"))type=0;
  JSONArray history=read(p,"column13:"+shop+"\n"+col);
  long life1=(long)p.getInt("ls15:"+shop+":ttl1",p.getInt("ls15::ttl1",p.getInt("ttl1",def[1])))*86400000L;
  boolean fresh=now()-history.optLong(0)<life1;
  for(String[] r:rules){
   if(Batch.brand(r[5],col)||type!=7&&Spec.types[type].equals(r[11]))return true;
   if(type==7&&(!fresh||history.optString(1).contains(r[5])||history.optString(1).contains(r[11])))return true;
  }return false;
 }
 static void column(ListRun l){
  StringBuilder tags=new StringBuilder();for(String t:l.complete){tags.append(t).append('|').append(Spec.types[Spec.type(t)]).append('|');}
  l.p.edit().putString("column13:"+l.shop+"\n"+l.cat,new JSONArray().put(now()).put(tags.toString()).toString()).apply();
 }
 static boolean hit(SharedPreferences p,String[] r,String[] rule,boolean apply){
  String k=key(r);if(p.getInt("miss13:"+k,0)>=3)return false;
  long life=ttl(p,0);if(r.length>2&&r[0]!=null&&r[0].startsWith("列表指定 "))life=(long)p.getInt("ls15:"+r[2]+":ttl0",p.getInt("ls15::ttl0",p.getInt("ttl0",def[0])))*3600000L;
  String[] prev=strings(read(p,"price:"+k));if(prev.length!=r.length||!prev[6].equals(r[6])||stamp(prev[1])>now()||now()-stamp(prev[1])>=life)return false;
  int score=Spec.match(rule,prev[7]);if(score==0||score<85&&!Review.remembered(p,r,prev[7]))return false;
  if(apply){r[1]=prev[1];System.arraycopy(prev,7,r,7,10);r[14]="历史缓存";}
  return true;
 }
 static void preview(Main a,Tasks.Plan b){
  LinearLayout l=a.mine.form();CheckBox force=a.tasks.box(l,"强制重新查询，忽略价格缓存",b.force);
  List<Runnable> refresh=new ArrayList<>();
  for(String[] s:b.stores){String shop=s[0];TextView t=Review.label(a,l,shop,15,a.mine.ink);
   Spinner sp=new Spinner(a);sp.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,modes));l.addView(sp);
   Runnable update=()->{b.force=force.isChecked();int n=0,total=b.results.get(shop).size();if(!force.isChecked())for(int i=0;i<total;i++)if(hit(a.p,b.results.get(shop).get(i),b.rules.get(shop).get(i),false))n++;
    int mode=mode(a.p,b,shop,total-n);long cost=a.p.getLong("cost13:"+shop+":"+mode,0);
    t.setText(shop+"\n指定 "+total+" · 缓存 "+n+" · 待查 "+(total-n)+"\n"+(b.list?"勾选栏目优先 · ":"")+modes[mode]+" · "+(cost==0?"暂无耗时数据":"预计约 "+Math.max(1,cost*(total-n)/1000)+" 秒"));};
   sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> v){}public void onItemSelected(AdapterView<?> v,android.view.View w,int i,long id){b.manual.put(shop,i);update.run();}});
   refresh.add(update);update.run();}
  force.setOnCheckedChangeListener((v,c)->refresh.forEach(Runnable::run));
  Review.label(a,l,"请先让美团停在首页。遇到验证将停止并保存进度。规则不完整的商品转人工审核。",14,a.mine.ink);
  AlertDialog d=a.mine.dialog(b.list?"本次查询计划 · "+b.stores.size()+" 家店铺 · "+b.records.size()+" 件商品":"本次查询计划",l,"开始");if(b.list){android.view.Window w=d.getWindow();if(w!=null){w.setGravity(android.view.Gravity.BOTTOM);w.setLayout(-1,-2);}}d.getButton(-1).setOnClickListener(v->{d.dismiss();b.force=force.isChecked();a.tasks.snapshot(b);start(a,b,false);});
 }

 static JSONArray arr(List<String[]> rows){JSONArray out=new JSONArray();for(String[] r:rows)out.put(new JSONArray(Arrays.asList(r)));return out;}
 static List<String[]> rows(JSONArray a){List<String[]> out=new ArrayList<>();for(int i=0;i<a.length();i++)out.add(strings(a.optJSONArray(i)));return out;}
 static String label(Tasks.Plan b){return (b.list?"列表指定 ":"商品批次 ")+b.id;}
 static void persist(SharedPreferences p,Tasks.Plan b){
  JSONArray shops=new JSONArray();
  for(String[] s:b.stores){String n=s[0];shops.put(new JSONArray().put(new JSONArray(Arrays.asList(s))).put(arr(b.rules.get(n))).put(b.manual.getOrDefault(n,0)).put(new JSONArray(b.cols.getOrDefault(n,Collections.emptyList()))));}
  JSONArray data=new JSONArray().put(b.list).put(shops).put(arr(b.library)).put(b.force).put(b.records.size()).put(b.retry);
  p.edit().putString("job13:"+b.id,data.toString()).apply();
 }
 static Tasks.Plan load(Main a,long id){
  Tasks.Plan b=new Tasks.Plan();b.id=id;JSONArray data=read(a.p,"job13:"+id);b.list=data.optBoolean(0);b.force=data.optBoolean(3);b.retry=data.optBoolean(5);
  b.library=rows(data.optJSONArray(2));for(String[] r:b.library)b.templates.put(r[16],new String[]{r[0].startsWith("无条码-")?"":r[0],r[1]});
  Map<String,String[]> index=new HashMap<>();
  for(int j=0;j<a.p.getInt("size13:"+id,data.optInt(4));j++){String[] r=a.record("r:"+(id+j));if(r.length<18||!r[0].equals(label(b)))throw new IllegalStateException();b.records.add(r);index.put(r[2]+"\n"+r[17],r);}
  JSONArray stores=data.optJSONArray(1);for(int i=0;i<stores.length();i++){
   JSONArray x=stores.optJSONArray(i);String[] s=strings(x.optJSONArray(0));String n=s[0];b.stores.add(s);
   b.manual.put(n,x.optInt(2));b.cols.put(n,new ArrayList<>(Arrays.asList(strings(x.optJSONArray(3)))));
   List<String[]> rules=rows(x.optJSONArray(1));b.rules.put(n,rules);List<String[]> res=new ArrayList<>();b.results.put(n,res);
   for(String[] rule:rules)res.add(Objects.requireNonNull(index.get(n+"\n"+rule[16])));
  }return b;
 }
 static void start(Main a,Tasks.Plan b,boolean resume){
  if(Reader.busy){a.msg("已有任务运行中");return;}
  List<String[]> live=new ArrayList<>();
  for(String[] s:b.stores){String n=s[0];List<String[]> rules=b.rules.get(n),res=b.results.get(n);
   if(!resume){
    List<String> cols=new ArrayList<>();if(b.replaces!=0||b.retry&&b.cols.containsKey(n))cols.addAll(b.cols.getOrDefault(n,Collections.emptyList()));else if(b.list&&a.tasks.enabled("sections:",n)&&!b.retry)ListRun.config(a.p,n).forEach((k,v)->{if(v)cols.add(k);});
    int count=0;for(int i=0;i<rules.size();i++)if(b.force||!hit(a.p,res.get(i),rules.get(i),true))count++;
    int mode=mode(a.p,b,n,count);b.manual.put(n,mode);
    if(mode==3&&count>0&&(!b.list||cols.isEmpty())){List<String[]> pending=new ArrayList<>();for(int i=0;i<rules.size();i++)if(res.get(i)[13].equals("未执行"))pending.add(rules.get(i));
     for(String c:ListRun.config(a.p,n).keySet())if(relevant(a.p,n,c,pending))cols.add(c);}
    b.cols.put(n,cols);
   }
   if(a.p.getBoolean("done13:"+b.id+":"+n,false))continue;
   if(!b.cols.get(n).isEmpty()||Core.remaining(res)>=0)live.add(s);
  }
  if(!resume){if(b.replaces!=0)a.p.edit().putString("state13:"+b.replaces,"已重新开始").apply();persist(a.p,b);b.save(a.p);
   if(b.list){JSONArray cached=new JSONArray();for(String[] row:b.records)if(source(row).equals("历史缓存"))cached.put(new JSONArray().put(row[2]).put("指定商品").put(row[7]).put(Catalog.price(row[9])).put(row[1]).put("历史缓存"));
    a.p.edit().putString("list:"+b.id,cached.toString()).putString("lastList",""+b.id).putString("map:"+b.id,label(b)).apply();}
  }
  a.upc.reset();a.report=null;a.mine.tab=-1;a.lists=b.list;a.showing=false;a.viewList=false;if(!b.records.isEmpty())a.selected="r:"+b.id;a.render();
  if(live.isEmpty()){a.render();a.p.edit().putString("state13:"+b.id,"已完成").apply();if(!b.list)a.upc.openBatch("r:"+b.id);a.msg("已完成，查看查询结果");return;}
  a.p.edit().putString("state13:"+b.id,"未完成").apply();
  Intent it=a.getPackageManager().getLaunchIntentForPackage(Main.pkg);
  if(Reader.instance==null||it==null){a.msg("请检查美团和无障碍服务，再从任务记录继续");return;}
  Reader.instance.startLists(live,false,b);if(Reader.busy)a.startActivity(it);
 }
 static void finishStore(ListRun l,boolean ok){
  Tasks.Plan b=l.jobs;if(b==null)return;String shop=l.shop;SharedPreferences.Editor e=l.p.edit();
  int n=0;
  for(String[] r:b.records)if(r[2].equals(shop)&&!r[14].startsWith("历史缓存")){
   if(Batch.kind(r)==1)confirm(l.p,r);
   if(r[13].equals("未匹配")&&ok&&!r[14].matches(".*(上限|未读全|失败|不完整).*")){
    String k="miss13:"+key(r);int miss=l.p.getInt(k,0)+1;e.putInt(k,miss);
    if(miss>=3)r[14]="疑似下架";else r[14]=miss==1?"本次未找到":"连续2次未找到";
   }if(!r[13].equals("待人工审核"))n++;
  }
  if(ok&&n>0){int hits=0;for(String[] row:b.records)if(row[2].equals(shop)&&Batch.kind(row)==1&&!row[14].startsWith("历史缓存"))hits++;
   e.putInt("success13:"+shop+":"+b.manual.get(shop),100*hits/n);}
  if(ok&&n>0)e.putLong("cost13:"+shop+":"+b.manual.get(shop),(now()-l.started)/n);
  e.putBoolean("done13:"+b.id+":"+shop,true).apply();
 }
 static List<Long> ids(Main a){
  List<Long> ids=new ArrayList<>();for(String k:a.p.getAll().keySet())if(k.startsWith("job13:"))ids.add(Long.parseLong(k.substring(6)));
  Collections.sort(ids,Collections.reverseOrder());return ids;
 }
 static String state(Main a,long id){return a.p.getString("state13:"+id,"未完成");}
 static void remind(Main a){clean(a);for(long id:ids(a))if(state(a,id).equals("未完成")){actions(a,id);break;}}
 static void clean(Main a){
  for(long id:ids(a))if(now()-id>ttl(a.p,2)&&!state(a,id).equals("未完成")&&!a.p.getBoolean("pin13:"+id,false))erase(a,id);
  SharedPreferences.Editor e=a.p.edit();for(String k:a.p.getAll().keySet())if(k.startsWith("trend:")){
   JSONArray t=read(a.p,k),c=t.optJSONArray(6);if(c==null)continue;int n=c.length();while(c.length()>0&&now()-c.optJSONArray(0).optLong(0)>ttl(a.p,3))c.remove(0);
   if(n!=c.length())e.putString(k,t.toString());}e.apply();
 }
 static void erase(Main a,long id){
  SharedPreferences.Editor e=a.p.edit();String label=(read(a.p,"job13:"+id).optBoolean(0)?"列表指定 ":"商品批次 ")+id;
  for(String k:a.p.getAll().keySet())if(k.startsWith("done13:"+id+":")||k.startsWith("part13:"+id+":")||k.startsWith("r:")&&a.p.getString(k,"").startsWith(label+"\ue001"))e.remove(k);
  for(String s:new String[]{"uxTime:","uxTitle:","uxStop:","job13:","pin13:","size13:","state13:","list:","map:","notes:"})e.remove(s+id);
  e.remove("snapshot:"+label).remove("participants:"+label);if(a.p.getString("lastList","").equals(""+id))e.remove("lastList");e.apply();
  if(a.selected!=null&&!a.p.contains(a.selected))a.selected=null;a.report=null;
 }
 static void history(Main a){
  List<Long> ids=ids(a);if(ids.isEmpty()){a.msg("暂无新版任务");return;}
  LinearLayout l=a.mine.form();List<Long> picked=new ArrayList<>();
  AlertDialog d=a.mine.dialog("任务记录",l,"删除勾选");
  for(long id:ids){CheckBox c=a.tasks.box(l,(a.p.getBoolean("pin13:"+id,false)?"★ ":"")+time(id)+" · "+state(a,id),false);
   c.setOnCheckedChangeListener((v,on)->{if(on)picked.add(id);else picked.remove(Long.valueOf(id));});
   Button b=new Button(a);b.setText((read(a.p,"job13:"+id).optBoolean(0)?"列表":"UPC")+" · 查看任务");l.addView(b);b.setOnClickListener(v->{d.dismiss();actions(a,id);});}
  d.getButton(-1).setOnClickListener(v->{if(picked.isEmpty())return;
   new AlertDialog.Builder(a).setMessage("删除 "+picked.size()+" 项任务和对应结果？此操作无法撤销。").setNegativeButton("取消",null).setPositiveButton("删除",(x,j)->{for(long id:picked)erase(a,id);d.dismiss();a.render();}).show();});
 }
 static void actions(Main a,long id){
  Tasks.Plan b;try{b=load(a,id);}catch(Exception ex){a.msg("任务缺少数据，无法恢复");return;}
  boolean pending=state(a,id).equals("未完成"),pin=a.p.getBoolean("pin13:"+id,false);
  int done=0;for(String[] r:b.records)if(!r[13].equals("未执行"))done++;
  String title=state(a,id)+" · "+done+"/"+b.records.size()+" 件\n"+time(id);
  String[] ops={pending?"继续查询（请先回美团首页）":"查看结果","重新开始",pending?"放弃任务":"勾选商品重查",pin?"取消永久保留":"永久保留","查看已有结果"};
  a.mine.choose(title,ops,i->{
   if(i==0&&pending){start(a,b,true);return;}
   if(i==3){a.p.edit().putBoolean("pin13:"+id,!pin).apply();a.msg("已保存");return;}
   if(i==2&&pending){new AlertDialog.Builder(a).setMessage("放弃任务并保留已有结果？").setPositiveButton("放弃",(d,j)->a.p.edit().putString("state13:"+id,"已放弃").apply()).setNegativeButton("取消",null).show();return;}
   if(i==1||i==2){repeat(a,b,i==2);return;}
   a.upc.reset();a.mine.tab=-1;if(b.records.isEmpty()){a.lists=true;a.viewList=true;a.report=""+id;}else{a.selected="r:"+id;a.lists=false;a.showing=true;a.filter=0;a.closed.clear();}a.render();
  });
 }
 static void repeat(Main a,Tasks.Plan old,boolean pick){
  LinearLayout l=a.mine.form();Set<String[]> chosen=new HashSet<>();
  for(String[] r:old.records){if(!pick){chosen.add(r);continue;}CheckBox c=a.tasks.box(l,r[2]+" · "+r[6]+" · "+Batch.state(r),false);c.setOnCheckedChangeListener((w,on)->{if(on)chosen.add(r);else chosen.remove(r);});}
  AlertDialog d=a.mine.dialog(pick?"勾选重查商品":"重新开始，保留旧结果？",l,"下一步");
  d.getButton(-1).setOnClickListener(v->{
   Tasks.Plan b=new Tasks.Plan();b.list=old.list;b.retry=pick;if(!pick){b.replaces=old.id;if(old.list)b.cols.putAll(old.cols);}b.force=true;b.library=old.library;b.templates=old.templates;
   for(String[] s:old.stores){String shop=s[0];List<String[]> rules=new ArrayList<>(),res=new ArrayList<>();
    for(String[] x:old.records)if(chosen.contains(x)&&x[2].equals(shop)){
     for(Goods.Row g:a.mine.g.rows)if(g.uid.equals(x[17])){
      String[] r=x.clone();Arrays.fill(r,7,17,"");r[0]=label(b);r[1]=time(now());r[13]="未执行";
      String err=a.tasks.reason(g,b.list);if(!err.isEmpty()){r[13]="待人工审核";r[14]=err;}else{String[] vals=a.tasks.values(g);rules.add(Spec.rule(g,vals,a.tasks.mask(g,vals)));res.add(r);}
      r[5]=g.v(Goods.UPC);r[6]=g.v(Goods.NAME);b.records.add(r);break;
     }}
    if(!rules.isEmpty()||!pick&&b.list){b.stores.add(s);b.rules.put(shop,rules);b.results.put(shop,res);}
   }
   if(b.records.isEmpty()&&b.stores.isEmpty()){a.msg("没有可重查的商品");return;}
   d.dismiss();preview(a,b);
  });
 }

 static String[] parts={"我的商品库","店铺及栏目配置","匹配规则","人工匹配关系","价格缓存","栏目历史","任务及进度","历史价格与关注","偏好设置","成本、策略与撤销记录"};
 static int part(String k){
  if(k.matches("(?s)(cost143|policy143):.*|undo143"))return 9;
  if(k.matches("(?s)(scan142|follow|same|alarm142):.*|indexed142"))return 7;
  if(k.equals("goods12"))return 0;
  if(k.matches("(?s)(stores|cols:.*|catalog:.*|sections:.*|specific:.*)"))return 1;
  if(k.matches("(?s)(mask|override|scope):.*"))return 2;
  if(k.startsWith("pair:"))return 3;
  if(k.matches("(?s)(price|miss13|raw13):.*"))return 4;
  if(k.startsWith("column13:"))return 5;
  if(k.matches("(?s)(job13|size13|done13|part13|state13|pin13|participants|snapshot|r|list|map|notes):.*|lastList|resumeId|plan|pending"))return 6;
  if(k.startsWith("trend:")||k.startsWith("my14:")||k.startsWith("last14:"))return 7;return 8;
 }
 static Map<String,Object> backup(SharedPreferences p){
  int bits=p.getInt("backup13",1023);Map<String,Object> data=new HashMap<>();
  p.getAll().forEach((k,v)->{if((bits&(1<<part(k)))!=0)data.put(k,v);});data.put("_parts13",bits);return data;
 }
 static void selectBackup(Main a,Runnable next){
  LinearLayout l=a.mine.form();List<CheckBox> cs=new ArrayList<>();for(int i=0;i<parts.length;i++)cs.add(a.tasks.box(l,parts[i],(a.p.getInt("backup13",1023)&1<<i)!=0));
  LinearLayout top=new LinearLayout(a);top.setOrientation(0);
  TextView all=new TextView(a);all.setText("全选");all.setTextColor(0xff116455);all.setTextSize(14);all.setPadding(0,8,40,8);all.setOnClickListener(v->{for(CheckBox c:cs)c.setChecked(true);});top.addView(all);
  TextView none=new TextView(a);none.setText("清空");none.setTextColor(0xff596b66);none.setTextSize(14);none.setPadding(0,8,0,8);none.setOnClickListener(v->{for(CheckBox c:cs)c.setChecked(false);});top.addView(none);
  l.addView(top,0);
  AlertDialog d=a.mine.dialog("选择手动备份内容",l,"下一步");d.getButton(-1).setOnClickListener(v->{int bits=0;for(int j=0;j<cs.size();j++)if(cs.get(j).isChecked())bits|=1<<j;
   if(bits==0){a.msg("至少选择一项");return;}a.p.edit().putInt("backup13",bits).apply();d.dismiss();if((bits&512)!=0)a.profit.guard(next);else next.run();});
 }
}


