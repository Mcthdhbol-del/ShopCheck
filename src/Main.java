package local.shopcheck;
import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.*;
import android.provider.Settings;
import java.util.*;
import java.io.*;
import org.json.*;
public class Main extends Activity {
 LinearLayout box; SharedPreferences p;
 static String pkg="com.sankuai.meituan";
 static String[] rule;
 static List<String[]> rules;
 void loadRules(String text)throws Exception{
  if(text==null)try(InputStream stream=getAssets().open("rules.csv")){text=read(stream);}
  rules=Batch.parse(text);rule=rules.get(0);
 }
 String read(InputStream stream)throws Exception{
  try(BufferedReader b=new BufferedReader(new InputStreamReader(stream,"UTF-8"))){
   StringBuilder t=new StringBuilder();String line;
   while((line=b.readLine())!=null){t.append(line).append('\n');if(t.length()>250000)throw new IOException("文件过大");}return t.toString();
  }
 }
 static String[] shop={"考拉可可情趣成人用品（铜山店）","考拉可可情趣成人用品"};
 int dp(int d){return Math.round(d*getResources().getDisplayMetrics().density);}
 void msg(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 TextView line(String s,int size,int color){
  TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
  t.setPadding(0,dp(6),0,dp(6));box.addView(t);return t;
 }
 void button(String label,boolean primary,View.OnClickListener fn){
  TextView t=line(label,16,primary?0xffffffff:0xff14594f);
  t.setGravity(17);GradientDrawable g=new GradientDrawable();g.setColor(primary?0xff126458:0xffdceee9);g.setCornerRadius(dp(13));t.setBackground(g);
  LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,dp(49));l.topMargin=dp(9);t.setLayoutParams(l);t.setOnClickListener(fn);
 }
 static String[] fresh(String src){
  String[] a=new String[Core.head.length];Arrays.fill(a,"");a[0]=src;a[1]=java.time.LocalDateTime.now().withNano(0).toString();a[2]=shop[0];a[5]=rule[0];a[6]=rule[1];return a;
 }
 static boolean save(Context c,String[] a){
  SharedPreferences p=c.getSharedPreferences("data",0);
  long now=System.currentTimeMillis();
  SharedPreferences.Editor e=p.edit().remove("pending");
  return e.putString("r:"+now,String.join("\ue001",a)).commit();
 }
 static List<String[]> shops=new ArrayList<>();
 String selected;
 boolean showing;int filter;Set<String> closed=new HashSet<>();
 ScrollView sc;
 boolean lists,viewList;String report;LinearLayout nav;
 TextView control(LinearLayout parent,String text,boolean active,Runnable onTap){
  TextView v=new TextView(this);v.setText(text);v.setTextSize(14);v.setGravity(17);
  v.setTextColor(active?0xffffffff:0xff14594f);v.setBackgroundColor(active?0xff126458:0xffe6f2ed);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(46),1);lp.setMargins(dp(1),dp(2),dp(1),dp(2));parent.addView(v,lp);
  v.setOnClickListener(x->onTap.run());return v;
 }
 void changeTab(boolean value){upc.reset();if(listUi!=null)listUi.reset();analysis.active=false;mine.tab=-1;lists=value;p.edit().putBoolean("listTab",lists).apply();showing=viewList=false;render();sc.scrollTo(0,0);}
 void updateColumns(String shop,Map<String,Boolean> cfg){ListRun.saveConfig(p,shop,cfg);render();}
 void editColumn(String shop,LinkedHashMap<String,Boolean> cfg,String old){
  EditText input=new EditText(this);input.setSingleLine();input.setHint("输入栏目关键词，例如 冈本");input.setText(old);
  AlertDialog d=new AlertDialog.Builder(this).setTitle(old.isEmpty()?"添加栏目":"编辑栏目").setView(input).setNegativeButton("取消",null).setPositiveButton("保存",null).show();
  d.getButton(-1).setOnClickListener(v->{
   String s=input.getText().toString().trim();
   if(Catalog.key(s).isEmpty()||(!old.equals(s)&&cfg.containsKey(s))){input.setError("请输入有效且不重复的栏目");return;}
   boolean checked=old.isEmpty()||Boolean.TRUE.equals(cfg.get(old));cfg.remove(old);cfg.put(s,checked);updateColumns(shop,cfg);d.dismiss();
  });
 }
 void launchLists(String only){
  List<String[]> plan=new ArrayList<>();
  for(String[] s:shops)if(only!=null?s[0].equals(only):ListRun.config(p,s[0]).containsValue(true))plan.add(s);
  if(plan.isEmpty()){msg("请至少选择一个查询栏目");return;}
  if(Reader.instance==null){new AlertDialog.Builder(this).setTitle("需要无障碍服务").setMessage("仅在启动后读取美团前台栏目、商品名和售价。遇到验证即停止。").setPositiveButton("打开设置",(d,i)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))).setNegativeButton("取消",null).show();return;}
  Intent it=getPackageManager().getLaunchIntentForPackage(pkg);
  if(it==null){msg("未找到美团");return;}
  report=null;Reader.instance.startLists(plan,only!=null);if(Reader.busy)startActivity(it);
 }
 void listsPage(){
  int ink=0xff15352e,sub=0xff526a65;
  if(viewList){
   button("‹  返回栏目配置",false,v->changeTab(true));line("列表查询结果",25,ink);
   if(report==null)report=p.getString("lastList","");
   List<String[]> data=ListRun.rows(p,report);
   List<String> ids=new ArrayList<>();for(String k:p.getAll().keySet())if(k.startsWith("list:"))ids.add(k.substring(5));
   Collections.sort(ids,Collections.reverseOrder());
   if(ids.isEmpty()){line("暂无列表记录",16,sub);return;}
   String[] dates=new String[ids.size()];int j=0;
   for(String id:ids)dates[j++]=new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.CHINA).format(new Date(Long.parseLong(id)));
   if(!ids.contains(report)){report=ids.get(0);render();return;}
   line(dates[ids.indexOf(report)]+"    ·    "+data.size()+" 件",15,sub);
   button("选择历史批次",false,v->new AlertDialog.Builder(this).setItems(dates,(d,i)->{report=ids.get(i);render();}).show());
   if(p.contains("map:"+report))button("本批价格分析",false,v->analysis.open(p.getString("map:"+report,"")));
   if(p.contains("map:"+report))button("本批比价与复核",false,v->linked(p.getString("map:"+report,"")));
   if(!data.isEmpty())button("导出本批 Excel",true,v->startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"列表查询-"+report+".xlsx"),11));
   String notes=p.getString("notes:"+report,"");if(!notes.isEmpty())line(notes,14,0xff984921);
   String last="";
   for(String[] a:data){
    if(!last.equals(a[0])){last=a[0];line("\n"+last,18,ink).setTypeface(null,1);}
    line(a[2],15,ink);line("¥"+a[3]+"     "+a[1],15,0xff126458);if(a.length>=6)line(a[5]+"  "+a[4].replace("T"," "),12,sub);
   }
   return;
  }
  line("SHOP CHECK    /    0.14.1",13,0xff126458);line("按列表查",28,ink).setTypeface(null,1);
  int count=0,total=0;
  for(String[] s:shops){Collection<Boolean> c=ListRun.config(p,s[0]).values();if(c.contains(true))count++;total+=Collections.frequency(c,true);}
  line("栏目配置 "+count+" 家门店 · "+total+" 个关键词",16,ink);
  line("未启用任务的门店会跳过。开始前请让美团停在综合首页。",14,sub);
  button("开始列表查询",true,v->tasks.launch(true));
  button("最近列表比价与复核",false,v->{String latest=null;for(String k:p.getAll().keySet())if(k.startsWith("r:")&&record(k)[0].startsWith("列表指定 ")&&(latest==null||latest.compareTo(k)<0))latest=k;if(latest==null){msg("暂无指定商品记录");return;}selected=latest;lists=false;showing=true;filter=0;closed.clear();render();});
  button("查询结果与导出",false,v->{viewList=true;report=null;render();sc.scrollTo(0,0);});
  if(p.contains("listState"))line(p.getString("listState",""),14,sub);
  button("编辑门店 · 两种模式共用",false,v->editStores());
  line("查询店铺（"+shops.size()+" 家）",18,ink).setTypeface(null,1);
  for(String[] s:shops){
   String shop=s[0];LinkedHashMap<String,Boolean> cfg=ListRun.config(p,shop);
   boolean expanded=closed.contains("c:"+shop);Map<String,Boolean> assigned=tasks.items(true,shop);
   tasks.card(shop,"c:"+shop,"栏目 "+Collections.frequency(cfg.values(),true)+"/"+cfg.size()+"    商品 "+Collections.frequency(assigned.values(),true)+"/"+assigned.size(),expanded);
   if(!expanded)continue;
   tasks.queue(shop,true);if(closed.contains(tasks.key(true,shop)))continue;
   LinearLayout acts=new LinearLayout(this);box.addView(acts);
   control(acts,"获取栏目",true,()->launchLists(shop));control(acts,"＋ 添加",false,()->editColumn(shop,cfg,""));
   if(cfg.isEmpty()){line("可自动获取或手动添加。自动新增的栏目默认不勾选。",14,sub);continue;}
   LinearLayout toggles=new LinearLayout(this);box.addView(toggles);
   tasks.master(toggles,Collections.frequency(cfg.values(),true),cfg.size(),v->{cfg.replaceAll((k,b)->v);updateColumns(shop,cfg);});
   for(String col:cfg.keySet()){
    LinearLayout row=new LinearLayout(this);row.setGravity(16);box.addView(row);
    CheckBox check=new CheckBox(this);check.setText(col);check.setTextColor(ink);check.setTextSize(15);check.setChecked(cfg.get(col));
    row.addView(check,new LinearLayout.LayoutParams(0,-2,3));
    check.setOnCheckedChangeListener((v,b)->{cfg.put(col,b);updateColumns(shop,cfg);});
    control(row,"编辑",false,()->editColumn(shop,cfg,col));
    control(row,"删除",false,()->new AlertDialog.Builder(this).setMessage("删除栏目「"+col+"」？").setPositiveButton("删除",(d,i)->{cfg.remove(col);updateColumns(shop,cfg);}).setNegativeButton("取消",null).show());
   }
  }
 }
 public void onBackPressed(){if(analysis.active){analysis.close();return;}if(mine.tab>0){mine.go(0);return;}if(mine.tab==0){changeTab(lists);return;}if(viewList){changeTab(true);return;}if(lists){if(listUi!=null&&listUi.back())return;super.onBackPressed();return;}if(upc.back())return;if(showing){showing=false;render();sc.scrollTo(0,0);}else super.onBackPressed();}

 Profit profit;Radar radar;Upc upc;ListUi listUi;Tasks tasks;Mine mine;Analysis analysis;
 Compare comparison()throws Exception{return comparison(null);} Compare comparison(String only)throws Exception{
  String id=record(selected)[0];List<String> stores=new ArrayList<>();
  JSONArray ss=new JSONArray(p.getString("participants:"+id,"[]"));for(int i=0;i<ss.length();i++)stores.add(ss.getString(i));
  Goods g=mine.g;String snap=p.getString("snapshot:"+id,"");
  if(!snap.isEmpty()){
   g=new Goods();JSONArray all=new JSONArray(snap),head=all.getJSONArray(0);
   for(int i=0;i<head.length();i+=2)g.heads.put(head.getString(i),head.getString(i+1));
   for(int i=2;i<all.length();i++){
    JSONArray x=all.getJSONArray(i);Goods.Row r=new Goods.Row();int j=3;for(String k:g.heads.keySet())r.put(k,x.optString(j++));r.uid=x.optString(j,"legacy"+i);g.rows.add(r);
   }
  }
  if(g==mine.g){Goods clean=new Goods();clean.rows.addAll(g.rows);clean.heads.putAll(g.heads);g=clean;}
  g.heads.keySet().removeIf(Profit::sensitive);if(g.heads.isEmpty())g.defaults();
  List<String[]> all=new ArrayList<>();for(String k:allKeys()){String[] r=record(k);if(!r[13].equals("未执行"))all.add(r);}
  if(only!=null){stores.clear();stores.add(only);all.removeIf(r->!only.equals(r[2]));}return new Compare(g,stores,all);
 }
 void compareView(){
  try{
   Compare c=comparison();HorizontalScrollView h=new HorizontalScrollView(this);ScrollView sc=new ScrollView(this);h.addView(sc);TableLayout t=new TableLayout(this);sc.addView(t);
   for(int i=0;i<c.wide.size();i++){
    TableRow row=new TableRow(this);t.addView(row);
    for(int j=0;j<c.wide.get(i).length;j++){
     TextView v=new TextView(this);int style=c.shades.get(i)[j];v.setTextColor(style==5?0xffffffff:0xff15352e);v.setBackgroundColor(android.graphics.Color.parseColor("#"+Compare.colors[style]));
     v.setText(c.wide.get(i)[j]);v.setTextSize(14);v.setPadding(16,16,16,16);v.setGravity(17);row.addView(v,new TableRow.LayoutParams(dp(j==0?170:110),-1));v.setWidth(dp(j==0?170:110));
    }
   }
   new AlertDialog.Builder(this).setTitle("横向比价 · 差价为对方减本店").setView(h).setPositiveButton("关闭",null).show();
  }catch(Exception e){msg("比价读取失败 "+e.getMessage());}
 }
 void linked(String id){upc.reset();
  for(String k:p.getAll().keySet())if(k.startsWith("r:")&&record(k)[0].equals(id)){selected=k;lists=false;showing=true;filter=0;closed.clear();render();sc.scrollTo(0,0);return;}
  msg("本批没有匹配到商品库商品");
 }
 static String check(String[] s){return s.length>2?s[2]:Core.checkWord(s[0]);}
 void editStores(){mine.go(1);}
 static String storeText(){List<String> names=new ArrayList<>();for(String[] s:shops)names.add(String.join("\ue001",s));return String.join("\n",names);}
 static String plan(){StringBuilder b=new StringBuilder(storeText());for(String[] r:rules)b.append("\n").append(String.join("\ue001",r));return b.toString();}
 boolean resumable(){return p.contains("resumeId")&&plan().equals(p.getString("plan",""));}

 protected void onCreate(Bundle b){
  super.onCreate(b);p=getSharedPreferences("data",0);
  lists=p.getBoolean("listTab",false);if(b!=null){viewList=b.getBoolean("viewList");report=b.getString("report");}
  if(b!=null){selected=b.getString("selected");showing=b.getBoolean("showing");filter=b.getInt("filter");}
  if(p.contains("shop"))shop=p.getString("shop","").split(",",-1);
  shops=new ArrayList<>();
  if(p.contains("stores")){for(String line:p.getString("stores","").split("\n"))if(!line.isEmpty())shops.add(line.split("\ue001",-1));}else shops.add(shop);
  if(!shops.isEmpty())shop=shops.get(0);mine=new MineUi(this);tasks=new Tasks(this);analysis=new AnalysisUi(this);if(b!=null)mine.tab=b.getInt("mine",-1);
  try{loadRules(p.getString("batchcsv",null));}catch(Exception ex){msg("词库无法打开");finish();return;}
  sc=new ScrollView(this);sc.setBackgroundColor(0xfff7faf8);box=new LinearLayout(this);box.setOrientation(1);sc.addView(box);LinearLayout outer=new LinearLayout(this);outer.setOrientation(1);outer.addView(sc,new LinearLayout.LayoutParams(-1,0,1));LinearLayout footer=new LinearLayout(this);footer.setOrientation(1);outer.addView(footer,-1,-2);upc=new Upc(this,footer);radar=new RadarUi(this);profit=new ProfitUi(this);if(b!=null){upc.detail=b.getString("uxDetail");upc.shop=b.getString("uxShop");upc.settings=b.getBoolean("uxSettings");upc.adding=b.getBoolean("uxAdding");upc.query=b.getString("uxQuery","");}upc.pad(footer,12,0);footer.setBackgroundColor(-1);nav=new LinearLayout(this);outer.addView(nav,-1,-2);outer.setBackgroundColor(-1);sc.setBackgroundColor(Upc.B);setContentView(outer);
  outer.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(0,i.getSystemWindowInsetTop(),0,i.getSystemWindowInsetBottom());return i;});
  box.setPadding(dp(22),dp(22),dp(22),dp(30));
  handleExternal(getIntent());
 }
 Uri importUri;
  void handleExternal(Intent it){
   if(it==null)return;Uri u=null;String act=it.getAction();
   if(Intent.ACTION_VIEW.equals(act))u=it.getData();
   else if(Intent.ACTION_SEND.equals(act)){Object o=it.getParcelableExtra(Intent.EXTRA_STREAM);if(o instanceof Uri)u=(Uri)o;}
   if(u!=null)importUri=u;
  }
  protected void onNewIntent(Intent it){super.onNewIntent(it);setIntent(it);handleExternal(it);}
 protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("mine",mine.tab);b.putBoolean("viewList",viewList);b.putString("report",report);b.putString("selected",selected);b.putBoolean("showing",showing);b.putInt("filter",filter);b.putString("uxDetail",upc.detail);b.putString("uxShop",upc.shop);b.putBoolean("uxSettings",upc.settings);b.putBoolean("uxAdding",upc.adding);b.putString("uxQuery",upc.query);}
 protected void onStop(){if(profit!=null)profit.hide();super.onStop();}
 protected void onResume(){super.onResume();
  new Thread(()->Vault.daily(this)).start();
  if(Reader.busy)Reader.instance.finishRun("已停止","用户返回助手");
  if(p.contains("pending")){String[] a=p.getString("pending","").split("\ue001",-1);a[13]="任务中断";save(this,a);}
  int alarms=p.getInt("alarmNew",0);if(alarms>0){msg("本次查询触发 "+alarms+" 条调价提醒，可在价格分析中查看");p.edit().remove("alarmNew").apply();}
  long ready=p.getLong("uxReady",0);if(ready!=0){p.edit().remove("uxReady").apply();if(p.contains("r:"+ready)){lists=false;mine.tab=-1;analysis.active=false;upc.openBatch("r:"+ready);}}render();if(importUri!=null){Uri u=importUri;importUri=null;try{mine.result(21,u);}catch(Exception e){msg("导入失败，请确认是有效的 .xlsx 文件");}}if(!reminded){reminded=true;sc.post(()->{if(!isFinishing()&&!Reader.busy)Flow.remind(this);});}
 }
 boolean reminded;
 void render(){ box.post(()->Help.decorate(this,box));
  box.removeAllViews();int ink=0xff15352e,sub=0xff526a65;
  upc.foot.removeAllViews();nav.setVisibility(0);sc.setOnScrollChangeListener(null);box.setPadding(dp(22),dp(22),dp(22),dp(30));
  upc.navigation(analysis.active?2:mine.tab>=0?3:lists?1:0);
  if(analysis.active){analysis.show();return;}if(mine.tab>=0){mine.show();return;}if(lists){if(listUi==null)listUi=new ListUi(this);listUi.render();return;}
  upc.render();
 }
 List<String> groupKeys(){
  List<String> keys=allKeys();keys.removeIf(k->!Batch.visible(record(k)));return keys;
 }
 String[] record(String k){return p.getString(k,"").split("\ue001",-1);}
 List<String> allKeys(){
  String id=record(selected)[0];List<String> out=new ArrayList<>();
  if(!id.startsWith("批次 ")&&!id.startsWith("商品批次 ")&&!id.startsWith("列表指定 "))return new ArrayList<>(Collections.singletonList(selected));
  for(String k:p.getAll().keySet())if(k.startsWith("r:")&&record(k)[0].equals(id))out.add(k);
  Collections.sort(out);return out;
 }
 void inspect(List<String> batch,String key){
   selected=key;String[] a=record(key);
   String details=a[2]+"\n"+a[5]+"\n"+a[7]+"\n"+a[9]+"   "+a[11]+"\n"+Batch.state(a)+"  "+Batch.reason(a);
   if(a[13].equals("待人工审核")){
    for(Goods.Row r:mine.g.rows)if(r.uid.equals(a[17])){new AlertDialog.Builder(this).setTitle(a[6]).setMessage(a[14]+"，本次未搜索。修改后请重新查询。").setPositiveButton("编辑规则",(d,i)->tasks.configure(r,0)).setNegativeButton("关闭",null).show();return;}
   }
   if(!a[13].equals("需人工复核")){new AlertDialog.Builder(this).setTitle(a[6]).setMessage(details).setPositiveButton("关闭",null).show();return;}
   Review.show(this,batch,key);
 }
 void start(boolean resume){
  if(Reader.instance==null){new AlertDialog.Builder(this).setTitle("单次查询权限").setMessage("仅在开始后读取美团前台页面、点击搜索和填写门店及商品词。遇到验证即停止。返回本应用可中止。数据保存在本机。开启服务后请回来再次点击开始。").setPositiveButton("无障碍设置",(d,i)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))).setNegativeButton("取消",null).show();return;}
  Intent it=getPackageManager().getLaunchIntentForPackage(pkg);
  if(it==null){msg("未找到官方美团 App");return;}
  selected=null;Reader.instance.begin(resume);if(Reader.busy)startActivity(it);
 }
 void demo(){
  String[] a=Sample.make();
  if(!save(this,a))msg("保存失败");selected=null;render();
 }
 void pick(int code){startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),code);}
 protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if(code==43){Runnable fn=profit.pending;profit.pending=null;if(result==RESULT_OK&&fn!=null){profit.unlocked=true;fn.run();}else msg("未通过验证");return;}
  if(result!=RESULT_OK||data==null)return;
  try{
   if(code==55){if(listUi!=null)listUi.write(data.getData());return;}
   if(code==44){Goods imported=Goods.read(getContentResolver().openInputStream(data.getData()),true);profit.guard(()->profit.imports(imported));return;}
   if(code==45){profit.write(data.getData());return;}
   if(code==42){radar.write(data.getData());return;}if(code==21||code==22){mine.result(code,data.getData());return;}if(code==11){List<String[]> dataRows=ListRun.rows(p,report);Catalog.excel(getContentResolver().openOutputStream(data.getData(),"wt"),dataRows);msg("已导出 "+dataRows.size()+" 件");return;}
   if(code==31){Archive.write(getContentResolver().openOutputStream(data.getData(),"wt"),Flow.backup(p));msg("备份已保存");return;}
   if(code==32){Vault.restore(this,getContentResolver().openInputStream(data.getData()));return;}
   if(code==3||code==34){comparison(code==34?upc.detail:null).excel(getContentResolver().openOutputStream(data.getData(),"wt"));msg("比价与明细已导出");return;}
   if(code==2){String csv=read(getContentResolver().openInputStream(data.getData()));loadRules(csv);p.edit().putString("batchcsv",csv).apply();render();msg("已加载 "+rules.size()+" 条");return;}
   try(BufferedReader b=new BufferedReader(new InputStreamReader(getContentResolver().openInputStream(data.getData()),"UTF-8"))){
    List<String> h=Arrays.asList(b.readLine().replace("\ufeff","").split(","));
    String s;String[] found=null;int n=1;
    while((s=b.readLine())!=null){n++;if(s.trim().isEmpty())continue;
     String[] f=s.split(",",-1);if(f.length!=h.size())throw new Exception("第"+n+"行列数错误");
     Map<String,String> m=new HashMap<>();for(int i=0;i<f.length;i++)m.put(h.get(i),f[i].trim());
     if(!"1".equals(m.get("enabled")))continue;
     if(code==2&&!("verified".equals(m.get("status"))||("auto_enriched".equals(m.get("status"))&&"high".equals(m.get("confidence")))))continue;
     if(found!=null)throw new Exception("仅允许一条启用且可查询的记录");
     found=code==1?new String[]{m.get("store_name"),m.get("search_keyword")}:new String[]{m.get("upc").replaceAll("[ -]",""),m.get("standard_name"),m.get("search_keywords"),m.get("spec_include"),m.getOrDefault("exclude_keywords","")};
     if(code==1)found[1]=Core.query(found[0],found[1]);
     for(int j=0;j<(code==1?2:4);j++)if(found[j]==null||Core.norm(found[j]).isEmpty())throw new Exception("第"+n+"行缺少必填字段");
     if(code==2&&!Core.valid(found[0]))throw new Exception("第"+n+"行 UPC 校验失败");
    }
    if(found==null)throw new Exception("没有可用行，请使用随附模板");
    for(int i=1;i<shops.size();i++)if(Core.brand(shops.get(i)[0]).equals(Core.brand(found[0])))throw new Exception("门店重复");
    shops.set(0,found);shop=found;p.edit().putString("stores",storeText()).apply();
    p.edit().putString(code==1?"shop":"rule",String.join(",",found)).apply();msg("已导入 1 条");render();
   }
  }catch(Exception e){msg("操作失败，请检查模板或文件权限 "+e.getMessage());}
 }
}


