package local.shopcheck;
import android.app.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import java.time.*;
import java.util.*;
import org.json.*;
import static local.shopcheck.Goods.*;
import static local.shopcheck.Market.*;
class Analysis {
 final Main a;final Mine m;final SharedPreferences p;
 boolean active,stale,linked;int page,style,filter,ref,sort;
 int green=0xff126458,ink=0xff15352e,muted=0xff536e67;
 String[] statuses={"全部商品","我的价格偏高","我的价格偏低","价格居中","价格持平","缺少对比数据","有店涨价","有店降价","参与对比"};
 int[] colors={0xff126458,0xffaf362b,0xff126458,0xff955500,0xff526a65,0xff687673,0xffae4220,0xff126458,0xff126458};
 String[] refs={"上次成功查询","7 天前","30 天前","指定日期"};
 String[] sorts={"商品库顺序","售价 ↑","售价 ↓","最大绝对差价 ↓","最大绝对差价 ↑","最高销量 ↓","最高销量 ↑","名称 ↑","名称 ↓"};
 String batch="",from="",to="",custom="",group="",brand="",category="";
 String[] fields={"商品名称 / UPC","我的最低价","我的最高价","绝对差价下限","绝对差价上限","对方销量下限","对方销量上限"};
 String[] values={"","","","","","",""};
 Set<String> shops=new LinkedHashSet<>(),available=new LinkedHashSet<>();
 Map<String,Series> series=new HashMap<>();Map<String,Map<String,Long>> batches=new TreeMap<>(Collections.reverseOrder());
 Map<Item,Row> own=new IdentityHashMap<>();List<Item> items=new ArrayList<>();
 Analysis(Main a){this.a=a;m=a.mine;p=a.p;style=p.getInt("layout14",0);if(!m.locked)track(m,"首次记录");}
 static void track(Mine m,String source){
  SharedPreferences p=m.a.p;SharedPreferences.Editor edit=p.edit();long t=Flow.now();
  for(Row r:m.g.rows){
   String k="my14:"+r.uid;JSONArray log=Flow.read(p,k);long v=cents(r.v(PRICE));
   if(log.length()==0&&v==NONE)continue;
   if(log.length()>0&&log.optJSONArray(log.length()-1).optLong(1)==v)continue;
   log.put(new JSONArray().put(t).put(v).put(source));edit.putString(k,log.toString());
  }edit.apply();
 }
 static String id(Row r){return r.v(UPC).isEmpty()?r.uid:r.v(UPC);}
 static String key(String shop,Row r){return shop+"\n"+id(r);}
 Series data(String k){return series.computeIfAbsent(k,x->new Series());}
 void load(){
  series.clear();batches.clear();available.clear();for(String[] s:Main.shops)available.add(s[0]);
  for(String k:p.getAll().keySet()){
   if(k.startsWith("last14:")){JSONArray prev=Flow.read(p,k);data(k.substring(7)).add(prev.optLong(0),cents(prev.optString(1)),"","上次查询");}else if(k.startsWith("trend:")){
    String code=k.substring(6);available.add(code.split("\n")[0]);JSONArray t=Flow.read(p,k),log=t.optJSONArray(6);Series ss=data(code);
    if(log!=null)for(int i=0;i<log.length();i++){JSONArray x=log.optJSONArray(i);ss.add(x.optLong(0),cents(x.optString(1)),"","价格记录");}
    ss.add(t.optLong(2),cents(t.optString(3)),"","最近查询");
   }else if(k.startsWith("my14:")){
    JSONArray log=Flow.read(p,k);for(int i=0;i<log.length();i++){JSONArray x=log.optJSONArray(i);data(k).add(x.optLong(0),x.optLong(1),"",x.optString(2));}
   }
  }
  for(String k:p.getAll().keySet())if(k.startsWith("r:")){
   String[] r=a.record(k);if(r.length<18||r[0].contains("演示")||r[0].contains("测试")||r[13].equals("未执行"))continue;
   String code=r[2]+"\n"+(r[5].isEmpty()?r[17]:r[5]);available.add(r[2]);
   Map<String,Long> b=batches.computeIfAbsent(r[0],x->new HashMap<>());b.putIfAbsent(code,-1L);
   if(Batch.kind(r)!=1||cents(r[9])==NONE)continue;
   long t=Flow.stamp(r[1]);if(t<=0)continue;
   data(code).add(t,cents(r[9]),r[11],"查询");b.put(code,t);
  }
 }
 void open(String id){a.profit.active=false;a.radar.tab=-1;
  linked=id!=null;active=true;load();batch=id==null?"":id;from=to="";shops.clear();reset();
  chooseShops();refresh();
 }
 void chooseShops(){
  shops.clear();for(String s:available)if(batch.isEmpty()?Main.shops.stream().anyMatch(row->row[0].equals(s)):batches.getOrDefault(batch,Collections.emptyMap()).keySet().stream().anyMatch(k->k.startsWith(s+"\n")))shops.add(s);
  if(shops.isEmpty()&&batch.isEmpty())shops.addAll(available);
 }
 void reset(){Arrays.fill(values,"");brand=category=group="";filter=sort=page=0;}
 void refresh(){page=0;a.render();a.sc.scrollTo(0,0);}
 void close(){if(a.profit.active){a.profit.active=false;a.render();return;}if(a.radar.tab>=0){a.radar.back();return;}active=false;a.render();a.sc.scrollTo(0,0);}
 TextView text(String s,int size,int color){return a.line(s,size,color);}
 void title(String s){text(s,19,ink).setTypeface(null,1);}
 void action(LinearLayout bar,String s,boolean yes,Runnable fn){a.control(bar,s,yes,fn);}
 static long bound(String s,long def){return s.isEmpty()?def:cents(s);}
 long margin(Row r){
  if(p.contains("gap14:"+r.brand()))return p.getLong("gap14:"+r.brand(),0);
  for(String g:r.groups)if(p.contains("gap14:"+g))return p.getLong("gap14:"+g,0);
  return p.getLong("gap14:",0);
 }
 boolean passes(Item x){
  if(!values[1].isEmpty()||!values[2].isEmpty())if(x.own==NONE||x.own<bound(values[1],0)||x.own>bound(values[2],Long.MAX_VALUE))return false;
  boolean gap=!values[3].isEmpty()||!values[4].isEmpty(),sold=!values[5].isEmpty()||!values[6].isEmpty();
  if(!gap&&!sold)return true;
  for(Quote q:x.quotes)if(q.valid&&(!gap||q.diff!=NONE&&Math.abs(q.diff)>=bound(values[3],0)&&Math.abs(q.diff)<=bound(values[4],Long.MAX_VALUE))&&
   (!sold||q.sold>=bound(values[5],0)/100&&q.sold<=(values[6].isEmpty()?Long.MAX_VALUE:cents(values[6])/100)))return true;
  return false;
 }
 void compute(){
  own.clear();items.clear();long now=Flow.now(),ttl=Flow.ttl(p,0);
  long start=from.isEmpty()?0:day(LocalDate.parse(from)),end=to.isEmpty()?now:day(LocalDate.parse(to).plusDays(1))-1;
  long cutoff=custom.isEmpty()?0:day(LocalDate.parse(custom).plusDays(1))-1;
  Map<String,Long> b=batches.getOrDefault(batch,Collections.emptyMap());
  for(Row r:m.g.rows){
   if(!r.in(group)||!brand.isEmpty()&&!r.brand().equals(brand)||!category.isEmpty()&&!a.tasks.values(r)[7].equals(category))continue;
   if(!(r.v(NAME)+" "+r.v(UPC)).toLowerCase(Locale.ROOT).contains(values[0].toLowerCase(Locale.ROOT)))continue;
   Item x=new Item(r.v(NAME),r.v(UPC),cents(r.v(PRICE)),margin(r));boolean included=batch.isEmpty();
   for(String s:shops){
    String k=key(s,r);if(b.containsKey(k))included=true;
    x.quotes.add(new Quote(s,data(k),start,end,batch.isEmpty()?0:b.getOrDefault(k,-1L),now,ttl,stale,batch.isEmpty()&&from.isEmpty()&&p.getInt("miss13:"+k,0)>=3,ref,cutoff));
   }
   if(!included)continue;x.finish();if(!passes(x))continue;items.add(x);own.put(x,r);
  }
  if(sort>0)items.sort((x,y)->{
   if(sort>=7)return (sort==7?1:-1)*x.name.compareTo(y.name);
   long i=sort<=2?x.own:sort<=4?x.maxGap:x.maxSale,j=sort<=2?y.own:sort<=4?y.maxGap:y.maxSale;
   if(i<0||j<0)return i<0?j<0?0:1:-1;
   return (sort==1||sort==4||sort==6?1:-1)*Long.compare(i,j);
  });
 }
 void metric(LinearLayout bar,int k){
  int n=0;for(Item x:items)if(x.accepts(k))n++;
  TextView t=a.control(bar,statuses[k]+"\n"+n+" 件",filter==k,()->{filter=filter==k?0:k;refresh();});
  t.setTypeface(null,1);if(filter!=k)t.setTextColor(colors[k]);t.getLayoutParams().height=a.dp(59);
 }
 void show(){if(a.profit.active){a.profit.show();return;}if(a.radar.tab>=0){a.radar.show();return;}
  compute();if(linked)a.button("‹ 返回查询结果",false,v->close());
  text("价格分析",27,ink).setTypeface(null,1);
  LinearLayout tools=m.bar();for(int i=0;i<4;i++){if(i==2)tools=m.bar();int j=i;action(tools,a.radar.pages[i]+" ›",false,()->a.radar.open(j));}
  LinearLayout costBar=m.bar();action(costBar,"成本与定价 ›",false,a.profit::open);action(costBar,"自选报表导出",false,a.profit::reports);
  a.button(!batch.isEmpty()?"批次 · "+batch:from.isEmpty()?"最近成功查询  ›":from+" 至 "+to,false,v->range());
  LinearLayout bar=m.bar();action(bar,"对比店铺 "+shops.size(),false,this::stores);action(bar,"差价阈值",false,this::threshold);
  CheckBox c=a.tasks.box(a.box,"包含已过期价格",stale);c.setOnCheckedChangeListener((v,on)->{stale=on;refresh();});
  title("价格概况");for(int[] pair:new int[][]{{8,5},{1,2},{3,4},{6,7}}){bar=m.bar();for(int k:pair)metric(bar,k);}
  text("涨跌按商品计，多店涨跌方向不同时两项都会计入。",12,muted);
  a.button("涨跌基准 · "+(ref==3?custom:refs[ref]),false,v->m.choose("与哪次价格比较",refs,i->{if(i==3)date("选择对比日期",LocalDate.now().minusDays(1),d->{custom=d.toString();ref=3;refresh();});else{ref=i;refresh();}}));
  bar=m.bar();action(bar,"多店对比",false,()->{style(2);});action(bar,"价格走势",false,this::pickChart);
  bar=m.bar();action(bar,"组合筛选",false,this::filters);action(bar,"常用方案",false,this::presets);action(bar,"重置",false,()->{reset();refresh();});
  a.button("排序 · "+sorts[sort],false,v->m.choose("排序",sorts,i->{sort=i;refresh();}));
  List<Item> visible=new ArrayList<>();for(Item x:items)if(x.accepts(filter))visible.add(x);
  if(!values[0].isEmpty()||!brand.isEmpty()||!category.isEmpty()||!group.isEmpty())text(("筛选  "+values[0]+"  "+brand+"  "+group+"  "+category).trim(),13,green);
  title(statuses[filter]+" · "+visible.size()+" 件");
  bar=m.bar();String[] names={"精简列表","商品卡片","横向表格"};for(int i=0;i<3;i++){int j=i;action(bar,names[i],i==style,()->style(j));}
  text("差价 = 对方价 − 我的当前价。点击商品查看明细和走势。",12,muted);
  if(visible.isEmpty()){text("暂无符合条件的商品，请检查商品库、店铺和筛选条件。",15,muted);return;}
  int max=(visible.size()-1)/30;page=Math.min(page,max);List<Item> part=visible.subList(page*30,Math.min(visible.size(),page*30+30));
  if(style==2)table(part);else for(Item x:part)card(x);
  if(max>0){bar=m.bar();action(bar,"上一页",false,()->{page=Math.max(0,page-1);a.render();a.sc.scrollTo(0,0);});action(bar,(page+1)+" / "+(max+1),false,()->{});action(bar,"下一页",false,()->{page=Math.min(max,page+1);a.render();a.sc.scrollTo(0,0);});}
 }
 void style(int i){style=i;p.edit().putInt("layout14",i).apply();refresh();}
 String summary(Item x){return statuses[x.kind]+" · "+x.count+"/"+shops.size()+" 家有价格";}
 String detail(Quote q){
  if(q.point==null)return "无记录";
  return "¥"+price(q.point.value)+(q.expired?"  已过期":"")+(q.missing?"  疑似下架":"")+
   (q.valid?"   差 "+signed(q.diff)+"   涨跌 "+signed(q.change):"   不计入对比")+"\n"+Flow.time(q.point.time).replace("T"," ")+"  "+q.point.sales;
 }
 void card(Item x){
  LinearLayout card=m.form();a.box.addView(card);GradientDrawable bg=new GradientDrawable();bg.setColor(0xffffffff);bg.setCornerRadius(a.dp(12));card.setBackground(bg);
  ((LinearLayout.LayoutParams)card.getLayoutParams()).topMargin=a.dp(10);card.setPadding(a.dp(10),a.dp(8),a.dp(10),a.dp(8));
  Review.label(a,card,x.name+"   ¥"+price(x.own),16,ink).setTypeface(null,1);
  Review.label(a,card,summary(x),14,colors[x.kind]);
  LinearLayout extra=new LinearLayout(a);extra.setOrientation(1);card.addView(extra);
  Review.label(a,extra,"UPC "+x.code+" · 阈值 ¥"+price(x.margin),13,muted);
  for(Quote q:x.quotes)Review.label(a,extra,q.shop+"\n"+detail(q),14,q.valid?ink:muted);
  Button b=new Button(a);b.setText("查看价格走势");extra.addView(b);b.setOnClickListener(v->graph(x));
  extra.setVisibility(style==0?8:0);card.setOnClickListener(v->extra.setVisibility(extra.getVisibility()==0?8:0));
 }
 void table(List<Item> rows){
  HorizontalScrollView h=new HorizontalScrollView(a);TableLayout t=new TableLayout(a);h.addView(t);a.box.addView(h);
  TableRow head=new TableRow(a);t.addView(head);cell(head,"商品 / 我的价格",green);for(String s:shops)cell(head,s,green);
  for(Item x:rows){TableRow row=new TableRow(a);t.addView(row);cell(row,x.name+"  ¥"+price(x.own)+"\n"+summary(x),colors[x.kind]);for(Quote q:x.quotes)cell(row,detail(q),q.valid?ink:muted);row.setOnClickListener(v->graph(x));}
 }
 void cell(TableRow r,String s,int color){TextView t=new TextView(a);t.setWidth(a.dp(215));t.setText(s);t.setTextSize(14);t.setTextColor(color);t.setPadding(14,20,14,20);r.addView(t);}

