package local.shopcheck;
import android.app.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.net.Uri;
import java.util.*;
import java.io.*;
import org.json.*;
import static local.shopcheck.Goods.*;
class Mine {
 Main a; Goods g=new Goods();int tab=-1,page,sort,sale;String group="",q="",lo="",hi="";
 int ink=0xff15352e,green=0xff126458;
 Set<Row> selected=Collections.newSetFromMap(new IdentityHashMap<Row,Boolean>());
 List<Row> visible=new ArrayList<>(),out;
 String[] sorts={"原始顺序","手动拖动","价格 ↑","价格 ↓","销售指数 ↑","销售指数 ↓","名称 ↑","名称 ↓"};
 Mine(Main m){a=m;
  try{
   JSONArray all=new JSONArray(a.p.getString("goods12","[[],[]]"));
   JSONArray head=all.getJSONArray(0);
   for(int i=0;i<head.length();i+=2)g.heads.put(head.getString(i),head.getString(i+1));
   add(g.custom,all.getJSONArray(1));
   for(int i=2;i<all.length();i++){
    JSONArray x=all.getJSONArray(i);Row r=new Row();r.order=x.getInt(0);add(r.dirty,x.getJSONArray(1));add(r.groups,x.getJSONArray(2));
    int j=3;for(String k:g.heads.keySet())r.put(k,x.optString(j++));r.uid=x.optString(j,"legacy"+i);g.rows.add(r);
   }
  }catch(Exception e){a.msg("商品库读取失败");locked=true;}
 }
 boolean locked;
 void add(Set<String>s,JSONArray x){for(int i=0;i<x.length();i++)s.add(x.optString(i));}
 void save(){save("手动修改");}
 void save(String source){Analysis.track(this,source);
  JSONArray h=new JSONArray();g.heads.forEach((k,v)->h.put(k).put(v));
  JSONArray all=new JSONArray().put(h).put(new JSONArray(g.custom));
  for(Row r:g.rows){JSONArray x=new JSONArray().put(r.order).put(new JSONArray(r.dirty)).put(new JSONArray(r.groups));for(String k:g.heads.keySet())x.put(r.v(k));x.put(r.uid);all.put(x);}
  a.p.edit().putString("goods12",all.toString()).apply();a.render();
 }
 void go(int t){tab=t;a.render();a.sc.scrollTo(0,0);}
 void btn(String s,Runnable action){a.button(s,false,v->action.run());}
 LinearLayout bar(){LinearLayout l=new LinearLayout(a);a.box.addView(l);return l;}
 LinearLayout form(){LinearLayout l=new LinearLayout(a);l.setOrientation(1);l.setPadding(a.dp(20),0,a.dp(20),0);return l;}
 EditText field(LinearLayout l,String hint,String s){TextView t=new TextView(a);t.setText(hint);l.addView(t);EditText e=new EditText(a);e.setSingleLine();e.setText(s);l.addView(e);return e;}
 String val(EditText e){return e.getText().toString().trim();}
 AlertDialog dialog(String label,LinearLayout l,String ok){ScrollView sc=new ScrollView(a);sc.addView(l);AlertDialog dlg=new AlertDialog.Builder(a).setTitle(label).setView(sc).setPositiveButton(ok,null).setNegativeButton("取消",null).show();if(a.profit!=null&&a.p.getBoolean("private143",false)){a.profit.dialogs.add(dlg);dlg.setOnDismissListener(x->a.profit.dialogs.remove(dlg));}return dlg;}
 String signature(View v){
  if(v instanceof EditText)return "T"+((EditText)v).getText()+"\u0001";
  if(v instanceof CheckBox)return "C"+((CheckBox)v).isChecked();
  if(v instanceof Spinner)return "S"+((Spinner)v).getSelectedItemPosition();
  StringBuilder b=new StringBuilder();if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)b.append(signature(g.getChildAt(i)));}return b.toString();
 }
 void guard(AlertDialog d,LinearLayout l){
  String initial=signature(l);d.setCanceledOnTouchOutside(false);
  Runnable exit=()->{if(initial.equals(signature(l))){d.dismiss();return;}
   new AlertDialog.Builder(a).setMessage("有尚未保存的修改，是否保存？").setPositiveButton("保存",(x,i)->d.getButton(-1).performClick()).setNegativeButton("放弃修改",(x,i)->d.dismiss()).setNeutralButton("继续编辑",null).show();};
  d.getButton(-2).setOnClickListener(v->exit.run());d.setOnKeyListener((x,k,e)->{if(k!=KeyEvent.KEYCODE_BACK)return false;if(e.getAction()==KeyEvent.ACTION_UP)exit.run();return true;});
 }
 void choose(String title,String[] opts,java.util.function.IntConsumer fn){new AlertDialog.Builder(a).setTitle(title).setItems(opts,(d,i)->fn.accept(i)).show();}
 void show(){
  a.line("SHOP CHECK    /    0.12.3",13,green);
  if(tab>0)a.line("‹  我的",16,green).setOnClickListener(v->go(0));
  a.line(new String[]{"我的","我要查的店铺","我的商品","测试用例 · 只读"}[tab],26,ink).setTypeface(null,1);
  if(tab==0){
   btn("我要查的店铺     "+Main.shops.size()+" 家    ›",()->go(1));
   btn("我的商品     "+g.rows.size()+" 件    ›",()->go(2));
   btn("匹配规则设置    ›",()->a.tasks.global());
   btn("数据管理与查询速度",()->Flow.settings(a));btn("任务记录与续查",()->Flow.history(a));btn("价格历史与缓存",()->Flow.prices(a));btn("已记住的同款",()->Review.manage(a));btn("备份与恢复",()->Vault.menu(a));btn("测试用例     9 件    ›",()->go(3));return;
  }
  if(tab==1){
   a.button("＋ 新增店铺",true,v->store(null));
   for(String[] s:Main.shops){btn(s[0],()->store(s));a.line("搜索  "+s[1]+"   ·   核对  "+Main.check(s),14,ink);}
   return;
  }
  if(tab==3){
   try{for(String[] r:Batch.parse(a.read(a.getAssets().open("rules.csv")))){
    a.line(r[1],17,green);a.line(r[0]+"\n"+r[5]+" / "+r[6]+" / "+r[7]+"\n关键词  "+r[2]+"\n规格  "+r[3],14,ink);
   }}catch(Exception e){a.msg("用例读取失败");}return;
  }
  if(!locked)products();
 }
 void store(String[] old){
  LinearLayout l=form();
  EditText name=field(l,"店铺全名 *",old==null?"":old[0]);
  EditText query=field(l,"搜索词 · 留空自动生成",old==null||old[1].equals(Core.base(old[0]))?"":old[1]);
  EditText check=field(l,"核对词 · 留空自动生成",old==null||Main.check(old).equals(Core.checkWord(old[0]))?"":Main.check(old));
  AlertDialog d=dialog(old==null?"新增店铺":"编辑店铺",l,"保存");guard(d,l);
  d.getButton(-1).setOnClickListener(v->{
   String n=val(name),s=val(query),c=val(check);
   if(s.isEmpty())s=Core.base(n);if(c.isEmpty())c=Core.checkWord(n);
   if(Core.norm(n).isEmpty()||Core.norm(s).isEmpty()||Core.norm(c).isEmpty()||(n+s+c).matches("(?s).*[\\r\\n\\ue001].*")){name.setError("请检查店名和关键词");return;}
   for(String[] t:Main.shops)if(t!=old&&Core.brand(t[0]).equals(Core.brand(n))){name.setError("店铺已存在");return;}
   update(old,new String[]{n,s,c});d.dismiss();
  });
  if(old!=null){Button b=new Button(a);b.setText("删除店铺");l.addView(b);b.setOnClickListener(v->new AlertDialog.Builder(a).setTitle("删除 "+old[0]+"？").setMessage("同步移除栏目配置及查询清单，保留历史和商品库。").setPositiveButton("删除",(x,i)->{update(old,null);d.dismiss();}).setNegativeButton("取消",null).show());}
 }
 void update(String[] old,String[] now){
  if(old!=null&&(now==null||!old[0].equals(now[0]))){
   SharedPreferences.Editor ux=a.p.edit();
   for(String prefix:new String[]{"uxMode:","uxOrder:","uxOn:","uxPin:"}){
    String key=prefix+old[0];if(!a.p.contains(key))continue;
    if(now!=null){if(prefix.equals("uxOn:")||prefix.equals("uxPin:"))ux.putBoolean(prefix+now[0],a.p.getBoolean(key,false));else ux.putInt(prefix+now[0],a.p.getInt(key,0));}
    ux.remove(key);
   }ux.apply();
  }
  SharedPreferences.Editor e=a.p.edit();
  if(old!=null&&(now==null||!old[0].equals(now[0])))for(String prefix:new String[]{"cols:","catalog:","cols:upc:","cols:named:"}){
   String key=prefix+old[0];if(now!=null&&a.p.contains(key))e.putString(prefix+now[0],a.p.getString(key,"[]"));e.remove(key);
  }
  if(old!=null&&(now==null||!old[0].equals(now[0])))for(String prefix:new String[]{"specific:","sections:"}){
   if(now!=null)e.putBoolean(prefix+now[0],a.p.getBoolean(prefix+old[0],true));e.remove(prefix+old[0]);
  }
  if(now==null)Main.shops.remove(old);else if(old==null)Main.shops.add(now);else Main.shops.set(Main.shops.indexOf(old),now);
  if(!Main.shops.isEmpty())Main.shop=Main.shops.get(0);
  e.putString("stores",Main.storeText()).apply();a.render();
 }
 String[] groups(){
  Set<String> all=new LinkedHashSet<>();all.add("");for(Row r:g.rows)all.add(r.brand());all.addAll(g.custom);return all.toArray(new String[0]);
 }
 void filter(){
  LinearLayout l=form();EditText t=field(l,"商品名 / UPC / 店内码",q),min=field(l,"最低价",lo),max=field(l,"最高价",hi);
  String[] keys=groups(),labels=keys.clone();labels[0]="全部分组";
  Spinner sp=new Spinner(a),in=new Spinner(a);l.addView(sp);l.addView(in);
  sp.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,labels));sp.setSelection(Math.max(0,Arrays.asList(keys).indexOf(group)));
  in.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,new String[]{"全部在售状态","在售","未在售"}));in.setSelection(sale);
  AlertDialog d=dialog("搜索与筛选",l,"应用");
  d.getButton(-1).setOnClickListener(v->{
   for(EditText e:new EditText[]{min,max})if(!val(e).isEmpty()&&Catalog.price(val(e)).isEmpty()){e.setError("请输入有效价格");return;}
   q=val(t);lo=val(min);hi=val(max);sale=in.getSelectedItemPosition();group=keys[sp.getSelectedItemPosition()];page=0;d.dismiss();go(2);
  });
 }

 void products(){
  visible.clear();
  for(Row r:g.rows){
   if(!r.in(group)||!(r.v(NAME)+" "+r.v(UPC)+" "+r.v(CODE)).toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT)))continue;
   if(sale!=0&&!r.v(SALE).equals(sale==1?"是":"否"))continue;
   double x=r.number(PRICE);
   if(!lo.isEmpty()&&x<Double.parseDouble(lo)||!hi.isEmpty()&&(x<0||x>Double.parseDouble(hi)))continue;
   visible.add(r);
  }
  if(sort==0)visible.sort(Comparator.comparingInt(r->r.order));
  if(sort>=2)visible.sort((x,y)->{
   if(sort>=6)return (sort==6?1:-1)*java.text.Collator.getInstance(Locale.CHINA).compare(x.v(NAME),y.v(NAME));
   String k=sort<4?PRICE:INDEX;double i=x.number(k),j=y.number(k);
   if(i<0||j<0)return Double.compare(j,i);return (sort%2==0?1:-1)*Double.compare(i,j);
  });
  LinearLayout l=bar();a.control(l,"导入 Excel",true,()->new AlertDialog.Builder(a).setTitle("确认导入 Excel？").setMessage("选择文件后可以预览新增和重复数量。").setNegativeButton("取消",null).setPositiveButton("选择文件",(d,i)->a.pick(21)).show());
  a.control(l,"＋ 新增",false,()->edit(null));a.control(l,"导出",false,this::export);
  l=bar();a.control(l,"搜索筛选",false,this::filter);a.control(l,sorts[sort],false,()->choose("排序",sorts,i->{sort=i;page=0;go(2);}));
  a.control(l,"重置",false,()->{q=lo=hi=group="";page=sale=sort=0;go(2);});
  if(!group.isEmpty()||!q.isEmpty()||!lo.isEmpty()||!hi.isEmpty()||sale!=0)a.line(group+" "+q+"  "+lo+" ~ "+hi+"  "+new String[]{"","在售","未在售"}[sale],14,green);
  l=bar();TextView master=a.tasks.master(l,0,visible.size(),v->{if(v)selected.addAll(visible);else selected.removeAll(visible);a.render();});a.control(l,"分组",false,this::assign);
  a.button("添加到…",true,v->a.tasks.assign());
  TextView count=a.line("",14,green);
  Runnable tally=()->{a.tasks.mark(master,(int)visible.stream().filter(selected::contains).count(),visible.size());count.setText("显示 "+visible.size()+" / "+g.rows.size()+" 件    已选 "+selected.size()+" 件");};tally.run();
  if(sort==1)a.line("长按商品名拖动到目标行，或点商品修改排序位置。",13,ink);
  int last=Math.max(0,(visible.size()-1)/40);page=Math.min(last,page);
  if(last>0){l=bar();a.control(l,"上一页",false,()->{page=Math.max(0,page-1);go(2);});a.control(l,(page+1)+" / "+(last+1),true,()->{});a.control(l,"下一页",false,()->{page=Math.min(last,page+1);go(2);});}
  if(g.rows.isEmpty())a.line("导入 .xlsx 或手动新增。测试用例独立保存。",15,ink);
  for(Row r:visible.subList(page*40,Math.min(visible.size(),page*40+40))){
   LinearLayout row=bar();row.setGravity(16);CheckBox c=new CheckBox(a);row.addView(c);c.setChecked(selected.contains(r));
   c.setOnCheckedChangeListener((v,b)->{if(b)selected.add(r);else selected.remove(r);tally.run();});
   TextView name=new TextView(a);name.setText(r.v(NAME));name.setTextSize(15);name.setTextColor(ink);name.setPadding(0,a.dp(12),a.dp(8),a.dp(12));row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
   TextView price=new TextView(a);price.setTextColor(green);price.setText(r.v(PRICE).isEmpty()?"未设置":"¥"+r.v(PRICE).replaceAll("[￥¥]",""));row.addView(price);
   row.setOnClickListener(v->edit(r));
   if(sort==1){
    row.setOnLongClickListener(v->v.startDragAndDrop(ClipData.newPlainText("",""),new View.DragShadowBuilder(v),r,0));
    row.setOnDragListener((v,e)->{if(!(e.getLocalState() instanceof Row))return false;
     v.setBackgroundColor(e.getAction()==DragEvent.ACTION_DRAG_ENTERED?0xffc6e9dd:0);
     if(e.getAction()==DragEvent.ACTION_DROP){Row src=(Row)e.getLocalState();int i=g.rows.indexOf(r);g.rows.remove(src);g.rows.add(i,src);v.post(this::save);}return true;});
   }
  }
 }
 void assign(){
  LinearLayout l=form();EditText t=field(l,"新建分组，或填写已有分组名","");
  Spinner sp=new Spinner(a);l.addView(sp);List<String> opts=new ArrayList<>(g.custom);opts.add(0,"选择自定义分组");sp.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,opts));
  CheckBox remove=new CheckBox(a);remove.setText("将勾选商品移出此组");l.addView(remove);
  AlertDialog d=dialog("分组 · 已选 "+selected.size()+" 件",l,"确定");
  d.getButton(-1).setOnClickListener(v->{
   String n=val(t);if(n.isEmpty()&&sp.getSelectedItemPosition()>0)n=opts.get(sp.getSelectedItemPosition());
   if(n.isEmpty()){t.setError("请填写或选择分组");return;}
   if(!remove.isChecked())g.custom.add(n);
   for(Row r:selected)if(remove.isChecked())r.groups.remove(n);else r.groups.add(n);
   d.dismiss();save();
  });
 }
 void edit(Row old){edit(old,null);} void edit(Row old,Row seed){
  Row r=old==null?(seed==null?new Row():seed):old;LinearLayout l=form();
  Button rule=new Button(a);if(old!=null){rule.setText("查看 / 修改匹配规则");l.addView(rule);}
  Map<String,EditText> fields=new LinkedHashMap<>();
  Set<String> names=new LinkedHashSet<>(Arrays.asList(NAME,PRICE,UPC,CODE,"商品类目",SALE,INDEX));names.addAll(g.heads.keySet());names.removeIf(Profit::sensitive);
  for(String k:names)fields.put(k,field(l,g.heads.getOrDefault(k,k)+(k.equals(NAME)?" *":""),r.v(k)));
  EditText extra=field(l,"自定义分组（用、分隔）",String.join("、",r.groups));
  EditText order=sort==1&&old!=null?field(l,"手动位置（全库）",""+(g.rows.indexOf(r)+1)):null;
  Button del=new Button(a);if(old!=null){del.setText("删除商品");l.addView(del);}
  AlertDialog d=dialog(old==null?"新增商品":"编辑商品 · "+r.brand(),l,"保存");guard(d,l);
  rule.setOnClickListener(v->a.tasks.configure(r,0));
  del.setOnClickListener(v->new AlertDialog.Builder(a).setTitle("删除 "+r.v(NAME)+"？").setMessage("同步移出以下清单，历史查询记录保留。\n"+String.join("\n",a.tasks.links(r,false))).setPositiveButton("删除",(x,i)->{a.tasks.links(r,true);g.rows.remove(r);selected.remove(r);save();d.dismiss();}).setNegativeButton("取消",null).show());
  d.getButton(-1).setOnClickListener(v->{
   String code=val(fields.get(UPC)),price=val(fields.get(PRICE));
   if(val(fields.get(NAME)).isEmpty()){fields.get(NAME).setError("必填");return;}
   if(!price.isEmpty()&&Catalog.price(price).isEmpty()){fields.get(PRICE).setError("请填写非负价格");return;}
   for(Row other:g.rows)if(other!=r&&!code.isEmpty()&&code.equals(other.v(UPC))){fields.get(UPC).setError("UPC 已存在");return;}
   if(order!=null){try{int i=Integer.parseInt(val(order));if(i<1||i>g.rows.size())throw new Exception();g.rows.remove(r);g.rows.add(i-1,r);}catch(Exception e){order.setError("位置超出范围");return;}}
   if(old==null){r.order=g.rows.stream().mapToInt(x->x.order).max().orElse(0)+1;g.rows.add(r);}
   g.defaults();fields.forEach((k,e)->{if(!r.v(k).equals(val(e))){r.put(k,val(e));r.dirty.add(k);}});
   r.groups.clear();for(String s:val(extra).split("、"))if(!s.trim().isEmpty())r.groups.add(s.trim());g.custom.addAll(r.groups);
   d.dismiss();save();
  });
 }

 void export(){
  choose("导出范围",new String[]{"全部商品","指定分组","当前筛选结果","勾选商品"},i->{
   if(i==1){String[] keys=groups();keys[0]="全部";choose("选择分组",keys,j->{List<Row> list=new ArrayList<>();for(Row r:g.rows)if(j==0||r.in(keys[j]))list.add(r);send(list);});return;}
   List<Row> list=new ArrayList<>(i==2?visible:g.rows);if(i==3)list.removeIf(r->!selected.contains(r));send(list);
  });
 }
 void send(List<Row> list){
  if(list.isEmpty()){a.msg("没有商品");return;}out=list;
  a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet").putExtra(Intent.EXTRA_TITLE,"我的商品.xlsx"),22);
 }
 void result(int code,Uri uri)throws Exception{
  tab=2;
  if(code==22){if(out==null)throw new IOException("请重新选择导出范围");Goods clean=new Goods();clean.heads.putAll(g.heads);clean.heads.keySet().removeIf(Profit::sensitive);clean.excel(a.getContentResolver().openOutputStream(uri,"wt"),out);a.msg("导出 "+out.size()+" 件");return;}
  Goods input=Goods.read(a.getContentResolver().openInputStream(uri));
  Set<String> seen=new HashSet<>();for(Row r:g.rows)seen.add(r.v(UPC));
  int dup=0;for(Row r:input.rows)if(!r.v(UPC).isEmpty()&&!seen.add(r.v(UPC)))dup++;
  int[] how={1};AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle("新增 "+(input.rows.size()-dup)+" 件 · 重复 "+dup+" 件");
  if(dup>0)b.setSingleChoiceItems(new String[]{"覆盖导入表包含的字段","保留手动修改的字段","跳过重复商品"},1,(d,i)->how[0]=i);
  else b.setMessage("按名称开头的 [分组] 归类，无 UPC 的行按新增处理。");
  b.setNegativeButton("取消",null).setPositiveButton("确认导入",(d,i)->{
   String field=Profit.costColumn(input);Goods plain=new Goods();plain.heads.putAll(input.heads);plain.heads.keySet().removeIf(Profit::sensitive);plain.rows.addAll(input.rows);
   g.merge(plain,how[0]);g.heads.putIfAbsent(PRICE,PRICE);page=sale=sort=0;q=lo=hi=group="";save("Excel 导入");a.sc.scrollTo(0,0);a.msg("商品库共 "+g.rows.size()+" 件");if(field!=null)a.profit.guard(()->a.profit.imports(input));
  }).show();
 }
}


