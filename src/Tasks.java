package local.shopcheck;
import android.app.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.*;
import static local.shopcheck.Goods.*;
class Tasks {
 final Main a;final Mine m;final SharedPreferences p;
 Tasks(Main x){a=x;m=x.mine;p=x.p;}
 String key(boolean list,String s){return (list?"named:":"upc:")+s;}
 LinkedHashMap<String,Boolean> items(boolean list,String s){return ListRun.config(p,key(list,s));}
 boolean enabled(String k,String s){return p.getBoolean(k+s,true);}
 TextView master(LinearLayout l,int count,int total,java.util.function.Consumer<Boolean> change){
  TextView b=a.control(l,"",false,()->{});mark(b,count,total);
  b.setOnClickListener(v->change.accept(!Boolean.TRUE.equals(b.getTag())));return b;
 }
 void mark(TextView b,int count,int total){
  boolean all=count>0&&count==total;b.setTag(all);b.setText((all?"☑":count==0?"☐":"▣")+" 全选  "+count+"/"+total);
 }
 void assign(){
  if(m.selected.isEmpty()||Main.shops.isEmpty()){a.msg("请先添加店铺并勾选商品");return;}
  LinearLayout l=m.form();List<Runnable> updates=new ArrayList<>();
  for(boolean list:new boolean[]{false,true}){
   String title=list?"按列表查 · 指定商品":"按 UPC 查";
   Button h=new Button(a);l.addView(h);LinearLayout sub=new LinearLayout(a);sub.setOrientation(1);l.addView(sub);sub.setVisibility(8);
   int n=Main.shops.size(),total=m.selected.size();int[] cnt=new int[n];List<Button> opts=new ArrayList<>();
   Button b=new Button(a);sub.addView(b);
   Runnable paint=()->{
    int full=0,used=0;
    for(int i=0;i<n;i++){if(cnt[i]==total)full++;if(cnt[i]>0)used++;
     opts.get(i).setText((cnt[i]==total?"☑ ":cnt[i]>0?"▣ ":"☐ ")+Main.shops.get(i)[0]+"   "+cnt[i]+"/"+total+" 件");}
    b.setText((full==n?"☑ ":used>0?"▣ ":"☐ ")+"全选");b.setTag(full==n);
    h.setText(title+"   "+used+"/"+n+" 家    "+(sub.getVisibility()==0?"收起":"展开"));
   };
   h.setOnClickListener(v->{sub.setVisibility(sub.getVisibility()==0?8:0);paint.run();});
   b.setOnClickListener(v->{Arrays.fill(cnt,(boolean)b.getTag()?0:total);paint.run();});
   for(int j=0;j<n;j++){
    int i=j;String shop=Main.shops.get(i)[0];Map<String,Boolean> data=items(list,shop);
    for(Row r:m.selected)if(data.containsKey(r.uid))cnt[i]++;
    Button c=new Button(a);opts.add(c);sub.addView(c);c.setOnClickListener(v->{cnt[i]=cnt[i]==total?0:total;paint.run();});
    updates.add(()->{if(cnt[i]!=0&&cnt[i]!=total)return;
     for(Row r:m.selected)if(cnt[i]==0)data.remove(r.uid);else if(list||!r.v(UPC).isEmpty())data.putIfAbsent(r.uid,true);
     ListRun.saveConfig(p,key(list,shop),data);});
   }paint.run();
  }
  AlertDialog d=m.dialog("添加到 · "+m.selected.size()+" 件",l,"确认修改");
  d.getButton(-1).setOnClickListener(v->{for(Runnable u:updates)u.run();d.dismiss();a.msg("已更新，缺少 UPC 的商品仅可加入列表查询");});
 }
 void card(String shop,String key,String desc,boolean open){
  LinearLayout bar=m.bar();bar.setPadding(18,18,18,18);android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();g.setColor(0xffe1f2ec);g.setCornerRadius(a.dp(12));bar.setBackground(g);
  ((LinearLayout.LayoutParams)bar.getLayoutParams()).bottomMargin=a.dp(8);
  Runnable toggle=()->{if(!a.closed.add(key))a.closed.remove(key);a.render();};
  TextView t=Review.label(a,bar,shop+"\n"+desc,16,m.ink);t.setTypeface(null,1);t.setLayoutParams(new LinearLayout.LayoutParams(0,-2,3));bar.setGravity(16);bar.setOnClickListener(v->toggle.run());
  a.control(bar,open?"收起":"展开",true,toggle);
 }
 CheckBox box(LinearLayout l,String s,boolean on){CheckBox b=new CheckBox(a);b.setText(s);b.setChecked(on);l.addView(b);return b;}
 List<String> links(Row r,boolean remove){
  List<String> out=new ArrayList<>();for(String[] s:Main.shops)for(boolean list:new boolean[]{false,true}){
   Map<String,Boolean> data=items(list,s[0]);if(data.remove(r.uid)==null)continue;
   out.add(s[0]+(list?" · 按列表查":" · 按 UPC 查"));
   if(remove)ListRun.saveConfig(p,key(list,s[0]),data);
  }
  if(remove)p.edit().remove("override:"+r.uid).apply();return out;
 }
 String[] values(Row r){
  String[] v=Spec.auto(r);try{JSONArray j=new JSONArray(p.getString("override:"+r.uid,"[]"));for(int i=0;i<8;i++)if(!j.isNull(i))v[i]=j.getString(i);}catch(Exception ignored){}return v;
 }
 int shared(int i){return p.getInt("mask:"+i,Spec.defaults(i));}
 int mask(Row r,String[] v){
  int def=inherit(r,Arrays.asList(Spec.types).indexOf(v[7]));
  try{int x=new JSONArray(p.getString("override:"+r.uid,"[]")).optInt(8,-1);return x<0?def:x;}catch(Exception e){return def;}
 }
 String reason(Row r,boolean list){String[] v=values(r);return !list&&r.v(UPC).isEmpty()?"缺少 UPC":Spec.missing(v,mask(r,v));}
 String scope(String s,int i){return "scope:"+s.length()+":"+s+":"+i;}
 int inherit(Row r,int i){
  List<String> names=new ArrayList<>();names.add(r.brand());for(String g:r.groups)if(!names.contains(g))names.add(g);
  for(int k:new int[]{i,-1})for(String n:names)if(p.contains(scope(n,k)))return p.getInt(scope(n,k),7);
  return shared(i);
 }
 void global(){m.choose("匹配规则设置",new String[]{"按品类","按分组","按分组＋品类"},x->{
  if(x==0){m.choose("品类",Spec.types,i->configure(null,i));return;}
  String[] g=Arrays.copyOfRange(m.groups(),1,m.groups().length);if(g.length==0){a.msg("请先导入商品");return;}
  m.choose("选择分组",g,j->{if(x==1)groupRule(g[j],-1);else m.choose(g[j],Spec.types,i->groupRule(g[j],i));});
 });}
 void groupRule(String name,int kind){
  String key=scope(name,kind);LinearLayout l=m.form();int bits=p.getInt(key,kind<0?7:p.getInt(scope(name,-1),shared(kind)));
  CheckBox[] bs=new CheckBox[5];for(int i=0;i<5;i++)bs[i]=box(l,Spec.fields[i],(bits&(1<<i))!=0);
  Button reset=new Button(a);reset.setText("移除此规则，恢复继承");l.addView(reset);
  AlertDialog d=m.dialog(name+" · "+(kind<0?"全部品类":Spec.types[kind]),l,"保存");m.guard(d,l);
  reset.setOnClickListener(v->{p.edit().remove(key).apply();d.dismiss();a.render();});
  d.getButton(-1).setOnClickListener(v->{int mask=0;for(int j=0;j<5;j++)if(bs[j].isChecked())mask|=1<<j;
   if((mask&3)==0){a.msg("至少选择品牌或系列");return;}p.edit().putInt(key,mask).apply();d.dismiss();a.render();});
 }
 void configure(Row r,int index){
  boolean global=r==null;LinearLayout l=m.form();String[] v=global?null:values(r);
  int kind=global?index:Arrays.asList(Spec.types).indexOf(v[7]);
  Spinner sp=new Spinner(a);EditText[] fields=new EditText[7];
  boolean own=false;
  if(!global){
   sp.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,Spec.types));sp.setSelection(kind);l.addView(sp);
   for(int i=0;i<7;i++)fields[i]=m.field(l,Spec.fields[i],v[i]);
   try{own=new JSONArray(p.getString("override:"+r.uid,"[]")).optInt(8,-1)>=0;}catch(Exception ignored){}
  }
  CheckBox custom=box(l,global?"品类必填条件":"单独设置本商品必填条件",global||own);if(global)custom.setEnabled(false);
  CheckBox[] bs=new CheckBox[5];int mask=global?shared(kind):mask(r,v);
  for(int i=0;i<5;i++)bs[i]=box(l,Spec.fields[i],(mask&(1<<i))!=0);
  Runnable refresh=()->{for(int i=0;i<5;i++){bs[i].setEnabled(custom.isChecked());if(!custom.isChecked())bs[i].setChecked((inherit(r,sp.getSelectedItemPosition())&(1<<i))!=0);}};
  if(!global){
   custom.setOnCheckedChangeListener((b,c)->refresh.run());
   sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> v){}public void onItemSelected(AdapterView<?> v,View w,int i,long id){refresh.run();}});
  }
  Button reset=new Button(a);reset.setText(global?"恢复默认":"重新自动识别");l.addView(reset);
  AlertDialog d=m.dialog(global?Spec.types[kind]:r.v(NAME),l,"保存");m.guard(d,l);
  reset.setOnClickListener(x->{
   if(global){for(int j=0;j<5;j++)bs[j].setChecked((Spec.defaults(kind)&(1<<j))!=0);}
   else{String[] init=Spec.auto(r);for(int j=0;j<7;j++)fields[j].setText(init[j]);sp.setSelection(Arrays.asList(Spec.types).indexOf(init[7]));custom.setChecked(false);}
  });
  d.getButton(-1).setOnClickListener(x->{
   int bits=0;for(int j=0;j<5;j++)if(bs[j].isChecked())bits|=1<<j;
   if(custom.isChecked()&&(bits&3)==0){a.msg("至少要求品牌或系列 / 款式");return;}
   if(global)p.edit().putInt("mask:"+kind,bits).apply();
   else{
    JSONArray arr=new JSONArray();String[] init=Spec.auto(r);
    for(int j=0;j<8;j++){String val=j==7?Spec.types[sp.getSelectedItemPosition()]:m.val(fields[j]);arr.put(val.equals(init[j])?JSONObject.NULL:val);}
    arr.put(custom.isChecked()?bits:-1);p.edit().putString("override:"+r.uid,arr.toString()).apply();
   }
   d.dismiss();a.render();
  });
 }
 void toggle(String label,String prefix,String s){
  CheckBox c=box(a.box,label,enabled(prefix,s));c.setOnCheckedChangeListener((b,v)->{p.edit().putBoolean(prefix+s,v).apply();a.render();});
 }
 void queue(String shop,boolean list){
  LinkedHashMap<String,Boolean> data=items(list,shop);String key=key(list,shop);
  if(list){toggle("栏目查询","sections:",shop);toggle("指定商品查询","specific:",shop);}
  boolean open=a.closed.contains(key);int count=Collections.frequency(data.values(),true);
  if(list){
   Map<String,Boolean> cfg=ListRun.config(p,shop);LinearLayout tabs=m.bar();
   a.control(tabs,"查询栏目 "+Collections.frequency(cfg.values(),true)+"/"+cfg.size(),!open,()->{a.closed.remove(key);a.render();});
   a.control(tabs,"指定商品 "+count+"/"+data.size(),open,()->{a.closed.add(key);a.render();});
  }else card(shop,key,"已选商品 "+count+"/"+data.size()+" 件",open);
  if(!open)return;
  if(data.isEmpty()){a.line("从「我的商品」勾选后添加到此店。",14,m.ink);return;}
  LinearLayout bar=m.bar();
  master(bar,count,data.size(),v->{data.replaceAll((k,b)->v);ListRun.saveConfig(p,key,data);a.render();});
  for(Row r:m.g.rows)if(data.containsKey(r.uid)){
   String err=reason(r,list);LinearLayout l=m.bar();CheckBox cb=box(l,r.v(NAME)+(err.isEmpty()?"":"\n待审核 · "+err),data.get(r.uid));
   cb.setLayoutParams(new LinearLayout.LayoutParams(0,-2,4));
   cb.setOnCheckedChangeListener((b,v)->{data.put(r.uid,v);ListRun.saveConfig(p,key,data);a.render();});
   a.control(l,"规则",false,()->configure(r,0));a.control(l,"移除",false,()->{data.remove(r.uid);ListRun.saveConfig(p,key,data);a.render();});
  }
 }

 static class Plan {
  List<String[]> library=new ArrayList<>();
  Map<String,String[]> templates=new HashMap<>();
  long replaces;boolean force,retry;Map<String,Integer> manual=new HashMap<>();Map<String,List<String>> cols=new HashMap<>();
  boolean list;long id=System.currentTimeMillis();
  List<String[]> stores=new ArrayList<>(),records=new ArrayList<>();
  Map<String,List<String[]>> rules=new HashMap<>(),results=new HashMap<>();
  String join(String[] row){String[] copy=row.clone();for(int i=0;i<copy.length;i++)copy[i]=copy[i].replace("\ue001"," ");return String.join("\ue001",copy);}
  void save(SharedPreferences p){
   SharedPreferences.Editor e=p.edit();int i=0;
   for(String[] row:records)e.putString("r:"+(id+i++),join(row));e.putInt("size13:"+id,i).apply();
  }
 }
 void snapshot(Plan plan){
  JSONArray stores=new JSONArray();for(String[] s:plan.stores)stores.put(s[0]);
  String id=(plan.list?"列表指定 ":"商品批次 ")+plan.id;
  p.edit().putString("participants:"+id,stores.toString()).putString("snapshot:"+id,p.getString("goods12","")).apply();
 }
 void launch(boolean list){
  Plan plan=new Plan();plan.list=list;int invalid=0;
  if(list)for(Row r:m.g.rows){
   String[] v=values(r);int mask=mask(r,v);if(!Spec.missing(v,mask).isEmpty())continue;
   String[] rule=Spec.rule(r,v,mask);plan.library.add(rule);plan.templates.put(r.uid,new String[]{r.v(UPC),r.v(NAME)});
  }
  for(String[] s:list?Main.shops:a.upc.ordered()){
   if(list){if(!p.getBoolean("listOn:"+s[0],true))continue;}else if(!a.upc.on(s[0]))continue;
   String name=s[0];List<String[]> rules=new ArrayList<>(),res=new ArrayList<>();
   plan.rules.put(name,rules);plan.results.put(name,res);
   Map<String,Boolean> data=items(list,name);
   if(!list||enabled("specific:",name))for(Row r:m.g.rows)if(Boolean.TRUE.equals(data.get(r.uid))){
    String[] v=values(r),rule=Spec.rule(r,v,mask(r,v));String err=reason(r,list);
    String[] row=new String[Core.head.length];Arrays.fill(row,"");row[0]=(list?"列表指定 ":"商品批次 ")+plan.id;row[1]=java.time.LocalDateTime.now().withNano(0).toString();row[2]=name;row[5]=r.v(UPC);row[6]=r.v(NAME);row[13]="未执行";row[17]=r.uid;
    if(!err.isEmpty()){invalid++;row[13]="待人工审核";row[14]=err;}
    else{rules.add(rule);res.add(row);}
    plan.records.add(row);
   }
   if(!rules.isEmpty()||list&&enabled("sections:",name)&&ListRun.config(p,name).containsValue(true))plan.stores.add(s);
  }
  if(plan.stores.isEmpty()&&invalid==0){a.msg("请勾选要查询的商品或栏目");return;}
  if(list)Flow.preview(a,plan);else a.upc.launch(plan);
 }
}