 void date(String label,LocalDate init,java.util.function.Consumer<LocalDate> fn){
  DatePickerDialog d=new DatePickerDialog(a,(v,y,mo,day)->fn.accept(LocalDate.of(y,mo+1,day)),init.getYear(),init.getMonthValue()-1,init.getDayOfMonth());d.setTitle(label);d.getDatePicker().setMaxDate(Flow.now());d.show();
 }
 void dates(java.util.function.BiConsumer<LocalDate,LocalDate> fn){
  date("开始日期",LocalDate.now().minusDays(29),x->date("结束日期",LocalDate.now(),y->{if(y.isBefore(x))a.msg("结束日期不能早于开始日期");else fn.accept(x,y);}));
 }
 void range(){
  m.choose("分析范围",new String[]{"最新成功价格","指定查询批次","实际读取日期范围"},i->{
   if(i==0){batch=from=to="";chooseShops();refresh();}
   if(i==1){String[] keys=batches.keySet().toArray(new String[0]);if(keys.length==0){a.msg("暂无批次");return;}
    String[] labels=keys.clone();for(int j=0;j<keys.length;j++)try{labels[j]=Flow.time(Long.parseLong(keys[j].substring(keys[j].lastIndexOf(' ')+1))).replace("T"," ")+" · "+keys[j].split(" ")[0];}catch(Exception ignored){}
    m.choose("批次",labels,j->{batch=keys[j];from=to="";chooseShops();refresh();});}
   if(i==2)dates((x,y)->{batch="";from=x.toString();to=y.toString();chooseShops();refresh();});
  });
 }
 void stores(){
  String[] names=available.toArray(new String[0]);boolean[] checked=new boolean[names.length];for(int i=0;i<names.length;i++)checked[i]=shops.contains(names[i]);
  new AlertDialog.Builder(a).setTitle("参与对比的店铺").setMultiChoiceItems(names,checked,(d,i,v)->checked[i]=v).setPositiveButton("应用",(d,i)->{
   Set<String> s=new LinkedHashSet<>();for(int j=0;j<names.length;j++)if(checked[j])s.add(names[j]);if(s.isEmpty()){a.msg("至少选择一家");return;}shops=s;refresh();}).setNegativeButton("取消",null).show();
 }
 void threshold(){
  String[] groups=m.groups();LinearLayout l=m.form();List<EditText> ed=new ArrayList<>();Review.label(a,l,"差价绝对值不超过阈值视为持平。分组留空继承全局，多个分组优先使用品牌组。",14,muted);
  for(String s:groups)ed.add(m.field(l,s.isEmpty()?"全局（元）":s,p.contains("gap14:"+s)?price(p.getLong("gap14:"+s,0)):s.isEmpty()?"0.00":""));
  AlertDialog d=m.dialog("差价阈值",l,"保存");d.getButton(-1).setOnClickListener(v->{SharedPreferences.Editor e=p.edit();int i=0;
   for(String s:groups){EditText t=ed.get(i++);String val=m.val(t);if(val.isEmpty())e.remove("gap14:"+s);else if(cents(val)<0){t.setError("请输入非负金额");return;}else e.putLong("gap14:"+s,cents(val));}
   e.apply();d.dismiss();refresh();});
 }
 Spinner spinner(LinearLayout l,String label,String[] names,String current){
  String[] list=names.clone();list[0]="全部"+label;Spinner sp=new Spinner(a);sp.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,list));sp.setSelection(Math.max(0,Arrays.asList(names).indexOf(current)));l.addView(sp);return sp;
 }
 void filters(){
  LinearLayout l=m.form();EditText[] ed=new EditText[fields.length];ed[0]=m.field(l,fields[0],values[0]);
  String[] gs=m.groups();Set<String> brands=new TreeSet<>();brands.add("");for(Row r:m.g.rows)brands.add(r.brand());String[] bs=brands.toArray(new String[0]),cats=Arrays.copyOf(Spec.types,Spec.types.length+1);System.arraycopy(Spec.types,0,cats,1,Spec.types.length);cats[0]="";
  Spinner groupBox=spinner(l,"分组",gs,group),brandBox=spinner(l,"品牌",bs,brand),typeBox=spinner(l,"品类",cats,category);
  for(int i=1;i<fields.length;i++){ed[i]=m.field(l,fields[i],values[i]);ed[i].setInputType(i>4?2:8194);}
  Review.label(a,l,"区间含边界。已售 300+ 按下限 300 筛选。涨跌方向在概况中选择。",13,muted);
  AlertDialog d=m.dialog("组合筛选",l,"应用");d.getButton(-1).setOnClickListener(v->{String[] next=values.clone();
   for(int j=0;j<next.length;j++){next[j]=m.val(ed[j]);if(j>0&&!next[j].isEmpty()&&cents(next[j])<0){ed[j].setError("请输入非负数字");return;}}
   for(int j=1;j<7;j+=2)if(bound(next[j],0)>bound(next[j+1],Long.MAX_VALUE)){ed[j+1].setError("上限小于下限");return;}
   values=next;group=gs[groupBox.getSelectedItemPosition()];brand=bs[brandBox.getSelectedItemPosition()];category=cats[typeBox.getSelectedItemPosition()];d.dismiss();refresh();});
 }
 void presets(){
  List<String> names=new ArrayList<>();names.add("＋ 保存当前筛选和排序");for(String k:p.getAll().keySet())if(k.startsWith("preset14:"))names.add(k.substring(9));
  m.choose("常用筛选",names.toArray(new String[0]),i->{
   if(i==0){LinearLayout l=m.form();EditText name=m.field(l,"方案名称（同名覆盖）","");AlertDialog d=m.dialog("保存方案",l,"保存");d.getButton(-1).setOnClickListener(v->{if(m.val(name).isEmpty())return;
    JSONArray x=new JSONArray().put(new JSONArray(Arrays.asList(values))).put(group).put(brand).put(category).put(sort).put(filter).put(new JSONArray(shops)).put(stale).put(ref).put(custom);
    p.edit().putString("preset14:"+m.val(name),x.toString()).apply();d.dismiss();a.msg("已保存");});return;}
   String k="preset14:"+names.get(i);m.choose(names.get(i),new String[]{"应用","删除"},j->{if(j==1){p.edit().remove(k).apply();return;}
    JSONArray x=Flow.read(p,k);values=Flow.strings(x.optJSONArray(0));group=x.optString(1);brand=x.optString(2);category=x.optString(3);sort=x.optInt(4);filter=x.optInt(5);
    shops=new LinkedHashSet<>(Arrays.asList(Flow.strings(x.optJSONArray(6))));shops.retainAll(available);if(shops.isEmpty())chooseShops();stale=x.optBoolean(7);ref=x.optInt(8);custom=x.optString(9);refresh();});
  });
 }
 void pickChart(){
  List<Item> choices=new ArrayList<>();for(Item x:items)if(x.accepts(filter))choices.add(x);
  if(choices.isEmpty()){a.msg("暂无符合条件的商品");return;}
  String[] names=new String[choices.size()];for(int j=0;j<names.length;j++)names[j]=choices.get(j).name+"  "+choices.get(j).code;
  m.choose("查看商品走势",names,i->graph(choices.get(i)));
 }
 void graph(Item x){new Plot(this,own.get(x)).show();}
}

