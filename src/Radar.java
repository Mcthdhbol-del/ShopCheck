package local.shopcheck;
import android.app.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import java.util.*;
import java.io.*;
import org.json.*;
import static local.shopcheck.Market.*;
import static local.shopcheck.Upc.*;
class Radar {
 final Main a;final SharedPreferences p;final Upc u;final Mine m;
 Radar(Main x){a=x;p=x.p;u=x.upc;m=x.mine;}
 int tab=-1;String q="",brand="",cat="",group="",store="",focus="";
 boolean rank=true;String[] pages={"竞争商品","关注清单","销量排行","调价提醒"};
 static String key(String shop,String title){return shop+"\n"+title.trim();}
 static class Point {
  String time,sales,cols,batch;long value;
  Point(JSONArray x){time=x.optString(0);value=x.optLong(1);sales=x.optString(2);cols=x.optString(3);batch=x.optString(4);}
 }
 class Entry{
  String id,shop,title,brand,cat,group,note,match;List<Point> log=new ArrayList<>();boolean saved,own;
  Entry(String k){id=k;int split=k.indexOf('\n');shop=k.substring(0,split);title=k.substring(split+1);brand=Pulse.brand(title);cat=Pulse.category(title);
   JSONArray meta=Flow.read(p,"follow:"+id);saved=meta.length()>0;group=meta.optString(0,"未分组");note=meta.optString(1);
   match=p.getString("same:"+id,Pulse.group(title,id));JSONArray data=Flow.read(p,"scan142:"+id);
   for(int i=0;i<data.length();i++)if(data.optJSONArray(i)!=null)log.add(new Point(data.optJSONArray(i)));
  }
  Point end(){return log.get(log.size()-1);}
  String delta(){return log.size()<2?"首次记录":Pulse.change(log.get(log.size()-2).sales,end().sales);}
  String cols(){for(int i=log.size()-1;i>=0;i--){String s=log.get(i).cols;if(!s.isEmpty()&&!s.equals("指定商品"))return s;}return "";}
 }
 static void collect(Map<String,TreeMap<String,JSONArray>> raw,String shop,String title,String time,String money,String sales,String cols,String batch){
  long v=cents(money);if(v<0||shop.isEmpty()||title.trim().isEmpty()||Flow.stamp(time)<=0)return;
  TreeMap<String,JSONArray> log=raw.computeIfAbsent(key(shop,title),k->new TreeMap<>());
  JSONArray old=log.get(time);if(old!=null){if(sales.isEmpty())sales=old.optString(2);if(cols.isEmpty())cols=old.optString(3);}
  log.put(time,new JSONArray().put(time).put(v).put(sales).put(cols).put(batch));
 }
 static synchronized int sync(SharedPreferences p,String only){
  Map<String,TreeMap<String,JSONArray>> raw=new HashMap<>();Map<String,?> all=p.getAll();
  for(String k:all.keySet()){
   if(k.startsWith("list:")&&(only==null||k.equals("list:"+only))){
    for(String[] x:ListRun.rows(p,k.substring(5)))if(!x[5].contains("缓存"))collect(raw,x[0],x[2],x[4],x[3],x[6],x[1],k.substring(5));
   }else if(k.startsWith("r:")&&(only==null||k.compareTo("r:"+only)>=0)){
    String[] r=p.getString(k,"").split("\ue001",-1);if(r.length<18||Batch.kind(r)!=1||r[14].startsWith("历史缓存")||r[0].matches(".*(演示|测试).*"))continue;
    String id=r[0].substring(r[0].lastIndexOf(' ')+1);if(only!=null&&!id.equals(only))continue;
    collect(raw,r[2],r[7],r[1],r[9],r[11],"",id);
   }
  }
  SharedPreferences.Editor edit=p.edit();int alerts=0;long enabled=p.getLong("alarmSince",Long.MAX_VALUE);
  long up=p.getLong("alarmUp",0),down=p.getLong("alarmDown",0);int mode=p.getInt("alarmMode",2);
  for(String k:raw.keySet()){
   TreeMap<String,JSONArray> records=raw.get(k);JSONArray stored=Flow.read(p,"scan142:"+k);
   for(int i=0;i<stored.length();i++){JSONArray prev=stored.optJSONArray(i);if(prev!=null)records.putIfAbsent(prev.optString(0),prev);}
   JSONArray out=new JSONArray();long last=-1,base=-1;String batch="";boolean watched=p.contains("follow:"+k);
   long since=p.getBoolean("alarmWatch",true)?Math.max(enabled,Flow.read(p,"follow:"+k).optLong(2,Long.MAX_VALUE)):enabled;
   for(JSONArray x:records.values()){
    String time=x.optString(0);long v=x.optLong(1);String job=x.optString(4);
    boolean same=job.equals(batch)&&!batch.isEmpty();batch=job;
    if(same&&v==last){JSONArray y=out.optJSONArray(out.length()-1);if(y.optString(2).isEmpty()&&!x.optString(2).isEmpty())try{y.put(2,x.optString(2));}catch(Exception ignore){}if(y.optString(3).isEmpty())try{y.put(3,x.optString(3));}catch(Exception ignore){}continue;}
    out.put(x);
    if(Flow.stamp(time)<=since||last<0)base=v;
    else if(!same&&(watched||!p.getBoolean("alarmWatch",true))){
     int trigger=Pulse.trigger(last,base,v,up,down,mode);String ak="alarm142:"+job+"\n"+k;
     if(trigger>0){if(!p.contains(ak)&&job.equals(only)){edit.putString(ak,new JSONArray().put(k).put(time).put(last).put(v).put(base).put(trigger).toString());alerts++;}if((trigger&2)!=0)base=v;}
    }
    last=v;
   }
   edit.putString("scan142:"+k,out.toString());
  }
  if(alerts>0)edit.putInt("alarmNew",p.getInt("alarmNew",0)+alerts);
  edit.apply();return alerts;
 }
 List<Entry> all=new ArrayList<>(),view=new ArrayList<>();List<JSONArray> events=new ArrayList<>();
 void reload(){
  all.clear();events.clear();Set<String> mine=new HashSet<>(),names=new HashSet<>(),uids=new HashSet<>();
  for(Goods.Row x:m.g.rows){names.add(Pulse.canonical(x.v(Goods.NAME)));uids.add(x.uid);}
  Set<String> keys=p.getAll().keySet();
  for(String k:keys)if(k.startsWith("r:")){String[] r=a.record(k);if(r.length>=18&&Batch.kind(r)==1&&uids.contains(r[17]))mine.add(key(r[2],r[7]));}
  else if(k.startsWith("alarm142:")){JSONArray ev=Flow.read(p,k);if(ev.length()>=6)events.add(ev);}
  for(String k:keys)if(k.startsWith("scan142:")&&k.contains("\n")){
   Entry e=new Entry(k.substring(8));if(e.log.isEmpty())continue;
   e.own=mine.contains(e.id)||names.contains(Pulse.canonical(e.title));all.add(e);
  }
  events.sort((x,y)->y.optString(1).compareTo(x.optString(1)));
 }
 void open(int i){tab=i;focus=q=group=brand=cat=store="";rank=true;
  if(!p.getBoolean("indexed142",false)){
   a.render();new Thread(()->{sync(p,null);p.edit().putBoolean("indexed142",true).apply();a.runOnUiThread(()->{if(!a.isDestroyed()&&!a.isFinishing()&&tab>=0&&a.analysis.active)redraw();});}).start();return;}
  redraw();}
 void redraw(){reload();a.render();a.sc.scrollTo(0,0);}
 void back(){if(!focus.isEmpty())focus="";else tab=-1;a.render();a.sc.scrollTo(0,0);}
 void show(){if(!p.getBoolean("indexed142",false)){u.txt(a.box,"正在整理本地查询历史…",16,G);return;}
  LinearLayout h=u.row(a.box);u.tap(h,"‹   ",I,this::back).setTextSize(29);u.left(h,focus.isEmpty()?pages[tab]:"商品历史",21,I);u.tap(h,"导出 Excel",G,this::export);
  if(!focus.isEmpty()){for(Entry e:all)if(e.id.equals(focus)){history(e);return;}u.txt(a.box,"暂无记录",15,S);return;}
  if(tab==3){alerts();return;}
  if(tab==0)u.txt(a.box,"我的商品库未匹配 · 来自列表查询，按店铺保留价格和销量",13,S);
  if(tab==1)a.button("独立查询当前筛选的关注商品",true,v->query());
  if(tab==2)u.txt(a.box,"按页面销量数字排序。带 + 或万的销量按档位展示，月售和已售口径可能不同。",13,S);
  Set<String> brands=new TreeSet<>(),cats=new TreeSet<>(),groups=new TreeSet<>(),shops=new TreeSet<>();List<Entry> pool=new ArrayList<>();
  for(Entry e:all){
   if(tab==0&&(e.own||e.cols().isEmpty())||tab==1&&!e.saved||tab==2&&Pulse.value(e.end().sales)<0)continue;
   pool.add(e);brands.add(e.brand);cats.add(e.cat);groups.add(e.group);shops.add(e.shop);}
  LinearLayout fl=u.row(a.box);u.filter(fl,"品牌",brand,brands,s->brand=s);u.filter(fl,"品类",cat,cats,s->cat=s);u.filter(fl,"店铺",store,shops,s->store=s);if(tab==1)u.filter(fl,"分组",group,groups,s->group=s);
  LinearLayout search=u.row(a.box);EditText text=new EditText(a);text.setSingleLine();text.setHint("搜索商品名称");text.setText(q);search.addView(text);u.flex(text);u.tap(search,"筛选",G,()->{q=m.val(text);redraw();});text.setOnEditorActionListener((v,id,k)->{q=m.val(text);redraw();return true;});
  view.clear();for(Entry e:pool)if((brand.isEmpty()||brand.equals(e.brand))&&(cat.isEmpty()||cat.equals(e.cat))&&(group.isEmpty()||group.equals(e.group))&&(store.isEmpty()||store.equals(e.shop))&&Pulse.canonical(e.title).contains(Pulse.canonical(q)))view.add(e);
  view.sort((x,y)->rank?Long.compare(Pulse.value(y.end().sales),Pulse.value(x.end().sales)):y.end().time.compareTo(x.end().time));
  Map<String,List<Entry>> matches=new LinkedHashMap<>();for(Entry e:view)matches.computeIfAbsent(tab==2?e.id:e.match,k->new ArrayList<>()).add(e);
  LinearLayout tools=u.row(a.box);u.left(tools,matches.size()+" 组 · "+view.size()+" 条",14,S);u.tap(tools,rank?"销量优先 ﹀":"最新优先 ﹀",G,()->{rank=!rank;redraw();});
  if(view.isEmpty())u.txt(a.box,tab==1?"暂无关注商品，可在竞争商品或销量排行中添加。":"暂无符合条件的查询记录",15,S);
  List<List<Entry>> groupsList=new ArrayList<>(matches.values());
  u.lazy(u.layout(a.box,1),groupsList.size(),i->{List<Entry> set=groupsList.get(i);LinearLayout c=u.card(a.box);
   if(set.size()>1)u.txt(c,"同款 · "+set.size()+" 条门店记录",14,G);
   for(Entry e:set){Point x=e.end();u.txt(c,(tab==2?(i+1)+". ":"")+e.title,16,I);u.txt(c,e.shop+" · "+u.time(x.time),13,S);
    u.txt(c,"¥"+price(x.value)+"   "+(x.sales.isEmpty()?"销量未展示":x.sales+"  "+e.delta()),16,G);
    if(e.saved)u.txt(c,e.group+"  "+e.note,13,O);
    LinearLayout ops=u.row(c);u.flex(u.tap(ops,e.saved?"已关注":"＋ 关注",G,()->watch(e)));u.flex(u.tap(ops,"价量历史",G,()->{focus=e.id;redraw();}));u.flex(u.tap(ops,"同款复核",G,()->merge(e)));u.flex(u.tap(ops,"更多",S,()->more(e)));u.line(c);}
  });}
 void watch(Entry e){LinearLayout l=m.form();EditText g=m.field(l,"分组",e.group),note=m.field(l,"备注",e.note);
 AlertDialog d=m.dialog(e.saved?"编辑关注":"加入关注清单",l,"保存");if(e.saved)u.tap(l,"取消关注",R,()->u.confirm("取消关注？保留历史记录。",()->{p.edit().remove("follow:"+e.id).apply();d.dismiss();redraw();}));
 d.getButton(-1).setOnClickListener(v->{p.edit().putString("follow:"+e.id,new JSONArray().put(m.val(g).isEmpty()?"未分组":m.val(g)).put(m.val(note)).put(Flow.read(p,"follow:"+e.id).optLong(2,Flow.now())).toString()).apply();d.dismiss();redraw();});}
 void merge(Entry e){List<Entry> opts=new ArrayList<>();for(Entry x:all)if(!x.shop.equals(e.shop)&&!x.match.equals(e.match)&&(x.cat.equals(e.cat)||x.cat.equals("其他")||e.cat.equals("其他")))opts.add(x);
 opts.sort(Comparator.comparingInt(x->x.brand.equals(e.brand)?0:1));
 List<String> names=new ArrayList<>();names.add("解除同款关系，保持独立");for(Entry x:opts)names.add(x.shop+"\n"+x.title+" · ¥"+price(x.end().value));
 m.choose("人工复核同品类商品",names.toArray(new String[0]),j->{String match=j==0?"solo:"+e.id:opts.get(j-1).match;
 if(j>0)for(Entry y:all)if(y.match.equals(match)&&y.shop.equals(e.shop)){a.msg("该组已包含本店商品，请先解除");return;}
 u.confirm(j==0?"解除该商品的合并关系？":"确认以下商品同款并记住？\n"+e.title+"\n"+opts.get(j-1).title,()->{p.edit().putString("same:"+e.id,match).apply();redraw();});});}
 void more(Entry e){m.choose("商品操作",new String[]{"补充信息并添加到我的商品","查看同款关系","查此商品所在栏目"},i->{if(i==0){if(m.locked){a.msg("商品库不可写");return;}Goods.Row r=new Goods.Row();r.put(Goods.NAME,e.title);r.put(Goods.PRICE,price(e.end().value));m.edit(null,r);}
 else if(i==1){StringBuilder s=new StringBuilder();for(Entry x:all)if(e.match.equals(x.match))s.append(x.shop+"\n"+x.title+"\n\n");u.info(s.toString());}
 else query(Collections.singletonList(e));});}
 void query(){query(view);}
 void query(List<Entry> entries){
  Tasks.Plan b=new Tasks.Plan();b.list=true;b.force=true;b.retry=true;int count=0,n=0;Map<String,Goods.Row> ownMatches=new HashMap<>();Map<String,Goods.Row> byUid=new HashMap<>();
  for(Goods.Row g:m.g.rows)byUid.put(g.uid,g);
  for(String k:p.getAll().keySet())if(k.startsWith("r:")){String[] x=a.record(k);if(x.length>=18&&Batch.kind(x)==1&&byUid.containsKey(x[17]))ownMatches.put(key(x[2],x[7]),byUid.get(x[17]));}
  for(String[] s:Main.shops){Set<String> cols=new LinkedHashSet<>();for(Entry e:entries)if(e.shop.equals(s[0])&&!e.cols().isEmpty()){
   boolean ok=false;for(String x:e.cols().split("、"))if(!x.equals("指定商品")&&!x.isEmpty()){cols.add(x);ok=true;}if(ok)count++;}
   List<String[]> rules=new ArrayList<>(),rows=new ArrayList<>();Set<String> seen=new HashSet<>();
   for(Entry e:entries)if(e.shop.equals(s[0])&&e.cols().isEmpty()){Goods.Row g=ownMatches.get(e.id);if(g==null||!seen.add(g.uid)||!a.tasks.reason(g,true).isEmpty())continue;
    String[] v=a.tasks.values(g),rule=Spec.rule(g,v,a.tasks.mask(g,v)),r=new String[Core.head.length];Arrays.fill(r,"");
    r[0]=Flow.label(b);r[1]=Flow.time(b.id);r[2]=s[0];r[5]=g.v(Goods.UPC);r[6]=g.v(Goods.NAME);r[13]="未执行";r[17]=g.uid;
    rules.add(rule);rows.add(r);b.records.add(r);if(!b.templates.containsKey(g.uid)){b.library.add(rule);b.templates.put(g.uid,new String[]{r[5],r[6]});}count++;}
   if(cols.isEmpty()&&rules.isEmpty())continue;n+=cols.size();b.stores.add(s);b.rules.put(s[0],rules);b.results.put(s[0],rows);b.cols.put(s[0],new ArrayList<>(cols));b.manual.put(s[0],2);}
  if(count==0){a.msg("暂无可查询的来源栏目，需先按列表查询已添加店铺");return;}
  u.confirm("独立刷新 "+count+" 条商品，涉及 "+b.stores.size()+" 家店铺、"+n+" 个栏目，另有 "+b.records.size()+" 件按已匹配商品查询。保留原查询勾选。"+(count<entries.size()?"跳过无来源栏目或已移除店铺的 "+(entries.size()-count)+" 条。":""),()->{tab=-1;a.analysis.active=false;a.tasks.snapshot(b);Flow.start(a,b,false);});}
 void history(Entry e){
  u.txt(a.box,e.title,17,I);u.txt(a.box,e.shop+" · "+e.cols(),13,S);
  LinearLayout panel=u.card(a.box);
  u.txt(panel,"价格与销量走势",16,I);u.txt(panel,"绿线为价格，橙线为销量或销量档位。两条线独立缩放，按查询顺序排列。",12,S);
  if(e.log.size()<2)u.txt(panel,"再次查询后可查看走势",14,S);
  else panel.addView(new View(a){
   protected void onDraw(Canvas c){Paint paint=new Paint(1);paint.setStrokeWidth(u.d(2));int w=getWidth()-u.d(16),h=getHeight()-u.d(20);c.translate(u.d(8),u.d(10));
    for(int v=0;v<2;v++){long min=Long.MAX_VALUE,max=-1;for(Point x:e.log){long y=v==0?x.value:Pulse.value(x.sales);if(y>=0){min=Math.min(min,y);max=Math.max(max,y);}}
     paint.setColor(v==0?G:O);float px=-1,py=0;String last="";
     for(int i=0;i<e.log.size();i++){Point x=e.log.get(i);long y=v==0?x.value:Pulse.value(x.sales);if(y<0){px=-1;continue;}
      float xx=(float)i*w/(e.log.size()-1),yy=max==min?h*(v==0?.35f:.65f):h*(1-(float)(y-min)/(max-min));
      if(px>=0&&(v==0||last.contains("月售")==x.sales.contains("月售")))c.drawLine(px,py,xx,yy,paint);c.drawCircle(xx,yy,u.d(3),paint);px=xx;py=yy;last=x.sales;
     }
    }
   }
  },-1,u.d(150));
  u.txt(a.box,"查询记录 · 仅展示实际读取",16,I);
  for(int i=e.log.size()-1;i>=0;i--){Point x=e.log.get(i);Point prev=i>0?e.log.get(i-1):null;LinearLayout c=u.card(a.box);
   u.txt(c,x.time.replace("T"," "),13,S);u.txt(c,"¥"+price(x.value)+"    "+(x.sales.isEmpty()?"销量未展示":x.sales),16,I);
   if(prev!=null)u.txt(c,"价格 "+signed(x.value-prev.value)+" 元   销量 "+Pulse.change(prev.sales,x.sales),13,G);}
 }
 void alerts(){
  LinearLayout l=u.card(a.box);long up=p.getLong("alarmUp",0),down=p.getLong("alarmDown",0);
  u.txt(l,up==0&&down==0?"提醒未开启":"涨价 "+price(up)+" 元 · 降价 "+price(down)+" 元",16,I);
  u.txt(l,new String[]{"单次","累计","单次及累计"}[p.getInt("alarmMode",2)]+" · "+(p.getBoolean("alarmWatch",true)?"仅关注商品":"全部商品"),14,S);
  u.tap(l,"设置调价提醒 ›",G,this::setup);
  if(events.isEmpty())u.txt(a.box,"暂无提醒记录",14,S);
  u.lazy(u.layout(a.box,1),events.size(),i->{JSONArray x=events.get(i);LinearLayout c=u.card(a.box);
   u.txt(c,x.optString(0),15,I);u.txt(c,reason(x)+" · "+u.time(x.optString(1)),13,S);
   long cur=x.optLong(3),prev=x.optLong(2),base=x.optLong(4);
   u.txt(c,"¥"+price(prev)+" → ¥"+price(cur),17,cur>prev?R:G);
   u.txt(c,"单次 "+signed(cur-prev)+" 元  ·  累计 "+signed(cur-base)+" 元",14,S);
   c.setOnClickListener(v->{focus=x.optString(0);redraw();});});
 }
 String reason(JSONArray x){return new String[]{"","单次触发","累计触发","单次及累计触发"}[x.optInt(5)];}
 void setup(){LinearLayout l=m.form();EditText[] fields=new EditText[2];
 for(int i=0;i<2;i++){fields[i]=m.field(l,i==0?"涨价金额（元）":"降价金额（元）",price(p.getLong(i==0?"alarmUp":"alarmDown",0)));fields[i].setInputType(8194);}
 Spinner mode=new Spinner(a);mode.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,new String[]{"单次","累计","单次或累计"}));mode.setSelection(p.getInt("alarmMode",2));l.addView(mode);
 CheckBox watch=a.tasks.box(l,"仅关注商品",p.getBoolean("alarmWatch",true));
 u.txt(l,"金额填 0 关闭该方向。保存后以上一次实查价为起点，累计触发后重新计价。仅在查询后显示摘要。",13,S);
 AlertDialog d=m.dialog("调价提醒",l,"保存");d.getButton(-1).setOnClickListener(v->{long up=cents(m.val(fields[0])),down=cents(m.val(fields[1]));if(up<0||down<0){a.msg("请输入非负金额");return;}
 p.edit().putLong("alarmUp",up).putLong("alarmDown",down).putInt("alarmMode",mode.getSelectedItemPosition()).putBoolean("alarmWatch",watch.isChecked()).putLong("alarmSince",Flow.now()).apply();d.dismiss();redraw();});}
 String sheet;String[] header;List<String[]> output;
 void export(){
  output=new ArrayList<>();sheet=focus.isEmpty()?pages[tab]:"价量历史";
  if(focus.isEmpty()&&tab==3){header=new String[]{"店铺","查询时间","商品名称","当前价格","上次价格","单次差价","累计差价","触发原因"};
   for(JSONArray x:events){String[] id=x.optString(0).split("\n",2);output.add(new String[]{id[0],x.optString(1),id[1],price(x.optLong(3)),price(x.optLong(2)),signed(x.optLong(3)-x.optLong(2)),signed(x.optLong(3)-x.optLong(4)),reason(x)});}
  }else{header=new String[]{"门店名称","来源栏目","商品名称","当前价格","查询时间","销量原文","销量变化","价格变化","品牌","品类","关注分组","备注","商品库匹配","同款组"};
   Map<String,Integer> ids=new LinkedHashMap<>();for(Entry e:focus.isEmpty()?view:all){if(!focus.isEmpty()&&!focus.equals(e.id))continue;
    for(int j=focus.isEmpty()?e.log.size()-1:0;j<e.log.size();j++){Point x=e.log.get(j),prev=j==0?null:e.log.get(j-1);
     output.add(new String[]{e.shop,x.cols,e.title,price(x.value),x.time,x.sales,prev==null?"":Pulse.change(prev.sales,x.sales),prev==null?"":signed(x.value-prev.value),e.brand,e.cat,e.saved?e.group:"",e.note,e.own?"已匹配":"我的商品库未匹配","组"+ids.computeIfAbsent(e.match,k->ids.size()+1)});}}
  }
  if(output.isEmpty()){a.msg("暂无记录可导出");return;}
  a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,sheet+".xlsx"),42);
 }
 void write(android.net.Uri uri)throws Exception{if(output==null){a.msg("请重新选择导出");return;}Catalog.excel(a.getContentResolver().openOutputStream(uri,"wt"),output,sheet,header);a.msg("已导出 "+output.size()+" 条记录");}
}