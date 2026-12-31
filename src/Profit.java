package local.shopcheck;
import android.app.*;
import android.content.*;
import android.widget.*;
import android.view.*;
import android.graphics.Canvas;
import android.graphics.Paint;
import java.io.*;
import java.util.*;
import org.json.*;
import static local.shopcheck.Market.*;
import static local.shopcheck.Goods.*;
import static local.shopcheck.Upc.*;
class Profit{
 final Main a;final Upc u;final Mine m;final Analysis ui;final SharedPreferences p;
 boolean active,unlocked,latest;Runnable pending;
 Set<String> chosen=new HashSet<>();String q="";Book file;boolean privateExport;
 Profit(Main x){a=x;u=x.upc;m=x.mine;ui=x.analysis;p=x.p;
  String field=costColumn(m.g);if(field!=null&&!m.locked){SharedPreferences.Editor ed=p.edit();long now=Flow.now();for(Row r:m.g.rows){long v=cents(r.v(field));if(v>=0&&v<=1000000000&&!p.contains(costKey(r)))ed.putString(costKey(r),new JSONArray().put(new JSONArray().put(now).put(v).put("已有商品表")).toString());}ed.apply();}
 }
 static boolean sensitive(String k){return k.trim().matches(".*(成本|进价|进货价|采购价|利润|毛利).*");}
 boolean locked(){return p.getBoolean("private143",false)&&!unlocked;}
 void auth(Runnable next){
  if(android.os.Build.VERSION.SDK_INT>=29&&a.getSystemService(android.app.KeyguardManager.class).isDeviceSecure()){
   try{
    new android.hardware.biometrics.BiometricPrompt.Builder(a).setTitle("验证后查看成本与利润").setDeviceCredentialAllowed(true).build()
     .authenticate(new android.os.CancellationSignal(),a.getMainExecutor(),new android.hardware.biometrics.BiometricPrompt.AuthenticationCallback(){
      public void onAuthenticationSucceeded(android.hardware.biometrics.BiometricPrompt.AuthenticationResult res){if(a.isFinishing()||a.isDestroyed())return;unlocked=true;next.run();}
      public void onAuthenticationError(int code,CharSequence reason){if(code==1||code==11||code==12)credential(next);else a.msg("未通过验证");}
     });return;
   }catch(RuntimeException ignored){}
  }
  credential(next);
 }
 void credential(Runnable next){
  KeyguardManager kg=a.getSystemService(KeyguardManager.class);Intent it=kg.createConfirmDeviceCredentialIntent("门店核对","验证手机锁屏凭据以查看成本与利润");
  if(it==null){a.msg("请先设置手机锁屏密码");return;}
  pending=next;a.startActivityForResult(it,43);}
 void guard(Runnable r){if(locked())auth(r);else r.run();}
 Set<AlertDialog> dialogs=new HashSet<>();
 void hide(){unlocked=false;if(p.getBoolean("private143",false))for(AlertDialog d:new ArrayList<>(dialogs))d.dismiss();if(p.getBoolean("private143",false)&&active){a.box.removeAllViews();}}
 void open(){if(m.locked){a.msg("商品库不可读");return;}guard(()->{active=true;chosen.clear();q="";refresh();});}
 void refresh(){ui.load();ui.compute();a.render();}
 String costKey(Row r){return "cost143:"+r.uid;}
 long cost(Row r,long t){JSONArray log=Flow.read(p,costKey(r));for(int i=log.length()-1;i>=0;i--){JSONArray x=log.optJSONArray(i);if(x.optLong(0)<=t)return x.optLong(1);}return NONE;}
 void put(Row r,long v,String src){if(cost(r,Long.MAX_VALUE)==v)return;JSONArray log=Flow.read(p,costKey(r));log.put(new JSONArray().put(Flow.now()).put(v).put(src));p.edit().putString(costKey(r),log.toString()).apply();}
 String[] labels={"平台扣点（%）","包装费","其他费用","最低利润","参考价加减金额","最低售价"};
 String[] refs={"最低价","平均价","中位数"};
 Pricing policy(Row r){Pricing b=new Pricing();b.cost=cost(r,Long.MAX_VALUE);
  long[] v=new long[7];
  for(String s:new String[]{"global","group:"+r.brand(),"row:"+r.uid}){JSONArray opts=Flow.read(p,"policy143:"+s);for(int j=0;j<7;j++)if(!opts.isNull(j))v[j]=opts.optLong(j);}
  b.fee=v[0];b.pack=v[1];b.other=v[2];b.minProfit=v[3];b.offset=v[4];b.floor=v[5];b.ref=(int)v[6];return b;}
 Pricing calc(Item it){Pricing b=policy(ui.own.get(it));List<Long> values=new ArrayList<>();for(Quote qt:it.quotes)if(qt.valid)values.add(qt.point.value);b.calculate(values);return b;}
 void setup(String scope,String name){
  String key="policy143:"+scope;JSONArray cur=Flow.read(p,key);LinearLayout l=m.form();u.txt(l,"单品优先于分组，分组优先于全局。留空继承上级，全局空值按 0 计算。",13,S);
  Spinner sp=new Spinner(a);sp.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,new String[]{"继承（全局默认最低价）","最低价","平均价","中位数"}));sp.setSelection(cur.optInt(6,-1)+1);l.addView(sp);
  EditText[] inputs=new EditText[6];for(int i=0;i<6;i++){inputs[i]=m.field(l,labels[i],cur.isNull(i)?"":price(cur.optLong(i)));inputs[i].setInputType(i==4?12290:8194);}
  AlertDialog d=m.dialog(name+" · 定价策略",l,"保存");d.getButton(-1).setOnClickListener(v->{JSONArray data=new JSONArray();for(int j=0;j<6;j++){String s=m.val(inputs[j]);if(s.isEmpty()){data.put(JSONObject.NULL);continue;}long n=cents(s);if(n==NONE||j!=4&&n<0||j==0&&n>=10000||n>1000000000||n< -1000000000){inputs[j].setError("检查金额，扣点须小于 100%");return;}data.put(n);}
  if(sp.getSelectedItemPosition()>0)data.put(sp.getSelectedItemPosition()-1);p.edit().putString(key,data.toString()).apply();d.dismiss();refresh();});}
 void show(){
  if(locked()){a.button("验证后查看成本与利润",true,v->open());a.button("返回价格分析",false,v->{active=false;a.render();});return;}
  LinearLayout h=u.row(a.box);u.tap(h,"‹  ",I,()->{active=false;a.render();}).setTextSize(29);u.left(h,"成本与定价",21,I);u.tap(h,p.getBoolean("private143",false)?"隐私已开":"隐私关闭",G,()->{
    boolean on=p.getBoolean("private143",false);u.confirm(on?"关闭成本与利润的锁屏验证？":"开启后，离开应用会隐藏成本与利润。备份文件不加密，请妥善保管。",()->auth(()->{p.edit().putBoolean("private143",!on).apply();a.render();}));});
  LinearLayout ops=u.row(a.box);u.btn(ops,"成本导入",false,()->m.choose("按 UPC 读取首张表的成本列",new String[]{"导入商品表或成本表","导出成本模板"},i->{if(i==0)a.pick(44);else template();}));u.btn(ops,"定价策略",false,()->m.choose("选择作用范围",new String[]{"全局","按分组"},i->{if(i==0)setup("global","全局");else{String[] g=Arrays.copyOfRange(m.groups(),1,m.groups().length);m.choose("选择分组",g,j->setup("group:"+g[j],g[j]));}}));u.btn(ops,"报表导出",true,this::reports);
  u.txt(a.box,"沿用价格分析范围。建议价取竞店参考、最低售价和利润保护价中的最高值。仅修改本机商品库。",13,S);
  if(p.contains("undo143"))u.tap(a.box,"撤销上次批量调价",R,this::undo);
  u.search(q,s->{if(!q.equals(s)){q=s;paint();}});body=u.layout(a.box,1);paint();}
 LinearLayout body;
 List<Item> current=new ArrayList<>();
 void paint(){
  body.removeAllViews();current.clear();for(Item x:ui.items)if((x.name+x.code).contains(q))current.add(x);
  LinearLayout bar=u.row(body);int n=0;for(Item x:current)if(chosen.contains(ui.own.get(x).uid))n++;
  a.tasks.master(bar,n,current.size(),b->{for(Item x:current){String id=ui.own.get(x).uid;if(b)chosen.add(id);else chosen.remove(id);}paint();});
  u.btn(bar,"预览调价",true,this::preview);
  u.lazy(u.layout(body,1),current.size(),i->{Item x=current.get(i);Row r=ui.own.get(x);Pricing b=calc(x);LinearLayout c=u.card(body);
   CheckBox cb=a.tasks.box(c,x.name,chosen.contains(r.uid));cb.setOnClickListener(v->{if(cb.isChecked())chosen.add(r.uid);else chosen.remove(r.uid);paint();});
   u.txt(c,x.code+"   ·   "+r.brand(),12,S);LinearLayout nums=u.row(c);u.metric(nums,"现价",price(x.own),I);u.metric(nums,"成本",price(b.cost),I);u.metric(nums,"预估利润",price(b.profit(x.own)),G);
   u.txt(c,"毛利 "+price(b.cost<0||x.own<0?NONE:x.own-b.cost)+"   毛利率 "+b.margin(x.own),14,I);
   u.txt(c,"建议售价  "+price(b.suggest)+"    "+b.reason,15,G);
   u.txt(c,refs[b.ref]+"调整后 "+price(b.competition)+"  ·  利润保护价 "+price(b.protect)+"  ·  底价 "+price(b.floor),12,S);
   LinearLayout l=u.row(c);u.flex(u.tap(l,"填写成本",G,()->edit(r)));u.flex(u.tap(l,"单品策略",G,()->setup("row:"+r.uid,r.v(NAME))));u.flex(u.tap(l,"历史走势",G,()->history(r)));});
  if(current.isEmpty())u.txt(body,"当前范围没有商品，请查看商品库或调整价格分析筛选。",14,S);}
 void edit(Row r){LinearLayout l=m.form();long old=cost(r,Long.MAX_VALUE);EditText e=m.field(l,"单件成本（元），留空移除",old<0?"":price(old));e.setInputType(8194);
  AlertDialog d=m.dialog(r.v(NAME),l,"保存");d.getButton(-1).setOnClickListener(v->{long val=cents(m.val(e));if(!m.val(e).isEmpty()&&(val<0||val>1000000000)){e.setError("请检查成本");return;}put(r,val,"手动填写");d.dismiss();refresh();});}
 void history(Row r){
  LinearLayout l=m.form();Pricing b=policy(r);CheckBox cb=a.tasks.box(l,"历史利润使用最新成本",latest);LinearLayout data=u.layout(l,1);
  Runnable draw=()->{data.removeAllViews();TreeMap<Long,String> times=new TreeMap<>();TreeMap<Long,Long> costs=new TreeMap<>();JSONArray arr=Flow.read(p,costKey(r));
   for(int i=0;i<arr.length();i++){JSONArray x=arr.optJSONArray(i);times.put(x.optLong(0),x.optString(2));costs.put(x.optLong(0),x.optLong(1));}
   Series sales=ui.data("my14:"+r.uid);for(Point x:sales.values())times.putIfAbsent(x.time,x.source);
   u.txt(data,"绿色为成本，橙色为预估利润。历史费用使用当前策略，缺少当时成本时不估算。",13,S);
   List<long[]> points=new ArrayList<>();for(long t:times.keySet()){Point x=sales.at(t);long c=costs.floorEntry(t)==null?NONE:costs.floorEntry(t).getValue();b.cost=latest?cost(r,Long.MAX_VALUE):c;points.add(new long[]{c,x==null?NONE:b.profit(x.value)});}
   if(points.size()>1)data.addView(new View(a){protected void onDraw(Canvas canvas){
    Paint pen=new Paint(1);pen.setStrokeWidth(4);long lo=0,hi=1;for(long[] pair:points)for(long v:pair)if(v!=NONE){lo=Math.min(lo,v);hi=Math.max(hi,v);}
    for(int j=0;j<2;j++){float px=-1,py=0;pen.setColor(j==0?G:O);for(int i=0;i<points.size();i++){long v=points.get(i)[j];if(v==NONE){px=-1;continue;}float x=10+(getWidth()-20f)*i/(points.size()-1),y=10+(getHeight()-20f)*(hi-v)/(hi-lo);if(px>=0)canvas.drawLine(px,py,x,y,pen);canvas.drawCircle(x,y,5,pen);px=x;py=y;}}}},-1,a.dp(152));
   int j=points.size();for(long t:times.descendingKeySet()){long[] val=points.get(--j);u.txt(data,Flow.time(t).replace("T"," ")+" · "+times.get(t)+"\n成本 "+price(val[0])+"   预估利润 "+price(val[1]),14,I);}};
  cb.setOnCheckedChangeListener((v,on)->{latest=on;draw.run();});draw.run();m.dialog("成本与利润走势",l,"关闭");}
 void preview(){
  List<Row> rows=new ArrayList<>();List<String> prices=new ArrayList<>();LinearLayout l=m.form();int skipped=0;
  for(Item x:current){Row r=ui.own.get(x);if(!chosen.contains(r.uid))continue;Pricing b=calc(x);if(b.suggest<0||x.own<0||x.own==b.suggest){skipped++;continue;}
   rows.add(r);prices.add(price(b.suggest));u.txt(l,x.name+"\n售价 "+price(x.own)+" → "+price(b.suggest)+"  差价 "+signed(b.suggest-x.own)+"\n利润 "+price(b.profit(x.own))+" → "+price(b.profit(b.suggest))+" · "+b.reason,14,I);}
  if(rows.isEmpty()){a.msg("请勾选有有效建议且需要改价的商品");return;}
  AlertDialog d=m.dialog("预览 "+rows.size()+" 件，跳过 "+skipped+" 件",l,"下一步");d.getButton(-1).setOnClickListener(v->u.confirm("确认仅修改本地商品库的 "+rows.size()+" 个价格？将替换上一次撤销记录。",()->{
   if(locked()||m.locked){a.msg("请重新验证");return;}
   JSONArray old=new JSONArray();for(int i=0;i<rows.size();i++){Row r=rows.get(i);old.put(new JSONArray().put(r.uid).put(r.v(PRICE)).put(prices.get(i)).put(r.dirty.contains(PRICE)));r.put(PRICE,prices.get(i));r.dirty.add(PRICE);}
   p.edit().putString("undo143",old.toString()).apply();d.dismiss();chosen.clear();m.save("建议价批量修改");refresh();}));}
 void undo(){JSONArray old=Flow.read(p,"undo143");Map<String,Row> by=new HashMap<>();for(Row r:m.g.rows)by.put(r.uid,r);
  u.confirm("仅撤销仍与上次批量调价一致的商品，保留之后的手动修改。",()->{if(m.locked||locked())return;int n=0;for(int i=0;i<old.length();i++){JSONArray x=old.optJSONArray(i);Row r=by.get(x.optString(0));if(r==null||!x.optString(2).equals(r.v(PRICE)))continue;r.put(PRICE,x.optString(1));if(!x.optBoolean(3))r.dirty.remove(PRICE);n++;}
  p.edit().remove("undo143").apply();m.save("撤销批量修改");refresh();a.msg("已撤销 "+n+" 件");});}
 static String costColumn(Goods g){for(String s:g.heads.keySet())if(s.matches("^(成本|成本价|采购价|商品成本|进价|进货价|单位成本)([（(]元[）)])?$"))return s;return null;}
 void imports(Goods input){
  String col=costColumn(input);if(col==null||!input.heads.containsKey(UPC)){a.msg("首行需要 UPC 和成本列");return;}
  Map<String,Row> by=new HashMap<>();Set<String> dup=new HashSet<>();for(Row r:m.g.rows)if(by.put(r.v(UPC),r)!=null)dup.add(r.v(UPC));
  Set<String> seen=new HashSet<>();for(Row x:input.rows)if(!seen.add(x.v(UPC)))dup.add(x.v(UPC));
  LinearLayout l=m.form();List<CheckBox> checks=new ArrayList<>();List<Row> rows=new ArrayList<>();List<Long> money=new ArrayList<>();int skip=0,conflict=0;
  for(Row x:input.rows){String code=x.v(UPC);Row r=by.get(code);long v=cents(x.v(col));if(code.isEmpty()||dup.contains(code)||r==null||v<0||v>1000000000){skip++;u.txt(l,(code.isEmpty()?"缺少 UPC":code)+" · "+(dup.contains(code)?"重复":"无法匹配或成本无效"),12,O);continue;}
   long prev=cost(r,Long.MAX_VALUE);if(v==prev)continue;if(prev>=0)conflict++;checks.add(a.tasks.box(l,r.v(NAME)+"\n"+code+" · "+price(prev)+" → "+price(v),prev<0));rows.add(r);money.add(v);}
  if(rows.isEmpty()){u.info("没有可更新的成本。重复、无效或未匹配 "+skip+" 行。");return;}
  u.txt(l,"已有成本默认不覆盖，勾选后才更新。",14,O);
  AlertDialog d=m.dialog("成本预览 · 冲突 "+conflict+" · 跳过 "+skip,l,"写入已选");d.getButton(-1).setOnClickListener(v->{if(locked())return;int count=0;
   for(int i=0;i<checks.size();i++)if(checks.get(i).isChecked()){put(rows.get(i),money.get(i),"Excel 导入");count++;}
   d.dismiss();a.msg("已更新 "+count+" 件成本");if(active)refresh();});}
 void template(){file=new Book();file.row("成本模板",UPC,NAME,"成本");for(Row r:m.g.rows)file.row("成本模板",r.v(UPC),r.v(NAME),"");save("成本模板",false);}
 void save(String name,boolean secret){privateExport=secret;a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet").putExtra(Intent.EXTRA_TITLE,name+".xlsx"),45);}
 void write(android.net.Uri uri){if(file==null){a.msg("请重新选择报表");return;}Runnable done=()->{try{file.write(a.getContentResolver().openOutputStream(uri,"wt"));a.msg("已导出 "+file.data.size()+" 张工作表");}catch(Exception e){a.msg("导出失败，请检查目标文件");}finally{file=null;}};if(privateExport)guard(done);else done.run();}
 String[] names={"概况","多店对比","价格变化","历史价格","异常商品","竞争商品","关注清单","提醒记录","销量变化","价量联动","建议售价","成本利润"};
 void reports(){
  LinearLayout l=m.form();u.txt(l,"前五项与建议售价沿用价格分析范围。竞争、关注、提醒及价量数据导出本机历史。",13,S);
  CheckBox[] boxes=new CheckBox[names.length];int old=p.getInt("sheets143",3);
  for(int i=0;i<boxes.length;i++)boxes[i]=a.tasks.box(l,names[i],(old&(1<<i))!=0&&i!=11);
  u.txt(l,"成本利润默认不导出。单独勾选一项可生成单表。",13,O);
  AlertDialog d=m.dialog("选择工作表",l,"生成 Excel");d.getButton(-1).setOnClickListener(v->{int bits=0;for(int i=0;i<boxes.length;i++)if(boxes[i].isChecked())bits|=1<<i;if(bits==0){a.msg("请至少勾选一张表");return;}
   int use=bits;d.dismiss();p.edit().putInt("sheets143",use).apply();Runnable gen=()->{if(locked()&&(use&3072)!=0){a.msg("请先验证");return;}generate(use);save("门店分析",(use&3072)!=0);};
   if((bits&3072)!=0)guard(gen);else gen.run();});}
 void generate(int mask){
  file=new Book();Radar radar=a.radar;
  if((mask&992)!=0){if(!p.getBoolean("indexed142",false)){Radar.sync(p,null);p.edit().putBoolean("indexed142",true).apply();}radar.reload();}
  for(int i=0;i<names.length;i++)if((mask&(1<<i))!=0){String n=names[i];
   if(i==0){file.row(n,"统计项","数值");file.row(n,"商品数",""+ui.items.size());file.row(n,"店铺数",""+ui.shops.size());file.row(n,"生成时间",Flow.time(Flow.now()));for(int j=1;j<=5;j++){int num=0;for(Item it:ui.items)if(it.kind==j)num++;file.row(n,ui.statuses[j],""+num);}continue;}
   if(i>=5&&i<=9){
    if(i==7){file.row(n,"门店","商品名称","时间","当前价格","单次差价","累计差价","原因");for(JSONArray x:radar.events){String[] id=x.optString(0).split("\n",2);file.row(n,id[0],id[1],x.optString(1),price(x.optLong(3)),signed(x.optLong(3)-x.optLong(2)),signed(x.optLong(3)-x.optLong(4)),radar.reason(x));}continue;}
    file.row(n,"门店","商品名称","栏目","查询时间","当前价格","价格变化","销量原文","销量变化","分组","备注");
    for(Radar.Entry e:radar.all){if(i==5&&(e.own||e.cols().isEmpty())||i==6&&!e.saved)continue;
     for(int j=i<=6?e.log.size()-1:0;j<e.log.size();j++){Radar.Point x=e.log.get(j),prev=j>0?e.log.get(j-1):null;
     if(i==8&&x.sales.isEmpty())continue;file.row(n,e.shop,e.title,x.cols,x.time,price(x.value),prev==null?"":signed(x.value-prev.value),x.sales,prev==null?"":Pulse.change(prev.sales,x.sales),e.saved?e.group:"",e.note);}
    }continue;}
   List<String> columns=new ArrayList<>();for(String k:m.g.heads.keySet())if(!sensitive(k))columns.add(k);
   List<String> header=new ArrayList<>();for(String k:columns)header.add(m.g.heads.get(k));
   if(i==1)for(String s:ui.shops)Collections.addAll(header,s+" 价格",s+" 差价",s+" 销量",s+" 时间");
   else if(i==10)Collections.addAll(header,"竞店参考价","最低售价","建议价","差价");
   else if(i==11)Collections.addAll(header,"成本","毛利","毛利率","预估利润","利润保护价","建议价","原因");
   else Collections.addAll(header,"店铺","查询时间","当前价格","差价","价格变化","销量","状态");
   file.row(n,header.toArray(new String[0]));
   for(Item it:ui.items){Row r=ui.own.get(it);List<String> base=new ArrayList<>();for(String k:columns)base.add(r.v(k));
    if(i>=10){Pricing b=calc(it);if(i==10)Collections.addAll(base,price(b.competition),price(b.floor),price(b.suggest),b.suggest<0||it.own<0?"":signed(b.suggest-it.own));
     else Collections.addAll(base,price(b.cost),price(b.cost<0||it.own<0?NONE:it.own-b.cost),b.margin(it.own),price(b.profit(it.own)),price(b.protect),price(b.suggest),b.reason);
     file.row(n,base.toArray(new String[0]));continue;}
    for(Quote qt:it.quotes){Point x=qt.point;
     if(i==1){Collections.addAll(base,qt.valid?price(x.value):"",signed(qt.diff),x==null?"":x.sales,x==null?"":Flow.time(x.time));continue;}
     if(i==2&&(qt.change==NONE||qt.change==0)||i==4&&qt.valid&&it.kind!=1)continue;
     Collection<Point> rows=i==3?ui.data(Analysis.key(qt.shop,r)).values():Collections.singletonList(x);
     for(Point pt:rows){List<String> line=new ArrayList<>(base);Collections.addAll(line,qt.shop,pt==null?"":Flow.time(pt.time),pt==null?"":price(pt.value),i==3&&pt!=null&&it.own>=0?signed(pt.value-it.own):signed(qt.diff),i==3?"":signed(qt.change),pt==null?"":pt.sales,i==3?"历史记录":qt.missing?"疑似下架":!qt.valid?"无有效价格":ui.statuses[it.kind]);file.row(n,line.toArray(new String[0]));}
    }
    if(i==1)file.row(n,base.toArray(new String[0]));
   }
  }
 }
}