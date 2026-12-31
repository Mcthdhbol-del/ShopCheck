package local.shopcheck;
import android.app.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.*;
import static local.shopcheck.Goods.*;
import static local.shopcheck.Market.*;
class ListUi extends Upc {
 String page="",expanded="",manage="",batch="",term="",hstore="",hday="",hstate="";
 boolean only,editing;
 Set<String> picked=new HashSet<>(),deleted=new HashSet<>(),selectedRows=new HashSet<>();
 Map<String,Row> goods=new LinkedHashMap<>();
 ListUi(Main a){super(a,a.upc.foot);}
 void reset(){super.reset();page=expanded=manage=term="";only=editing=false;picked.clear();deleted.clear();selectedRows.clear();detail=null;}
 void go(String x){if(page.isEmpty())homeY=a.sc.getScrollY();page=x;move(0);}
 boolean back(){
 if(detail!=null){detail=null;move(summaryY);}
 else if(page.equals("results")&&history){page="history";move(histY);}
 else if(!page.isEmpty()){page="";history=false;editing=false;move(homeY);}
 else return false;return true;}
 int histY;
 void render(){
 pad(root,12,9);goods.clear();for(Row r:m.g.rows)goods.put(r.uid,r);
 if(!page.isEmpty())a.nav.setVisibility(8);
 if(page.equals("manage"))managePage();else if(page.equals("settings"))prefs();
 else if(page.equals("history"))past();else if(page.equals("results"))results();else home();
 }
 boolean enabled(String s){return p.getBoolean("listOn:"+s,true);}
 int count(Map<String,Boolean> map){return Collections.frequency(map.values(),true);}
 Map<String,Boolean> data(String s,boolean products){
 Map<String,Boolean> map=products?t.items(true,s):ListRun.config(p,s);
 if(products)map.keySet().retainAll(goods.keySet());return map;}
 int number(String s,boolean products){return t.enabled(products?"specific:":"sections:",s)?count(data(s,products)):0;}
 String summary(int n,int c,int g){return n+" 家店铺  ·  "+c+" 个栏目  ·  "+g+" 件商品";}
 void openPart(String k){expanded=expanded.equals(k)?"":k;term="";only=false;picked.clear();editing=false;a.render();}
 List<String> ids(){List<String> out=new ArrayList<>();for(String k:p.getAll().keySet())if(k.matches("list:[0-9]+"))out.add(k.substring(5));Collections.sort(out,Collections.reverseOrder());return out;}
 void home(){
 LinearLayout top=row(root);left(top,"按列表查",25,I);tap(top,"⚙",I,()->go("settings")).setTextSize(26);
 int n=0,c=0,g=0;StringBuilder[] hints={new StringBuilder(),new StringBuilder(),new StringBuilder()};
 for(String[] ss:Main.shops){String s=ss[0];int cc=number(s,false),gg=number(s,true);if(enabled(s)&&cc+gg>0){
 n++;c+=cc;g+=gg;hints[0].append(s+"\n");
 for(int j=1;j<=2;j++){if(j==1?cc==0:gg==0)continue;hints[j].append(s+"\n");for(Map.Entry<String,Boolean> e:data(s,j==2).entrySet())if(e.getValue())hints[j].append(" · "+(j==2?goods.get(e.getKey()).v(NAME):e.getKey())+"\n");}
 }}
 LinearLayout hero=card(root);hero.setBackground(bg(G,16));LinearLayout bar=row(hero);left(bar,"本次查询计划",18,W);txt(bar,n>0?"✓ 已就绪":"待配置",13,L);
 LinearLayout stats=row(hero);int[] nums={n,c,g};String[] lab={"查询店铺","已选栏目","指定商品"};
 for(int j=0;j<3;j++){int z=j;LinearLayout col=layout(stats,1);flex(col);col.setGravity(17);txt(col,""+nums[j],26,W);txt(col,lab[j],13,W);col.setOnClickListener(v->info(hints[z].length()==0?"暂无选择":hints[z].toString()));}
 if(n<Main.shops.size()){line(hero);txt(hero,"另有 "+(Main.shops.size()-n)+" 家店铺未参与查询",13,L);}
 List<String> ids=ids();if(!ids.isEmpty())recent(ids.get(0));
 LinearLayout shops=row(root);left(shops,"查询店铺",19,I);
 boolean all=!Main.shops.isEmpty()&&Main.shops.stream().allMatch(s->enabled(s[0]));
 tap(shops,all?"全部关闭   ":"全部开启   ",G,()->{SharedPreferences.Editor e=p.edit();for(String[] s:Main.shops)e.putBoolean("listOn:"+s[0],!all);e.apply();a.render();});tap(shops,"管理店铺",G,a::editStores);
 for(String[] s:Main.shops)store(s[0]);
 if(Main.shops.isEmpty())btn(row(root),"＋ 添加店铺",true,a::editStores);
 TextView x=txt(foot,"已选 "+summary(n,c,g),13,S);x.setGravity(17);x.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));
 LinearLayout f=row(foot);btn(f,"查询设置",false,()->go("settings"));TextView start=btn(f,Reader.busy?"查看查询进度":"开始列表查询",true,()->{if(Reader.busy){showProgress();return;}t.launch(true);});
 ((LinearLayout.LayoutParams)start.getLayoutParams()).weight=2;start.setEnabled(n>0||Reader.busy);start.setAlpha(start.isEnabled()?1f:.45f);
 }
 void showProgress(){Reader r=Reader.instance;if(r!=null&&r.listing!=null)info(r.listing.shop+"\n"+r.listing.message);}
 void store(String s){
 LinearLayout c=card(root),h=row(c);left(h,s,16,I);toggle(h,enabled(s),v->{p.edit().putBoolean("listOn:"+s,v).apply();a.render();});
 if(!enabled(s))txt(c,"已暂停 · 保留原有配置",13,O);
 for(boolean prod:new boolean[]{false,true}){
 String k=prod?t.key(true,s):s;Map<String,Boolean> map=data(s,prod);boolean open=expanded.equals(k);
 line(c);LinearLayout r=row(c);left(r,prod?"指定商品":"栏目查询",16,I);txt(r,count(map)+"/"+map.size()+(open?"  收起":"  ›"),14,G);r.setMinimumHeight(d(43));r.setOnClickListener(v->openPart(k));
 String pref=(prod?"specific:":"sections:")+s;
 if(!p.getBoolean(pref,true)){tap(c,"已停用 · 点击恢复",O,()->{p.edit().putBoolean(pref,true).apply();a.render();});}
 if(open){editor(c,s,prod,false);continue;}
 List<String> names=new ArrayList<>();for(String q:map.keySet())if(map.get(q))names.add(prod?goods.get(q).v(NAME):q);
 if(names.isEmpty())tap(c,prod?"＋ 选择指定商品":"＋ 选择查询栏目",G,()->openPart(k));
 else if(prod)txt(c,names.get(0)+(names.size()>1?" 等"+names.size()+"件":""),13,S).setOnClickListener(v->openPart(k));
 else{LinearLayout chips=row(c);int j=0;for(String name:names){if(j==3)break;chip(chips,name,false,()->openPart(k));j++;}if(names.size()>3)chip(chips,"+"+(names.size()-3),false,()->openPart(k));}
 }}
 void chip(LinearLayout l,String name,boolean on,Runnable run){TextView v=btn(l,name,on,run);v.setTextSize(13);v.setMinHeight(d(34));v.setMinimumHeight(d(34));v.setMaxLines(2);v.setEllipsize(android.text.TextUtils.TruncateAt.END);}
 void searchIn(LinearLayout l,String hint,String val,java.util.function.Consumer<String> fn){
 LinearLayout old=root;root=l;search(val,fn);root=old;EditText e=(EditText)l.getChildAt(l.getChildCount()-1);e.setHint(hint);e.setBackground(bg(0xffeff2f3,12));}
 Set<String> manual(String s){return new HashSet<>(p.getStringSet("custom15:"+s,Collections.emptySet()));}
 void managePage(){header("栏目管理");txt(root,manage,17,I);txt(root,"共 "+ListRun.config(p,manage).size()+" 个栏目 · "+p.getString("fetched15:"+manage,"暂无获取时间"),13,S);editor(card(root),manage,false,true);}
 void editor(LinearLayout l,String s,boolean prod,boolean admin){
 String k=prod?t.key(true,s):s;Map<String,Boolean> map=data(s,prod);
 LinearLayout results=new LinearLayout(a);results.setOrientation(1);
 Runnable[] draw=new Runnable[1];
 Runnable save=()->{ListRun.saveConfig(p,k,map);p.edit().putBoolean((prod?"specific:":"sections:")+s,true).apply();a.render();};
 draw[0]=()->{
 results.removeAllViews();List<String> visible=new ArrayList<>();for(String id:map.keySet()){
 String name=prod?goods.get(id).v(NAME)+" "+goods.get(id).v(UPC):id;
 if((!only||map.get(id))&&name.toLowerCase(Locale.ROOT).contains(term.toLowerCase(Locale.ROOT)))visible.add(id);}
 LinearLayout r=row(results);boolean bulk=admin||prod&&editing;
 boolean all=!visible.isEmpty()&&visible.stream().allMatch(id->bulk?picked.contains(id):map.get(id));
 tap(r,all?"☑ 全选":"☐ 全选",G,()->{if(bulk){if(all)picked.removeAll(visible);else picked.addAll(visible);draw[0].run();}else{visible.forEach(id->map.put(id,!all));save.run();}});
 if(!admin){left(r,"",12,S);tap(r,only?"✓ 仅看已选":"仅看已选",only?G:S,()->{only=!only;draw[0].run();});}
 left(r,"",12,S);
 if(admin)tap(r,"批量删除 "+picked.size(),R,()->remove(s,k,map,new HashSet<>(picked),false));
 else if(prod)tap(r,editing?"退出管理":"批量管理",G,()->{editing=!editing;picked.clear();draw[0].run();});
 else tap(r,"管理栏目",G,()->{manage=s;only=false;term="";picked.clear();editing=false;go("manage");});
 if(prod&&editing)btn(row(results),"移除所选 "+picked.size()+" 件",false,()->remove(s,k,map,new HashSet<>(picked),true));
 if(visible.isEmpty())txt(results,"暂无符合条件的"+(prod?"商品":"栏目"),14,S);
 Set<String> auto=new HashSet<>(Arrays.asList(Flow.strings(Flow.read(p,"catalog:"+s)))),custom=manual(s);
 int cols=a.getResources().getDisplayMetrics().widthPixels>=d(390)?4:3;
 LinearLayout group=null;int i=0;
 for(String id:visible){
 boolean on=bulk?picked.contains(id):map.get(id);
 Runnable flip=()->{if(bulk){if(on)picked.remove(id);else picked.add(id);draw[0].run();}else{map.put(id,!on);save.run();}};
 if(!prod&&!admin){if(i++%cols==0)group=row(results);chip(group,(on?"✓ ":"")+id,on,flip);if(!on)group.getChildAt(group.getChildCount()-1).setBackground(bg(0xffedf0ef,10));continue;}
 line(results);LinearLayout b=row(results);Row item=goods.get(id);
 String name=prod?item.v(NAME):id;CheckBox cb=new CheckBox(a);cb.setChecked(on);b.addView(cb);cb.setOnClickListener(v->flip.run());
 LinearLayout title=layout(b,1);flex(title);txt(title,name,15,I);
 txt(title,prod?money(item.v(PRICE))+" · "+item.v(UPC):custom.contains(id)?"手动添加":auto.contains(id)?"自动获取":"待确认",12,S);
 title.setOnClickListener(v->{if(prod&&!bulk)info(name+"\n"+item.v(UPC)+"\n我的售价 "+money(item.v(PRICE)));else flip.run();});
 tap(b,"  ⋮  ",G,()->m.choose(name,new String[]{prod?"匹配规则":"编辑名称",prod?"移除":"删除"},j->{if(j==0){if(prod)t.configure(item,0);else a.editColumn(s,ListRun.config(p,s),id);}else remove(s,k,map,Collections.singleton(id),prod);})).setTextSize(21);
 }
 if(group!=null)while(group.getChildCount()<cols)flex(txt(group,"",12,S));
 };
 searchIn(l,prod?"搜索商品名称或 UPC":"搜索栏目名称",term,q->{term=q;draw[0].run();});l.addView(results,-1,-2);draw[0].run();
 LinearLayout actions=row(l);if(prod)btn(actions,"＋ 从我的商品添加",false,()->addGoods(s,map));else{
 btn(actions,admin?"重新获取栏目":"获取栏目",false,()->a.launchLists(s));btn(actions,"＋ 添加栏目",false,()->a.editColumn(s,ListRun.config(p,s),""));}
 }
 void remove(String s,String key,Map<String,Boolean> map,Set<String> ids,boolean prod){
 if(ids.isEmpty()){a.msg("请先勾选");return;}confirm(prod?"从此店查询清单移除 "+ids.size()+" 件商品？商品库将保留。":"删除 "+ids.size()+" 个栏目及其勾选配置？",()->{
 Set<String> custom=manual(s);for(String id:ids){map.remove(id);if(!prod)custom.remove(id);}
 if(!prod)p.edit().putStringSet("custom15:"+s,custom).apply();ListRun.saveConfig(p,key,map);picked.clear();a.render();});}
 void addGoods(String s,Map<String,Boolean> map){
 LinearLayout l=m.form(),items=layout(l,1);Set<String> add=new HashSet<>();
 searchIn(l,"搜索商品名称或 UPC","",q->{});l.removeView(items);l.addView(items);
 EditText e=(EditText)l.getChildAt(0);Runnable draw=()->{items.removeAllViews();for(Row r:goods.values())if(!map.containsKey(r.uid)&&(r.v(NAME)+r.v(UPC)).contains(e.getText().toString()))t.box(items,r.v(NAME)+" · "+money(r.v(PRICE)),add.contains(r.uid)).setOnCheckedChangeListener((v,on)->{if(on)add.add(r.uid);else add.remove(r.uid);});};
 e.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){}public void afterTextChanged(android.text.Editable s){draw.run();}});draw.run();
 if(items.getChildCount()==0){a.msg("没有可添加的商品");return;}
 AlertDialog dlg=m.dialog("添加到 "+s,l,"确认添加");dlg.getButton(-1).setOnClickListener(v->{for(String id:add)map.put(id,true);ListRun.saveConfig(p,t.key(true,s),map);dlg.dismiss();a.render();});}
 static int option(SharedPreferences p,String s,String key,int fallback){
 return p.getInt("ls15:"+s+":"+key,p.getInt("ls15::"+key,fallback));}
 static long ttl(SharedPreferences p,String s,int i){return option(p,s,"ttl"+i,p.getInt("ttl"+i,Flow.def[i]))*(i==0?3600000L:86400000L);}
 void prefs(){
 header("查询设置");LinearLayout l=card(root);set(l,"全局默认参数  ›",()->parameters(""));
 for(String[] pair:new String[][]{{"显示本屏重复数量","dup15"},{"查询完成通知","notify15"}}){
 LinearLayout b=row(l);left(b,pair[0],15,I);toggle(b,p.getBoolean(pair[1],true),on->{p.edit().putBoolean(pair[1],on).apply();if(on&&pair[1].equals("notify15"))permission();});}
 txt(root,"店铺独立设置",17,I);LinearLayout shops=card(root);
 for(String[] ss:Main.shops){String s=ss[0];setting(shops,s,p.contains("ls15:"+s+":mode")?"已单独设置":"跟随全局",null,()->parameters(s));}
 btn(row(root),"恢复默认设置",false,()->confirm("恢复全部列表设置？已选商品与栏目不变。",()->{SharedPreferences.Editor e=p.edit();for(String k:p.getAll().keySet())if(k.startsWith("ls15:"))e.remove(k);e.remove("notify15").remove("dup15").remove("tabs15").apply();a.render();}));}
 void permission(){if(android.os.Build.VERSION.SDK_INT>=33&&a.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0&&!p.getBoolean("asked15",false)){p.edit().putBoolean("asked15",true).apply();a.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},155);}}
 Spinner spinner(LinearLayout l,String label,String[] opts,int index){txt(l,label,14,S);Spinner v=new Spinner(a);v.setAdapter(new ArrayAdapter<String>(a,android.R.layout.simple_spinner_dropdown_item,opts));v.setSelection(Math.max(0,index));l.addView(v,-1,d(44));return v;}
 void parameters(String s){
 LinearLayout l=m.form();String key="ls15:"+s+":";
 Spinner mode=spinner(l,"查询模式",Flow.modes,option(p,s,"mode",0)),speed=spinner(l,"查询速度",new String[]{"0.5×","0.75×","1.0×","1.25×","1.5×"},option(p,s,"rate",p.getInt("rate13",2)));
 EditText[] edits=new EditText[2];for(int j=0;j<2;j++){edits[j]=m.field(l,Flow.labels[j],""+option(p,s,"ttl"+j,p.getInt("ttl"+j,Flow.def[j])));edits[j].setInputType(2);}
 AlertDialog dialog=m.dialog(s.isEmpty()?"全局默认参数":s,l,"保存");
 if(!s.isEmpty())btn(row(l),"恢复跟随全局",false,()->{SharedPreferences.Editor e=p.edit();for(String k:new String[]{"mode","rate","ttl0","ttl1"})e.remove(key+k);e.apply();dialog.dismiss();a.render();});
 dialog.getButton(-1).setOnClickListener(v->{SharedPreferences.Editor e=p.edit();for(int j=0;j<2;j++)try{int n=Integer.parseInt(m.val(edits[j]));if(n<1||n>8760)throw new Exception();e.putInt(key+"ttl"+j,n);}catch(Exception ex){edits[j].setError("请输入 1 到 8760");return;}
 e.putInt(key+"mode",mode.getSelectedItemPosition()).putInt(key+"rate",speed.getSelectedItemPosition()).apply();dialog.dismiss();a.render();});}
 void bottom(AlertDialog d){android.view.Window w=d.getWindow();if(w!=null){w.setGravity(Gravity.BOTTOM);w.setLayout(-1,-2);w.setBackgroundDrawable(bg(W,22));}}
 void historyPage(){history=true;deleted.clear();hday=hstate=hstore="";go("history");}
 void recent(String id){LinearLayout c=card(root),r=row(c);left(r,"最近查询",17,I);tap(r,"历史记录 ›",G,this::historyPage);
 List<String[]> list=ListRun.rows(p,id);Set<String> stores=stores(id,list);int rev=reviews(id);
 txt(c,time(Flow.time(Long.parseLong(id)))+" · "+stores.size()+" 家店铺 · "+list.size()+" 件商品 · "+state(id),13,S);
 LinearLayout b=row(c);btn(b,"查询结果",false,()->openResult(id));TextView v=btn(b,rev>0?"待复核 "+rev:"比价与复核",false,()->review(id,rev>0));if(rev>0){v.setTextColor(O);v.setBackground(bg(0xffffefdb,10));}btn(b,"导出",false,()->exportAll(id));}
 Set<String> stores(String id,List<String[]> rows){Set<String> set=new LinkedHashSet<>();for(String[] x:rows)set.add(x[0]);JSONArray job=Flow.read(p,"job13:"+id).optJSONArray(1);if(job!=null)for(int i=0;i<job.length();i++)set.add(job.optJSONArray(i).optJSONArray(0).optString(0));return set;}
 String state(String id){return p.getString("state13:"+id,"历史批次");}
 List<String> records(String id){List<String> out=new ArrayList<>();for(int i=0;i<p.getInt("size13:"+id,0);i++){String k="r:"+(Long.parseLong(id)+i);String[] r=a.record(k);if(r.length>=18&&r[0].equals("列表指定 "+id))out.add(k);}return out;}
 int reviews(String id){int n=0;for(String k:records(id))if(Batch.kind(a.record(k))==2)n++;return n;}
 void review(String id,boolean pending){a.linked("列表指定 "+id);if(!a.lists&&pending){a.filter=2;a.render();}}
 void past(){
 header("历史记录");Set<String> shops=new LinkedHashSet<>(),dates=new LinkedHashSet<>(),states=new LinkedHashSet<>();List<String> ids=ids();
 Map<String,Set<String>> participants=new HashMap<>();
 for(String id:ids){Set<String> names=stores(id,ListRun.rows(p,id));shops.addAll(names);participants.put(id,names);dates.add(Flow.time(Long.parseLong(id)).substring(0,10));states.add(state(id));}
 LinearLayout bar=row(root);filter(bar,"店铺",hstore,shops,v->hstore=v);filter(bar,"日期",hday,dates,v->hday=v);filter(bar,"状态",hstate,states,v->hstate=v);
 if(!deleted.isEmpty())btn(row(foot),"删除所选 "+deleted.size()+" 批",false,()->confirm("删除所选查询任务与结果？无法撤销。",()->{for(String id:deleted)Flow.erase(a,Long.parseLong(id));deleted.clear();a.render();}));
 String last="";
 for(String id:ids){long n=Long.parseLong(id);String dt=Flow.time(n),day=dt.substring(0,10);Set<String> names=participants.get(id);
 if(!hstore.isEmpty()&&!names.contains(hstore)||!hday.isEmpty()&&!day.equals(hday)||!hstate.isEmpty()&&!state(id).equals(hstate))continue;
 if(!day.equals(last)){txt(root,day,17,I);last=day;}
 LinearLayout c=card(root),r=row(c);CheckBox check=t.box(r,dt.substring(11,16),deleted.contains(id));check.setOnCheckedChangeListener((x,v)->{if(v)deleted.add(id);else deleted.remove(id);a.render();});flex(check);
 boolean resume=state(id).equals("未完成");txt(r,state(id),14,resume?O:G);tap(r,"   ⋮",G,()->Flow.actions(a,n));
 txt(c,String.join("、",names),15,I);List<Item> rows=read(id);int count=0;for(Item item:rows)if(item.change!=NONE&&item.change!=0)count++;
 long sec=p.getLong("uxTime:"+id,0);txt(c,rows.size()+" 件 · "+reviews(id)+" 待复核 · "+count+" 件价格变化"+(sec>0?" · "+duration(sec):""),13,S);
 LinearLayout b=row(c);btn(b,"查看结果",false,()->openResult(id));btn(b,"导出",false,()->exportAll(id));if(p.contains("job13:"+id))btn(b,resume?"继续查询":"再次查询",true,()->{if(Reader.busy){showProgress();return;}try{Tasks.Plan plan=Flow.load(a,n);if(resume)confirm("请确认美团在首页，从上次进度继续？",()->Flow.start(a,plan,true));else Flow.repeat(a,plan,false);}catch(Exception ex){a.msg("历史配置不完整");}});
 }if(last.isEmpty())txt(root,"暂无符合条件的记录",15,S);}
 static String duration(long sec){return sec/60+"分"+sec%60+"秒";}
 static String[] sorts={"默认采集顺序","价格从低到高","价格从高到低","销量从高到低","销量从低到高","涨价最多","降价最多","对方比我便宜最多","对方比我贵最多"};
 static class Item{
 String[] x,r;String key,record;long value,sold,previous=NONE,own=NONE,change=NONE,diff=NONE;int status;boolean named;
 Item(String[] row){x=row;key=Radar.key(x[0],x[2]);value=cents(x[3]);sold=Pulse.value(x[6]);}
 long order(int sort){switch(sort){case 1:case 2:return value;case 3:case 4:return sold<0?NONE:sold;case 5:case 6:return change;default:return diff;}}
 String state(){return status==1?"已匹配":status==2?"待复核":"未匹配";}
 String uid(){return key+"\n"+x[3];}
 }
 static int compare(Item x,Item y,int sort){if(sort==0)return 0;long a=x.order(sort),b=y.order(sort);if(a==NONE||b==NONE)return a==b?0:a==NONE?1:-1;
 return Long.compare(a,b)*(sort==2||sort==3||sort==5||sort==8?-1:1);}
 List<Item> read(String id){
 Map<String,String> map=new HashMap<>();Set<String> names=new HashSet<>();JSONArray stores=Flow.read(p,"job13:"+id).optJSONArray(1);
 if(stores!=null)for(int j=0;j<stores.length();j++){JSONArray store=stores.optJSONArray(j);String s=store.optJSONArray(0).optString(0);JSONArray rules=store.optJSONArray(1);for(int i=0;i<rules.length();i++)names.add(s+"\n"+rules.optJSONArray(i).optString(16));}
 for(String k:records(id)){String[] r=a.record(k);if(!r[7].isEmpty()){String key=Radar.key(r[2],r[7]);if(!map.containsKey(key)||Batch.kind(r)==1)map.put(key,k);}}
 List<Item> out=new ArrayList<>();for(String[] x:ListRun.rows(p,id)){
 Item item=new Item(x);out.add(item);item.record=map.get(item.key);item.named=x[1].contains("指定商品");
 if(item.record!=null){String[] r=item.r=a.record(item.record);int kind=Batch.kind(r);item.status=kind==1?1:kind==2?2:0;item.named|=names.contains(x[0]+"\n"+r[17]);
 Row own=goods.get(r[17]);if(item.status==1&&own!=null)item.own=cents(own.v(PRICE));}
 if(item.own!=NONE&&item.value!=NONE)item.diff=item.value-item.own;
 JSONArray log=Flow.read(p,"scan142:"+item.key);for(int j=log.length()-1;j>=0;j--){JSONArray v=log.optJSONArray(j);if(v!=null&&!id.equals(v.optString(4))&&v.optString(0).compareTo(x[4])<0){item.previous=v.optLong(1);if(item.value!=NONE)item.change=item.value-item.previous;break;}}
 }return out;}
 List<Item> items=new ArrayList<>(),shown=new ArrayList<>();String shopFilter="",colFilter="",q="";int order;
 int[] filters=new int[5];String[] ranges={"","","",""};
 void openResult(String id){if(history)histY=a.sc.getScrollY();batch=id;a.report=id;selectedRows.clear();q=colFilter=shopFilter="";Arrays.fill(filters,0);Arrays.fill(ranges,"");order=p.getInt("listSort15",0);limit=35;detail=null;go("results");}
 static boolean test(Item i,int[] f,String[] ranges){
 if(f[0]!=0&&f[0]!=(i.status==0?2:i.status==1?1:3))return false;
 if(f[1]==1&&i.x[1].equals("指定商品")||f[1]==2&&!i.named)return false;
 if(f[2]!=0&&(i.diff==NONE||Long.compare(i.diff,0)+2!=f[2]))return false;
 if(f[3]!=0&&f[3]!=(i.change==NONE?4:i.change>0?1:i.change<0?2:3))return false;
 if(f[4]!=0&&f[4]!=(i.x[5].contains("缓存")?2:1))return false;
 for(int j=0;j<4;j++)if(!ranges[j].isEmpty()){
 long val=j<2?i.value:i.sold;long bound=j<2?cents(ranges[j]):num(ranges[j]);
 if(bound<0||val<0||(j%2==0?val<bound:val>bound))return false;}
 return true;}
 static long num(String v){try{return Long.parseLong(v);}catch(Exception e){return -1;}}
 List<Item> matches(int[] f,String[] ranges){List<Item> found=new ArrayList<>();
 for(Item i:items)if((shopFilter.isEmpty()||shopFilter.equals(i.x[0]))&&(colFilter.isEmpty()||Arrays.asList(i.x[1].split("、")).contains(colFilter))&&(i.x[2]+(i.r==null?"":i.r[5])).toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT))&&test(i,f,ranges))found.add(i);return found;}
 void results(){
 items=read(batch);if(detail!=null){for(Item i:items)if(i.uid().equals(detail)){full(i);return;}detail=null;}
 LinearLayout h=row(root);tap(h,"‹  ",I,a::onBackPressed).setTextSize(28);left(h,"查询结果",21,I);tap(h,"导出",G,()->exportDialog(batch,items,shown,selectedRows));
 Set<String> shops=new LinkedHashSet<>(),cols=new LinkedHashSet<>();for(Item i:items){shops.add(i.x[0]);Collections.addAll(cols,i.x[1].split("、"));}
 LinearLayout c=card(root);int rev=reviews(batch);txt(c,items.size()+" 件商品 · "+shops.size()+" 家店铺 · "+rev+" 待复核",16,G);
 LinearLayout links=row(c);btn(links,"比价与复核",false,()->review(batch,rev>0));btn(links,"价格分析",false,()->a.analysis.open("列表指定 "+batch));
 String note=p.getString("notes:"+batch,"");if(!note.isEmpty())tap(c,"查看查询提示 ›",O,()->info(note));
 HorizontalScrollView hsv=new HorizontalScrollView(a);root.addView(hsv,-1,-2);LinearLayout tags=new LinearLayout(a);hsv.addView(tags);
 List<String> choices=new ArrayList<>(shops);choices.add(0,"");for(String s:choices){TextView b=tap(tags,s.isEmpty()?"全部店铺":s,s.equals(shopFilter)?W:G,()->{shopFilter=s;colFilter="";move(0);});pad(b,12,5);b.setBackground(bg(s.equals(shopFilter)?G:L,14));}
 LinearLayout body=new LinearLayout(a);body.setOrientation(1);searchIn(root,"搜索商品名称或 UPC",q,v->{q=v;draw(body);});
 LinearLayout options=row(root);filter(options,"栏目",colFilter,cols,v->colFilter=v);flex(tap(options,order==0?"排序 ﹀":sorts[order],G,this::sortMenu));int n=0;for(int f:filters)if(f!=0)n++;for(String s:ranges)if(!s.isEmpty())n++;flex(tap(options,"筛选"+(n==0?"":" "+n),G,this::filterMenu));
 root.addView(body,-1,-2);draw(body);}
 void draw(LinearLayout body){
 shown=matches(filters,ranges);shown.sort((x,y)->compare(x,y,order));body.removeAllViews();LinearLayout b=row(body);left(b,"共 "+shown.size()+" 件",14,S);
 boolean all=!shown.isEmpty()&&shown.stream().allMatch(i->selectedRows.contains(i.uid()));tap(b,(all?"☑":"☐")+" 全选 · 已选 "+selectedRows.size(),G,()->{for(Item i:shown)if(all)selectedRows.remove(i.uid());else selectedRows.add(i.uid());draw(body);});
 LinearLayout list=layout(body,1);lazy(list,shown.size(),j->{Item i=shown.get(j);LinearLayout c=card(list),r=row(c);CheckBox cb=new CheckBox(a);cb.setChecked(selectedRows.contains(i.uid()));r.addView(cb);cb.setOnClickListener(v->{if(cb.isChecked())selectedRows.add(i.uid());else selectedRows.remove(i.uid());draw(body);});
 left(r,i.x[2],15,I);txt(r,money(i.x[3]),17,G);txt(c,i.x[0]+" · "+i.x[1],13,S);txt(c,i.x[6]+"   "+time(i.x[4])+" · "+i.x[5]+" · "+i.state(),12,i.status==2?O:S);
 diffs(c,i);c.setOnClickListener(v->quick(i));});}
 void diffs(LinearLayout c,Item i){
 if(i.diff!=NONE)txt(c,"我的售价 ¥"+price(i.own)+"    "+(i.diff==0?"价格相同":"对方"+(i.diff>0?"贵":"便宜")+" ¥"+price(Math.abs(i.diff))),14,i.diff==0?S:i.diff>0?G:R);
 if(i.change!=NONE)txt(c,"上次 ¥"+price(i.previous)+"    "+(i.change==0?"价格不变":"较上次 "+signed(i.change)+" 元"),13,S);}
 void sortMenu(){LinearLayout l=m.form();Spinner s=spinner(l,"排序方式",sorts,order);CheckBox remember=t.box(l,"记住上次排序方式",p.contains("listSort15"));tap(l,"重置",G,()->s.setSelection(0));AlertDialog d=m.dialog("排序",l,"确认");bottom(d);d.getButton(-1).setOnClickListener(v->{order=s.getSelectedItemPosition();if(remember.isChecked())p.edit().putInt("listSort15",order).apply();else p.edit().remove("listSort15").apply();d.dismiss();move(0);});}
 void filterMenu(){
 LinearLayout l=m.form();Spinner[] s=new Spinner[5];EditText[] e=new EditText[4];
 String[] label={"商品状态","商品来源","与我的售价对比","历史价格变化","数据来源"};
 String[][] opts={{"全部","已匹配","未匹配","待复核"},{"全部","栏目商品","指定商品"},{"全部","便宜","相同","更贵"},{"全部","涨价","降价","不变","首次记录"},{"全部","实际查询","使用缓存"}};
 for(int j=0;j<5;j++)s[j]=spinner(l,label[j],opts[j],filters[j]);
 for(int j=0;j<4;j++){e[j]=m.field(l,new String[]{"最低价","最高价","最低销量","最高销量"}[j],ranges[j]);e[j].setInputType(j<2?8194:2);}
 tap(l,"重置条件",G,()->{for(Spinner v:s)v.setSelection(0);for(EditText v:e)v.setText("");});
 AlertDialog d=m.dialog("筛选条件",l,"查看结果");bottom(d);int[] f=filters.clone();String[] vals=ranges.clone();
 Runnable update=()->{for(int j=0;j<5;j++)f[j]=s[j].getSelectedItemPosition();for(int j=0;j<4;j++)vals[j]=m.val(e[j]);d.getButton(-1).setText("查看结果（"+matches(f,vals).size()+"件）");};
 for(Spinner v:s)v.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> v){}public void onItemSelected(AdapterView<?> v,View x,int i,long id){update.run();}});
 for(EditText v:e)v.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence v,int a,int b,int c){}public void onTextChanged(CharSequence v,int a,int b,int c){}public void afterTextChanged(android.text.Editable v){update.run();}});
 update.run();d.getButton(-1).setOnClickListener(v->{update.run();for(int j=0;j<4;j++)if(!vals[j].isEmpty()&&(j<2?cents(vals[j]):num(vals[j]))<0){e[j].setError("请填写有效数值");return;}for(int j:new int[]{0,2})if(!vals[j].isEmpty()&&!vals[j+1].isEmpty()&&new java.math.BigDecimal(vals[j]).compareTo(new java.math.BigDecimal(vals[j+1]))>0){e[j].setError("最低值不能高于最高值");return;}filters=f;ranges=vals;d.dismiss();move(0);});}
 void quick(Item i){
 LinearLayout l=m.form();txt(l,i.x[2],17,I);txt(l,money(i.x[3])+"   "+i.x[6],20,G);txt(l,i.x[0]+"\n"+i.x[1]+"\n"+i.x[4].replace('T',' ')+" · "+i.x[5],14,S);diffs(l,i);
 Radar.Entry entry=a.radar.new Entry(i.key);
 AlertDialog d=m.dialog("商品详情",l,"查看完整详情");bottom(d);tap(l,entry.saved?"已关注 · 编辑":"☆ 加入关注",G,()->{d.dismiss();a.radar.watch(entry);});
 d.getButton(-1).setOnClickListener(v->{d.dismiss();summaryY=a.sc.getScrollY();detail=i.uid();move(0);});}
 void full(Item i){header("商品详情");LinearLayout c=card(root);txt(c,i.state()+(i.r==null?"":" · "+i.r[6]),15,I);diffs(c,i);
 if(i.status==2)btn(row(c),"人工复核",true,()->a.inspect(records(batch),i.record));
 set(c,"管理同款关系",()->Review.manage(a));set(c,"价格提醒设置",()->a.radar.setup());Radar.Entry entry=a.radar.new Entry(i.key);set(c,entry.saved?"编辑关注":"加入关注",()->a.radar.watch(entry));a.radar.history(entry);}
 static final String[] fields={"商品名称","店铺名称","当前价格","商品销量","所属栏目","查询时间","我的售价","价格差额","上次价格","价格变化","UPC","匹配状态","数据来源"};
 Book output;
 void exportAll(String id){List<Item> all=read(id);exportDialog(id,all,all,Collections.emptySet());}
 static String sheet(String s,Set<String> used){String out=s.replaceAll("[^\\p{L}\\p{N}（）() _-]","_").trim();if(out.isEmpty())out="店铺";String base=out.substring(0,Math.min(27,out.length()));String name=base;int n=1;while(!used.add(name.toLowerCase(Locale.ROOT)))name=base+"_"+(++n);return name;}
 static String[] columns(String[] v,int mask){List<String> out=new ArrayList<>();for(int j=0;j<v.length;j++)if((mask&(1<<j))!=0)out.add(v[j]);return out.toArray(new String[0]);}
 static String blank(long v){return v==NONE?"":price(v);}
 static Book workbook(List<Item> rows,int mask,boolean split){
 Book book=new Book();Map<String,String> sheets=new LinkedHashMap<>();Set<String> used=new HashSet<>();
 for(Item i:rows){String[] x=i.x;String sheet=split?sheets.computeIfAbsent(x[0],s->sheet(s,used)):"列表查询";
 if(!book.data.containsKey(sheet))book.row(sheet,columns(fields,mask));
 book.row(sheet,columns(new String[]{x[2],x[0],x[3],x[6],x[1],x[4].replace("T"," "),blank(i.own),blank(i.diff),blank(i.previous),blank(i.change),i.status==1&&i.r!=null?i.r[5]:"",i.state(),x[5]},mask));}return book;}
 void exportDialog(String id,List<Item> all,List<Item> filtered,Set<String> picked){
 LinearLayout l=m.form();if(all.isEmpty()){a.msg("暂无可导出的商品");return;}
 Spinner range=spinner(l,"导出范围",new String[]{"全部结果（"+all.size()+"）","当前筛选（"+filtered.size()+"）","已勾选（"+picked.size()+"）"},0);
 int mask=p.getInt("exportMask15",1023);CheckBox[] boxes=new CheckBox[fields.length];LinearLayout row=null;
 for(int j=0;j<fields.length;j++){if(j%2==0)row=row(l);boxes[j]=t.box(row,fields[j],(mask&(1<<j))!=0);flex(boxes[j]);}
 Spinner tabs=spinner(l,"工作表设置",new String[]{"合并为一个工作表","每家店铺独立工作表"},p.getInt("split15",0));CheckBox keep=t.box(l,"记住字段和工作表设置",p.contains("exportMask15"));
 AlertDialog dlg=m.dialog("导出 Excel",l,"确认导出");bottom(dlg);dlg.getButton(-1).setOnClickListener(v->{
 int which=range.getSelectedItemPosition(),bits=0;List<Item> save=new ArrayList<>(which==1?filtered:all);if(which==2)save.removeIf(i->!picked.contains(i.uid()));
 for(int j=0;j<boxes.length;j++)if(boxes[j].isChecked())bits|=1<<j;
 if(bits==0||save.isEmpty()){a.msg("请选择导出商品和字段");return;}
 if(keep.isChecked())p.edit().putInt("exportMask15",bits).putInt("split15",tabs.getSelectedItemPosition()).apply();else p.edit().remove("exportMask15").remove("split15").apply();
 output=workbook(save,bits,tabs.getSelectedItemPosition()==1);dlg.dismiss();a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"列表查询-"+id+".xlsx"),55);});}
 void write(android.net.Uri uri)throws Exception{if(output==null){a.msg("请重新选择导出");return;}try(java.io.OutputStream stream=a.getContentResolver().openOutputStream(uri,"wt")){output.write(stream);}output=null;a.msg("Excel 已导出");}
}
