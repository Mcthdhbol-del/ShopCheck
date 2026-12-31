package local.shopcheck;
import android.app.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.*;
import java.util.*;
import java.io.*;
import org.json.*;
import static local.shopcheck.Goods.*;

class MineUi extends Mine{
 static final int G=0xff116455,I=0xff142321,S=0xff596b66,W=-1,L=0xffdaf3e9,O=0xffad6100,R=0xffc43332;
 LinearLayout root;String tq="";
 MineUi(Main m){super(m);}

 String versionLabel(){try{return a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName;}catch(Exception e){return "";}}
 int d(int n){return a.dp(n);}
 GradientDrawable bg(int color,int radius){GradientDrawable gd=new GradientDrawable();gd.setColor(color);gd.setCornerRadius(d(radius));return gd;}
 void pad(View v,int x,int y){v.setPadding(d(x),d(y),d(x),d(y));}
 LinearLayout layout(LinearLayout l,int dir){LinearLayout x=new LinearLayout(a);x.setOrientation(dir);x.setGravity(Gravity.CENTER_VERTICAL);l.addView(x,-1,-2);return x;}
 LinearLayout row(LinearLayout l){return layout(l,0);}
 LinearLayout card(LinearLayout l){LinearLayout x=layout(l,1);GradientDrawable gd=bg(W,15);gd.setStroke(1,0xffd2e4dc);x.setBackground(gd);pad(x,12,10);((LinearLayout.LayoutParams)x.getLayoutParams()).setMargins(0,d(6),0,d(6));return x;}
 void flex(View v){v.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));}
 TextView txt(LinearLayout l,String s,int size,int color){TextView v=new TextView(a);v.setText(s);v.setTextColor(color);v.setTextSize(size);v.setTypeface(Typeface.create("sans-serif",size>=16?1:0));pad(v,0,3);l.addView(v,-2,-2);return v;}
 TextView left(LinearLayout l,String s,int size,int color){TextView v=txt(l,s,size,color);flex(v);return v;}
 TextView tap(LinearLayout l,String s,int c,Runnable r){TextView v=txt(l,s,14,c);v.setMinHeight(d(40));v.setGravity(17);v.setOnClickListener(w->r.run());return v;}
 TextView btn(LinearLayout l,String s,boolean main,Runnable r){TextView v=tap(l,s,main?W:G,r);v.setBackground(bg(main?G:L,12));v.setTypeface(null,1);v.setMinHeight(d(46));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(d(3),d(4),d(3),d(4));l.updateViewLayout(v,lp);return v;}
 void div(LinearLayout l){View v=new View(a);v.setBackgroundColor(0xffe1ebe6);l.addView(v,-1,1);}
 void header(String title){LinearLayout l=row(root);tap(l,"‹  ",I,()->go(0)).setTextSize(28);left(l,title,22,I);}
 void bottom(AlertDialog d){Window w=d.getWindow();if(w!=null){w.setGravity(Gravity.BOTTOM);w.setLayout(-1,-2);w.setBackgroundDrawable(bg(W,22));}}
 AlertDialog sheet(String title,LinearLayout form,String ok){
  ScrollView sc=new ScrollView(a);sc.addView(form);
  AlertDialog dlg=new AlertDialog.Builder(a).setTitle(title).setView(sc).setPositiveButton(ok,null).setNegativeButton("取消",null).show();
  bottom(dlg);
  if(a.profit!=null&&a.p.getBoolean("private143",false)){a.profit.dialogs.add(dlg);dlg.setOnDismissListener(x->a.profit.dialogs.remove(dlg));}
  return dlg;
 }
 void toggle(LinearLayout l,boolean on,java.util.function.Consumer<Boolean> fn){Switch sw=new Switch(a);sw.setChecked(on);sw.setThumbTintList(android.content.res.ColorStateList.valueOf(W));sw.setTrackTintList(android.content.res.ColorStateList.valueOf(on?G:0xffb6c0bd));sw.setMinHeight(d(42));l.addView(sw);sw.setOnCheckedChangeListener((v,b)->{sw.setTrackTintList(android.content.res.ColorStateList.valueOf(b?G:0xffb6c0bd));fn.accept(b);});}
 void alert(String title,String msg){new AlertDialog.Builder(a).setTitle(title).setMessage(msg).setPositiveButton("知道了",null).show();}
 String priceTag(Row r){String raw=r.v(PRICE);return raw.isEmpty()?"未设置":"¥"+raw.replaceAll("[￥¥]","");}
 String shortTime(long id){String s=Flow.time(id).replace("T"," ");if(s.length()<16)return s;if(s.startsWith(java.time.LocalDate.now().toString()))return "今天 "+s.substring(11,16);return s.substring(5,16);}
 String fullTime(long id){String s=Flow.time(id).replace("T"," ");return s.length()<16?s:s.substring(0,16);}
 EditText searchBox(String hint,String initial,java.util.function.Consumer<String> fn){
  EditText e=new EditText(a);e.setSingleLine();e.setHint(hint);e.setTextSize(15);e.setTextColor(I);e.setText(initial);e.setSelection(initial.length());e.setBackground(bg(W,14));e.setPadding(d(14),d(10),d(14),d(10));root.addView(e,-1,-2);
  LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)e.getLayoutParams();lp.setMargins(0,d(4),0,d(4));e.setLayoutParams(lp);
  e.addTextChangedListener(new TextWatcher(){Runnable pending;public void beforeTextChanged(CharSequence s,int b,int c,int dd){}public void onTextChanged(CharSequence s,int b,int c,int dd){}public void afterTextChanged(Editable x){if(pending!=null)e.removeCallbacks(pending);pending=()->{if(e.isAttachedToWindow())fn.accept(e.getText().toString().trim());};e.postDelayed(pending,220);}});
  return e;
 }
 void sheetAdd(LinearLayout l){
  if(!l.isAttachedToWindow())return;
 }
 void confirm(String s,Runnable yes){new AlertDialog.Builder(a).setMessage(s).setPositiveButton("确认",(x,i)->yes.run()).setNegativeButton("取消",null).show();}

 // ======================= show =======================
 void show(){
  root=a.box;
  if(tab==0)homeUi();
  else if(tab==1)shopsUi();
  else if(tab==2){if(locked)txt(root,"商品库不可读，请检查数据或从备份恢复",15,R);else productsUi();}
  else if(tab==3)testsUi();
  else if(tab==4)rulesUi();
  else if(tab==5)dataUi();
  else if(tab==6)tasksUi();
  else if(tab==7)pricesUi();
  else if(tab==8)matchesUi();
  else if(tab==9)backupUi();
  else homeUi();
 }

 // ======================= home =======================
 List<String> listIds(){List<String> out=new ArrayList<>();for(String k:a.p.getAll().keySet())if(k.startsWith("list:")&&k.substring(5).matches("[0-9]+"))out.add(k.substring(5));Collections.sort(out,new Comparator<String>(){public int compare(String x,String y){return Long.compare(Long.parseLong(y),Long.parseLong(x));}});return out;}
 String latestList(){List<String> ids=listIds();return ids.isEmpty()?null:ids.get(0);}
 int pairCount(){int n=0;for(String k:a.p.getAll().keySet())if(k.startsWith("pair:"))n++;return n;}
 int rulesCount(){try{return Batch.parse(a.read(a.getAssets().open("rules.csv"))).size();}catch(Exception e){return 0;}}
 int shopsWith(Row r){int n=0;for(String[] s:Main.shops){if(a.tasks.items(false,s[0]).containsKey(r.uid)||a.tasks.items(true,s[0]).containsKey(r.uid))n++;}return n;}

 void homeUi(){
  LinearLayout h=row(root);left(h,"我的",24,I);tap(h,"⚙",I,()->go(5)).setTextSize(26);
  txt(root,"门店核对 · v"+versionLabel(),12,S);
  int shops=Main.shops.size(),prods=g.rows.size();int complete=0,pending=0;
  for(Row r:g.rows){if(a.tasks.reason(r,false).isEmpty())complete++;else pending++;}
  Set<String> labels=new HashSet<>();for(String k:a.p.getAll().keySet())if(k.startsWith("r:")){String[] rr=a.record(k);if(rr.length>0&&!rr[0].isEmpty())labels.add(rr[0]);}
  final int okCount=complete,badCount=pending;
  LinearLayout hero=card(root);hero.setBackground(bg(G,16));pad(hero,14,12);
  txt(hero,"使用概况",17,W);
  LinearLayout stats=row(hero);
  String[] nums={""+shops,""+prods,""+labels.size()};String[] labs={"查询店铺","我的商品","查询记录"};
  for(int j=0;j<3;j++){final int z=j;LinearLayout col=layout(stats,1);flex(col);col.setGravity(17);txt(col,nums[z],24,W);txt(col,labs[z],12,W);col.setOnClickListener(v->{if(z==0)inspectShops();else if(z==1)inspectGoods(okCount,badCount);else inspectRecords();});}
  String latest=latestList();String lt;
  if(latest!=null){int n=ListRun.rows(a.p,latest).size();String st=a.p.getString("state13:"+latest,"历史批次");lt="最近查询："+shortTime(Long.parseLong(latest))+" · "+n+" 件 · "+st;}
  else lt="暂无查询记录";
  TextView note=txt(hero,lt,12,W);note.setMaxLines(1);note.setEllipsize(TextUtils.TruncateAt.END);

  StringBuilder nm=new StringBuilder();for(String[] s:Main.shops){if(nm.length()>0)nm.append("、");nm.append(Core.brand(s[0]));}
  LinearLayout c1=card(root);c1.setPadding(d(14),d(10),d(14),d(10));
  LinearLayout h1=row(c1);left(h1,"我要查的店铺",16,I);TextView plus=tap(h1,"＋  ›",G,()->store(null));plus.setTextSize(14);plus.setMinHeight(d(34));
  LinearLayout l1=row(c1);txt(l1,shops+" 家",24,G);TextView s1=txt(l1,"   "+(nm.length()==0?"暂无店铺":nm.toString()),13,S);s1.setMaxLines(1);s1.setEllipsize(TextUtils.TruncateAt.END);flex(s1);
  c1.setOnClickListener(v->go(1));

  LinearLayout c2=card(root);c2.setPadding(d(14),d(10),d(14),d(10));
  LinearLayout h2=row(c2);left(h2,"我的商品",16,I);TextView imp=tap(h2,"导入  ›",G,()->a.pick(21));imp.setTextSize(14);imp.setMinHeight(d(34));
  LinearLayout l2=row(c2);txt(l2,prods+" 件",24,G);TextView s2=txt(l2,"   规则完整 "+complete+" · 待审核 "+pending,13,S);s2.setMaxLines(1);s2.setEllipsize(TextUtils.TruncateAt.END);flex(s2);
  c2.setOnClickListener(v->go(2));

  txt(root,"规则与数据",13,S);
  LinearLayout gc=card(root);
  menuRow(gc,"匹配规则设置","品牌、系列、品类必填条件",null,()->go(4));
  menuRow(gc,"数据管理与查询速度","查询速度、缓存有效期、清理缓存",null,()->go(5));
  menuRow(gc,"任务记录与续查","继续未完成任务、查看历史记录",Flow.ids(a).size()+" 条",()->go(6));
  menuRow(gc,"价格历史与缓存","历史价格走势、价格明细",null,()->go(7));
  menuRow(gc,"已记住的同款","人工确认过的匹配关系",pairCount()==0?null:pairCount()+" 组",()->go(8));
  txt(root,"系统",13,S);
  LinearLayout sc=card(root);
  menuRow(sc,"备份与恢复","导出或恢复本机数据",null,()->go(9));
  menuRow(sc,"测试用例 · 只读","内置词库样例，仅供查看",rulesCount()+" 件",()->go(3));
 }
 void menuRow(LinearLayout l,String title,String sub,String badge,Runnable r){
  if(l.getChildCount()>0)div(l);
  LinearLayout x=row(l);pad(x,0,4);
  LinearLayout mid=layout(x,1);flex(mid);txt(mid,title,15,I);txt(mid,sub,12,S);
  if(badge!=null)txt(x,badge,12,S);
  TextView ar=tap(x,"›",S,r);ar.setTextSize(18);
  x.setOnClickListener(v->r.run());
 }
 void inspectShops(){
  StringBuilder b=new StringBuilder();
  for(String[] s:Main.shops)b.append(s[0]).append("\n搜索 ").append(s[1]).append("\n核对 ").append(Main.check(s)).append("\n\n");
  alert("查询店铺",b.length()==0?"暂无店铺":b.toString().trim());
 }
 void inspectGoods(int complete,int pending){
  alert("我的商品","商品总数 "+g.rows.size()+" 件\n规则完整 "+complete+" 件\n待审核 "+pending+" 件");
 }
 void inspectRecords(){
  List<String> ids=listIds();if(ids.isEmpty()){alert("查询记录","暂无查询记录");return;}
  StringBuilder b=new StringBuilder();for(int i=0;i<ids.size()&&i<5;i++){String id=ids.get(i);b.append(shortTime(Long.parseLong(id))).append(" · ").append(ListRun.rows(a.p,id).size()).append(" 件 · ").append(a.p.getString("state13:"+id,"历史批次")).append("\n");}
  alert("查询记录",b.toString().trim());
 }

 // ======================= shops (tab 1) =======================
 void shopsUi(){
  header("我要查的店铺");
  LinearLayout top=row(root);left(top,"共 "+Main.shops.size()+" 家店铺",13,S);tap(top,"＋ 新增店铺",G,()->store(null)).setBackground(bg(L,12));
  for(final String[] s:Main.shops){
   LinearLayout c=card(root);
   LinearLayout h=row(c);left(h,s[0],16,I);tap(h,"⋯",G,()->shopMenu(s)).setTextSize(20);
   txt(c,"搜索  "+s[1],13,S);
   txt(c,"核对  "+Main.check(s),13,S);
   c.setOnClickListener(v->store(s));
  }
  if(Main.shops.isEmpty()){txt(root,"暂无店铺",15,S);btn(row(root),"＋ 新增店铺",true,()->store(null));}
 }
 void shopMenu(final String[] s){
  final String[] ops={"编辑店铺","删除店铺"};
  new AlertDialog.Builder(a).setTitle(s[0]).setItems(ops,(d,i)->{
   if(i==0)store(s);
   else new AlertDialog.Builder(a).setTitle("删除 "+s[0]+"？").setMessage("同步移除栏目配置及查询清单，保留历史和商品库。").setPositiveButton("删除",(x,j)->update(s,null)).setNegativeButton("取消",null).show();
  }).show();
 }

 // ======================= products (tab 2) =======================
 void computeVisible(){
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
 }

 void productsUi(){
  LinearLayout top=row(root);
  tap(top,"‹  ",I,()->go(0)).setTextSize(28);
  left(top,"我的商品",21,I);
  txt(top,g.rows.size()+" 件",13,S);
  LinearLayout ops=row(root);
  btn(ops,"＋ 新增",true,()->edit(null));
  btn(ops,"导入",false,()->a.pick(21));
  btn(ops,"导出",false,this::exportSheet);
  final LinearLayout body=new LinearLayout(a);body.setOrientation(1);
  final CheckBox[] masterRef={null};final TextView[] countRef={null};final TextView[] footRef={null};
  searchBox("搜索商品名 / UPC / 店内码",q,s->{q=s;page=0;drawProducts(body,masterRef[0],countRef[0],footRef[0]);});
  LinearLayout bar=row(root);
  int fc=(group.isEmpty()?0:1)+(sale==0?0:1)+((lo.isEmpty()&&hi.isEmpty())?0:1);
  TextView gchip=tap(bar,"分组："+(group.isEmpty()?"全部":group)+"  ﹀",I,this::filterSheet);gchip.setTextSize(13);gchip.setBackground(bg(L,10));flex(gchip);
  TextView schip=tap(bar,"排序："+sorts[sort]+"  ﹀",I,()->choose("排序",sorts,i->{sort=i;page=0;go(2);}));schip.setTextSize(13);schip.setBackground(bg(L,10));flex(schip);
  TextView fchip=tap(bar,"筛选"+(fc==0?"":" "+fc)+" ⚙",G,this::filterSheet);fchip.setTextSize(13);fchip.setBackground(bg(L,10));flex(fchip);
  LinearLayout cr=row(root);
  final CheckBox master=new CheckBox(a);cr.addView(master);masterRef[0]=master;
  final TextView count=txt(cr,"",13,S);countRef[0]=count;
  root.addView(body,-1,-2);
  computeVisible();
  int last=Math.max(0,(visible.size()-1)/40);page=Math.min(last,page);
  if(last>0){LinearLayout pg=row(root);btn(pg,"上一页",false,()->{page=Math.max(0,page-1);go(2);});TextView ind=txt(pg,(page+1)+" / "+(last+1),13,S);ind.setGravity(17);flex(ind);ind.setGravity(17);btn(pg,"下一页",false,()->{page=Math.min(last,page+1);go(2);});}
  LinearLayout foot=row(a.upc.foot);pad(a.upc.foot,12,4);a.upc.foot.setVisibility(0);
  final TextView fcount=txt(foot,"已选 "+selected.size()+" 件",14,I);flex(fcount);footRef[0]=fcount;
  btn(foot,"添加到…",true,this::addToSheet);
  drawProducts(body,master,count,fcount);
 }
 void drawProducts(LinearLayout body,CheckBox master,TextView count,TextView foot){
  computeVisible();
  body.removeAllViews();
  if(visible.isEmpty()){
   txt(body,g.rows.isEmpty()?"暂无商品，点「导入」导入 .xlsx 或「＋ 新增」":"暂无符合条件的商品",15,S);
  }else{
   int last=Math.max(0,(visible.size()-1)/40);page=Math.min(last,page);
   List<Row> show=visible.subList(page*40,Math.min(visible.size(),page*40+40));
   for(final Row r:show){
    final LinearLayout c=card(body);
    LinearLayout r1=row(c);
    CheckBox cb=new CheckBox(a);r1.addView(cb);cb.setChecked(selected.contains(r));
    cb.setOnCheckedChangeListener((v,b)->{if(b)selected.add(r);else selected.remove(r);drawProducts(body,master,count,foot);});
    TextView nm=left(r1,r.v(NAME),15,I);nm.setMaxLines(2);nm.setEllipsize(TextUtils.TruncateAt.END);
    txt(r1,priceTag(r),16,G);
    txt(c,(r.v(UPC).isEmpty()?"无 UPC":r.v(UPC))+(r.v(CODE).isEmpty()?"":" · 店内码 "+r.v(CODE)),12,S);
    String err=a.tasks.reason(r,false);
    txt(c,(err.isEmpty()?"规则完整":"规则待审核")+" · 已加入 "+shopsWith(r)+" 家店",12,err.isEmpty()?S:O);
    c.setOnClickListener(v->editSheet(r));
    if(sort==1){
     c.setOnLongClickListener(v->v.startDragAndDrop(ClipData.newPlainText("",""),new View.DragShadowBuilder(v),r,0));
     c.setOnDragListener((v,e)->{if(!(e.getLocalState() instanceof Row))return false;v.setBackgroundColor(e.getAction()==DragEvent.ACTION_DRAG_ENTERED?0xffc6e9dd:0);if(e.getAction()==DragEvent.ACTION_DROP){Row src=(Row)e.getLocalState();int i=g.rows.indexOf(r);g.rows.remove(src);g.rows.add(i,src);v.post(this::save);}return true;});
    }
   }
  }
  if(master!=null){boolean all=!visible.isEmpty()&&selected.containsAll(visible);master.setOnCheckedChangeListener(null);master.setChecked(all);master.setOnCheckedChangeListener((v,b)->{if(b)selected.addAll(visible);else selected.removeAll(visible);drawProducts(body,master,count,foot);});}
  if(count!=null)count.setText("显示 "+visible.size()+" / "+g.rows.size()+" 件    已选 "+selected.size()+" 件");
  if(foot!=null)foot.setText("已选 "+selected.size()+" 件");
 }

 int countWith(String gr,int sl,String l,String h){
  int n=0;for(Row r:g.rows){
   if(!r.in(gr)||!(r.v(NAME)+" "+r.v(UPC)+" "+r.v(CODE)).toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT)))continue;
   if(sl!=0&&!r.v(SALE).equals(sl==1?"是":"否"))continue;
   double x=r.number(PRICE);
   if(!l.isEmpty()&&x<Double.parseDouble(l)||!h.isEmpty()&&(x<0||x>Double.parseDouble(h)))continue;
   n++;
  }return n;
 }

 void filterSheet(){
  final LinearLayout l=form();
  final String[] keys=groups();
  final String[] chosen={group};
  final int[] sl={sale};
  final EditText[] bounds={field(l,"最低价",lo),field(l,"最高价",hi)};
  // create dialog first with placeholder; but form must contain all before.
  txt(l,"",1,S);
  // rebuild form in correct order: title row + group chips + sale chips + price fields
  l.removeAllViews();
  LinearLayout tr=row(l);left(tr,"筛选条件",16,I);tap(tr,"重置条件",G,()->{}).setTextSize(13);
  final TextView reset= (TextView)tr.getChildAt(tr.getChildCount()-1);
  txt(l,"分组",13,S);
  final HorizontalScrollView hs=new HorizontalScrollView(a);final LinearLayout chips=new LinearLayout(a);chips.setOrientation(0);hs.addView(chips);l.addView(hs);
  final List<TextView> gchips=new ArrayList<>();
  for(int i=0;i<keys.length;i++){final String k=keys[i];final String label=k.isEmpty()?"全部":k;TextView v=new TextView(a);v.setText(label);v.setTextSize(13);v.setGravity(17);v.setMinHeight(d(36));pad(v,12,6);v.setOnClickListener(x->{chosen[0]=k;paintChips(chips,keys,chosen[0]);});chips.addView(v);gchips.add(v);}
  paintChips(chips,keys,chosen[0]);
  txt(l,"在售状态",13,S);
  final String[] slLabels={"全部","在售","未在售"};
  final LinearLayout sr=new LinearLayout(a);sr.setOrientation(0);l.addView(sr);
  for(int i=0;i<3;i++){final int val=i;TextView v=new TextView(a);v.setText(slLabels[i]);v.setTextSize(13);v.setGravity(17);v.setMinHeight(d(36));pad(v,12,6);v.setOnClickListener(x->{sl[0]=val;paintSale(sr,sl[0]);});sr.addView(v);}
  paintSale(sr,sl[0]);
  txt(l,"价格区间",13,S);
  final EditText loE=field(l,"最低价",lo),hiE=field(l,"最高价",hi);
  loE.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
  hiE.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
  final AlertDialog[] dref=new AlertDialog[1];
  final Runnable update=new Runnable(){public void run(){
    String lv=val(loE),hv=val(hiE);boolean bad=(!lv.isEmpty()&&Catalog.price(lv).isEmpty())||(!hv.isEmpty()&&Catalog.price(hv).isEmpty());
    int n=bad?0:countWith(chosen[0],sl[0],bad?"":lv,bad?"":hv);
    if(dref[0]!=null)dref[0].getButton(AlertDialog.BUTTON_POSITIVE).setText("查看结果（"+n+"件）");
  }};
  final TextWatcher tw=new TextWatcher(){public void beforeTextChanged(CharSequence s,int b,int c,int dd){}public void onTextChanged(CharSequence s,int b,int c,int dd){}public void afterTextChanged(Editable s){update.run();}};
  loE.addTextChangedListener(tw);hiE.addTextChangedListener(tw);
  reset.setOnClickListener(v->{chosen[0]="";sl[0]=0;loE.setText("");hiE.setText("");paintChips(chips,keys,chosen[0]);paintSale(sr,sl[0]);});
  final Runnable repaint=new Runnable(){public void run(){paintChips(chips,keys,chosen[0]);paintSale(sr,sl[0]);update.run();}};
  // attach final repaint to chips through a wrapper: re-set listeners by re-calling paint after we define helper that doesn't need it? Simpler: listeners already call paint; after reset they paint; update price edits trigger count.
  AlertDialog d=sheet("筛选条件",l,"查看结果");
  dref[0]=d;
  d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   String lv=val(loE),hv=val(hiE);
   if(!lv.isEmpty()&&Catalog.price(lv).isEmpty()){loE.setError("请输入有效价格");return;}
   if(!hv.isEmpty()&&Catalog.price(hv).isEmpty()){hiE.setError("请输入有效价格");return;}
   group=chosen[0];sale=sl[0];lo=Catalog.price(lv);hi=Catalog.price(hv);page=0;d.dismiss();go(2);
  });
  update.run();
 }
 void paintChips(LinearLayout chips,String[] keys,String chosen){
  for(int i=0;i<chips.getChildCount();i++){TextView v=(TextView)chips.getChildAt(i);boolean on=keys[i].equals(chosen);v.setTextColor(on?W:G);v.setBackground(bg(on?G:L,12));}
 }
 void paintSale(LinearLayout sr,int sale){
  for(int i=0;i<sr.getChildCount();i++){TextView v=(TextView)sr.getChildAt(i);boolean on=i==sale;v.setTextColor(on?W:G);v.setBackground(bg(on?G:L,12));}
 }

 void editSheet(final Row old){
  final Row r=old==null?new Row():old;
  final LinearLayout l=form();
  final Map<String,EditText> fields=new LinkedHashMap<>();
  String[] common={NAME,PRICE,UPC,CODE,"商品类目",SALE,INDEX};
  for(String k:common)fields.put(k,field(l,g.heads.getOrDefault(k,k)+(k.equals(NAME)?" *":""),r.v(k)));
  final EditText extra=field(l,"自定义分组（用、分隔）",String.join("、",r.groups));
  final Set<String> more=new LinkedHashSet<>();for(String k:g.heads.keySet())if(!fields.containsKey(k)&&!Profit.sensitive(k))more.add(k);
  final LinearLayout moreBox=new LinearLayout(a);moreBox.setOrientation(1);moreBox.setVisibility(View.GONE);
  for(String k:more)fields.put(k,field(moreBox,g.heads.getOrDefault(k,k),r.v(k)));
  final EditText order=sort==1&&old!=null?field(l,"手动位置（全库）",""+(g.rows.indexOf(r)+1)):null;
  final TextView[] moreToggle={null};
  if(!more.isEmpty()){
   moreToggle[0]=txt(l,"▸ 更多字段（"+more.size()+" 项）",14,G);
  }
  l.addView(moreBox);
  final TextView ruleEntry=txt(l,"查看 / 修改匹配规则   ›",14,G);
  final TextView del=txt(l,"删除商品",15,R);
  final AlertDialog dlg=sheet(old==null?"新增商品":"编辑商品",l,"保存");
  if(moreToggle[0]!=null)moreToggle[0].setOnClickListener(v->{boolean show=moreBox.getVisibility()!=0;moreBox.setVisibility(show?0:8);moreToggle[0].setText((show?"▾":"▸")+" 更多字段（"+more.size()+" 项）");});
  if(old!=null){
   ruleEntry.setOnClickListener(v->{dlg.dismiss();a.tasks.configure(r,0);});
   del.setOnClickListener(v->{dlg.dismiss();new AlertDialog.Builder(a).setTitle("删除 "+r.v(NAME)+"？").setMessage("同步移出以下清单，历史查询记录保留。\n"+String.join("\n",a.tasks.links(r,false))).setPositiveButton("删除",(x,i)->{a.tasks.links(r,true);g.rows.remove(r);selected.remove(r);save();}).setNegativeButton("取消",null).show();});
  }else{ruleEntry.setVisibility(View.GONE);del.setVisibility(View.GONE);}
  dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   String code=val(fields.get(UPC)),price=val(fields.get(PRICE));
   if(val(fields.get(NAME)).isEmpty()){fields.get(NAME).setError("必填");return;}
   if(!price.isEmpty()&&Catalog.price(price).isEmpty()){fields.get(PRICE).setError("请填写非负价格");return;}
   for(Row other:g.rows)if(other!=r&&!code.isEmpty()&&code.equals(other.v(UPC))){fields.get(UPC).setError("UPC 已存在");return;}
   if(order!=null){try{int i=Integer.parseInt(val(order));if(i<1||i>g.rows.size())throw new Exception();g.rows.remove(r);g.rows.add(i-1,r);}catch(Exception e){order.setError("位置超出范围");return;}}
   if(old==null){r.order=g.rows.stream().mapToInt(x->x.order).max().orElse(0)+1;g.rows.add(r);}
   g.defaults();fields.forEach((k,e)->{if(!r.v(k).equals(val(e))){r.put(k,val(e));r.dirty.add(k);}});
   r.groups.clear();for(String s:val(extra).split("、"))if(!s.trim().isEmpty())r.groups.add(s.trim());g.custom.addAll(r.groups);
   dlg.dismiss();save();
  });
 }

 // ======================= export range sheet =======================
 void exportSheet(){
  computeVisible();
  final LinearLayout l=form();
  final String[] opts={"全部商品（"+g.rows.size()+" 件）","当前筛选结果（"+visible.size()+" 件）","勾选商品（"+selected.size()+" 件）","指定分组"};
  final RadioGroup rg=new RadioGroup(a);final RadioButton[] rb=new RadioButton[4];
  for(int i=0;i<4;i++){rb[i]=new RadioButton(a);rb[i].setText(opts[i]);rb[i].setTextSize(15);rg.addView(rb[i]);}
  l.addView(rg);
  final String[] keys=groups();final List<String> glist=new ArrayList<>();for(int i=1;i<keys.length;i++)glist.add(keys[i]);
  final Spinner sp=new Spinner(a);sp.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,glist));
  l.addView(sp);
  rb[0].setChecked(true);
  rb[2].setEnabled(selected.size()>0);rb[2].setAlpha(selected.size()>0?1f:.4f);
  boolean hasGroup=!glist.isEmpty();rb[3].setEnabled(hasGroup);rb[3].setAlpha(hasGroup?1f:.4f);sp.setEnabled(hasGroup);sp.setAlpha(hasGroup?1f:.4f);
  final AlertDialog dlg=sheet("导出商品",l,"导出 Excel");
  dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   List<Row> list=new ArrayList<>();
   if(rb[0].isChecked())list.addAll(g.rows);
   else if(rb[1].isChecked())list.addAll(visible);
   else if(rb[2].isChecked())list.addAll(selected);
   else{String gr=sp.getSelectedItemPosition()>=0?glist.get(sp.getSelectedItemPosition()):"";if(gr.isEmpty()){a.msg("没有商品");return;}for(Row r:g.rows)if(r.in(gr))list.add(r);}
   dlg.dismiss();send(list);
  });
 }

 // ======================= add to sheet =======================
 void addToSheet(){
  if(selected.isEmpty()||Main.shops.isEmpty()){a.msg("请先添加店铺并勾选商品");return;}
  final LinearLayout l=form();
  txt(l,"已选 "+selected.size()+" 件商品",14,S);
  final List<Runnable> updates=new ArrayList<>();
  for(final boolean list:new boolean[]{false,true}){
   div(l);txt(l,list?"按列表查 · 指定商品":"按 UPC 查",15,I);
   final int total=selected.size(),n=Main.shops.size();
   final boolean[][] state=new boolean[n][1];
   final CheckBox[] shops=new CheckBox[n];
   for(int i=0;i<n;i++){
    final int idx=i;final String shop=Main.shops.get(i)[0];
    Map<String,Boolean> data=ListRun.config(a.p,a.tasks.key(list,shop));
    int cnt=0;for(Row r:selected)if(Boolean.TRUE.equals(data.get(r.uid)))cnt++;
    state[idx][0]=(cnt==total);
    LinearLayout rw=layout(l,0);pad(rw,0,2);
    final CheckBox cb=new CheckBox(a);shops[idx]=cb;rw.addView(cb);
    txt(rw,shop,15,I);
    TextView num=new TextView(a);num.setText(cnt+"/"+total+" 件");num.setTextSize(13);num.setTextColor(S);rw.addView(num);
   }
   final CheckBox ab=new CheckBox(a);
   final Runnable syncAll=new Runnable(){public void run(){boolean all=true;for(int i=0;i<n;i++)if(!state[i][0])all=false;ab.setOnCheckedChangeListener(null);ab.setChecked(all);ab.setOnCheckedChangeListener((v,b)->{for(int i=0;i<n;i++){state[i][0]=b;shops[i].setOnCheckedChangeListener(null);shops[i].setChecked(b);}});}};
   for(int i=0;i<n;i++){final int idx=i;shops[idx].setOnCheckedChangeListener((v,b)->{state[idx][0]=b;syncAll.run();});}
   ab.setOnCheckedChangeListener((v,b)->{for(int i=0;i<n;i++){state[i][0]=b;shops[i].setOnCheckedChangeListener(null);shops[i].setChecked(b);}syncAll.run();});
   syncAll.run();
   div(l);
   ab.setText(list?"按列表查：加入店铺的「指定商品」清单":"按 UPC 查：用商品 UPC 逐店查询；缺 UPC 的商品不可加入");ab.setTextSize(13);ab.setTextColor(S);l.addView(ab);
   for(int i=0;i<n;i++){
    final int idx=i;final String shop=Main.shops.get(i)[0];
    updates.add(()->{
     Map<String,Boolean> data=ListRun.config(a.p,a.tasks.key(list,shop));
     if(state[idx][0]){for(Row r:selected)if(list||!r.v(UPC).isEmpty())data.putIfAbsent(r.uid,true);}
     else{for(Row r:selected)data.remove(r.uid);}
     ListRun.saveConfig(a.p,a.tasks.key(list,shop),data);
    });
   }
  }
  AlertDialog dlg=sheet("添加到…",l,"确认修改");
  dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{for(Runnable u:updates)u.run();dlg.dismiss();a.msg("已更新，缺少 UPC 的商品仅可加入列表查询。");a.render();});
 }
 // ======================= group sheet =======================
 void assign(){
  if(selected.isEmpty()){a.msg("请先勾选商品");return;}
  final LinearLayout l=form();
  txt(l,"已选 "+selected.size()+" 件",14,S);
  txt(l,"选择已有分组",13,S);
  final String[] chosen={""};
  final List<TextView> chips=new ArrayList<>();
  LinearLayout cr=row(l);
  for(final String c:g.custom){final TextView v=new TextView(a);v.setText(c);v.setTextSize(13);v.setGravity(17);v.setMinHeight(d(36));pad(v,12,6);v.setOnClickListener(x->{chosen[0]=chosen[0].equals(c)?"":c;for(TextView tv:chips){boolean on=tv.getText().toString().equals(chosen[0]);tv.setTextColor(on?W:G);tv.setBackground(bg(on?G:L,12));}});cr.addView(v);chips.add(v);}
  if(g.custom.isEmpty())txt(l,"暂无自定义分组",13,S);
  final EditText nt=field(l,"或新建分组 [ ………… ]","");
  final CheckBox remove=new CheckBox(a);remove.setText("将勾选商品移出此组");remove.setTextSize(14);l.addView(remove);
  final AlertDialog dlg=sheet("分组",l,"确定");
  dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   String n=val(nt);if(n.isEmpty())n=chosen[0];
   if(n.isEmpty()){nt.setError("请填写或选择分组");return;}
   if(!remove.isChecked())g.custom.add(n);
   for(Row r:selected){if(remove.isChecked())r.groups.remove(n);else r.groups.add(n);}
   dlg.dismiss();save();
  });
 }

 // ======================= import result =======================
 void result(int code,Uri uri)throws Exception{
  if(code==22){if(out==null)throw new IOException("请重新选择导出范围");Goods clean=new Goods();clean.heads.putAll(g.heads);clean.heads.keySet().removeIf(Profit::sensitive);clean.excel(a.getContentResolver().openOutputStream(uri,"wt"),out);a.msg("导出 "+out.size()+" 件");return;}
  Goods input=Goods.read(a.getContentResolver().openInputStream(uri));
  Set<String> seen=new HashSet<>();for(Row r:g.rows)seen.add(r.v(UPC));
  int dup=0;for(Row r:input.rows)if(!r.v(UPC).isEmpty()&&!seen.add(r.v(UPC)))dup++;
  tab=2;a.render();
  importSheet(input,dup);
 }
 void importSheet(final Goods input,int dup){
  final int rows=input.rows.size(),add=rows-dup;final String cost=Profit.costColumn(input);
  final LinearLayout l=form();
  txt(l,"新增 "+add+" 件 · 重复 "+dup+" 件（共 "+rows+" 行）",16,I);
  final int[] how={1};
  if(dup>0){
   txt(l,"重复商品怎么处理？",13,S);
   final RadioGroup rg=new RadioGroup(a);String[] ops={"覆盖导入表包含的字段","保留手动修改的字段","跳过重复商品"};
   final RadioButton[] rb=new RadioButton[3];
   for(int i=0;i<3;i++){rb[i]=new RadioButton(a);rb[i].setId(View.generateViewId());rb[i].setText(ops[i]);rb[i].setTextSize(14);rg.addView(rb[i]);}
   rb[1].setChecked(true);how[0]=1;
   rg.setOnCheckedChangeListener((gr,id)->{for(int i=0;i<3;i++)if(rb[i].getId()==id)how[0]=i;});
   l.addView(rg);
  }
  final TextView toggle=txt(l,"▸ 查看明细（新增 "+add+" / 重复 "+dup+"）",14,G);
  final TextView details=txt(l,"",12,S);details.setVisibility(View.GONE);
  if(cost!=null)txt(l,"ⓘ 检测到成本列，导入后可继续导入成本表",12,O);
  final AlertDialog dlg=sheet("导入 Excel",l,"确认导入");
  toggle.setOnClickListener(v->{boolean show=details.getVisibility()!=0;if(show){StringBuilder b=new StringBuilder();b.append("新增：");int shown=0;for(Row r:input.rows){boolean isDup=false;for(Row x:g.rows)if(!r.v(UPC).isEmpty()&&r.v(UPC).equals(x.v(UPC))){isDup=true;break;}if(!isDup){if(shown++>0)b.append("、");b.append(r.v(NAME));if(shown>=12){b.append(" …");break;}}}details.setText(b.toString());}details.setVisibility(show?0:8);toggle.setText((show?"▾":"▸")+" 查看明细（新增 "+add+" / 重复 "+dup+"）");});
  dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   Goods plain=new Goods();plain.heads.putAll(input.heads);plain.heads.keySet().removeIf(Profit::sensitive);plain.rows.addAll(input.rows);
   g.merge(plain,how[0]);g.heads.putIfAbsent(PRICE,PRICE);page=sale=sort=0;q=lo=hi=group="";dlg.dismiss();save("Excel 导入");a.sc.scrollTo(0,0);a.msg("商品库共 "+g.rows.size()+" 件");if(cost!=null)a.profit.guard(()->a.profit.imports(input));
  });
 }

 // ======================= tests (tab 3) =======================
 void testsUi(){
  header("测试用例 · 只读");
  txt(root,"内置词库样例，仅供对照，不会参与查询或修改数据。",13,S);
  final List<String[]> list;
  try{list=Batch.parse(a.read(a.getAssets().open("rules.csv")));}catch(Exception e){txt(root,"用例读取失败",15,R);return;}
  final LinearLayout body=new LinearLayout(a);body.setOrientation(1);
  searchBox("搜索商品名 / UPC / 关键词",tq,s->{tq=s;drawTests(body,list);});
  root.addView(body,-1,-2);
  drawTests(body,list);
 }
 void drawTests(LinearLayout body,List<String[]> list){
  body.removeAllViews();int n=0;String kw=tq.toLowerCase(Locale.ROOT);
  for(String[] r:list){
   if(!kw.isEmpty()&&!(r[1]+" "+r[0]+" "+r[2]).toLowerCase(Locale.ROOT).contains(kw))continue;n++;
   LinearLayout c=card(body);
   txt(c,r[1],16,I);txt(c,"UPC "+r[0],13,S);
   txt(c,"品牌 "+r[5]+" · 系列 "+r[6]+" · 规格 "+r[7],13,S);
   txt(c,"关键词  "+r[2].replace("|"," | "),13,I);
   if(!r[3].isEmpty()||!r[4].isEmpty()){StringBuilder b=new StringBuilder();if(!r[3].isEmpty())b.append("必须含  ").append(r[3].replace("|"," | "));if(!r[4].isEmpty()){if(b.length()>0)b.append("    ");b.append("排除  ").append(r[4].replace("|"," | "));}txt(c,b.toString(),13,S);}
  }
  if(n==0)txt(body,"没有匹配的样例",14,S);
 }

 // ======================= rules (tab 4) =======================
 String maskSummary(int bits){String[] shortNames={"品牌","系列","数量","材质","尺寸"};StringBuilder b=new StringBuilder();for(int j=0;j<5;j++)if((bits&(1<<j))!=0){if(b.length()>0)b.append(" · ");b.append(shortNames[j]);}return b.toString();}
 void rulesUi(){
  header("匹配规则设置");
  txt(root,"同款判定必填条件；优先级：单品 > 分组 > 品类 > 默认",12,S);
  txt(root,"按品类（默认规则）",13,S);
  LinearLayout c1=card(root);
  for(int i=0;i<Spec.types.length;i++){
   final int kind=i;
   if(i>0)div(c1);
   final LinearLayout r=row(c1);pad(r,0,5);
   LinearLayout mid=layout(r,1);flex(mid);txt(mid,Spec.types[i],15,I);
   int bits=a.p.getInt("mask:"+i,Spec.defaults(i));txt(mid,maskSummary(bits),12,S);
   TextView ar=tap(r,"›",S,()->a.tasks.configure(null,kind));ar.setTextSize(18);
   r.setOnClickListener(v->a.tasks.configure(null,kind));
  }
  txt(root,"按分组（覆盖品类规则）",13,S);
  LinearLayout c2=card(root);
  Set<String> names=new LinkedHashSet<>();for(int i=1;i<g.custom.size()+1;i++){}String[] grp=groups();for(String s:grp)if(!s.isEmpty())names.add(s);
  int idx=0;
  for(final String name:names){
   if(idx++>0)div(c2);
   final LinearLayout r=row(c2);pad(r,0,5);
   LinearLayout mid=layout(r,1);flex(mid);txt(mid,name,15,I);
   String key=a.tasks.scope(name,-1);String sub;
   if(a.p.contains(key))sub=maskSummary(a.p.getInt(key,7));else{boolean own=false;for(int k=0;k<Spec.types.length;k++)if(a.p.contains(a.tasks.scope(name,k))){own=true;break;}sub=own?"按品类单独设置":"跟随品类规则";}
   txt(mid,sub,12,S);
   TextView ar=tap(r,"›",S,()->a.tasks.groupRule(name,-1));ar.setTextSize(18);
   r.setOnClickListener(v->a.tasks.groupRule(name,-1));
  }
  if(names.isEmpty())txt(c2,"暂无分组",13,S);
  txt(root,"没设置的组自动沿用所属品类规则",12,S);
  TextView rr=txt(root,"",1,S);
  btn(row(root),"恢复默认设置",false,()->confirm("恢复默认匹配规则？恢复后各品类必填条件回到默认值，已记住的同款与单品规则不变。",()->{SharedPreferences.Editor e=a.p.edit();for(String k:new ArrayList<>(a.p.getAll().keySet()))if(k.startsWith("mask:")||k.startsWith("scope:"))e.remove(k);e.apply();a.msg("已恢复默认规则");a.render();})).setTextColor(R);
 }

 // ======================= data (tab 5) =======================
 void dataUi(){
  header("数据管理与查询速度");
  txt(root,"查询速度",13,S);
  LinearLayout c=card(root);
  final String[] speedNames={"0.5×","0.75×","1.0× 原速度","1.25×","1.5×"};
  LinearLayout r1=row(c);pad(r1,0,5);left(r1,"查询速度",15,I);TextView cur=tap(r1,speedNames[Math.max(0,Math.min(4,a.p.getInt("rate13",2)))]+"  ﹀",G,()->choose("查询速度",speedNames,i->{a.p.edit().putInt("rate13",i).apply();a.msg("已保存");a.render();}));cur.setTextSize(14);
  div(c);LinearLayout r2=row(c);pad(r2,0,5);left(r2,"根据加载状态自动延长等待",15,I);toggle(r2,a.p.getBoolean("smart13",true),b->{a.p.edit().putBoolean("smart13",b).apply();a.msg("已保存");});
  txt(root,"有效期与保留",13,S);
  LinearLayout c2=card(root);
  for(int i=0;i<4;i++){
   if(i>0)div(c2);
   final int j=i;int val=a.p.getInt("ttl"+i,Flow.def[i]);String unit=i==0?" 小时":" 天";
   LinearLayout rr=row(c2);pad(rr,0,5);left(rr,Flow.labels[i],15,I);txt(rr,val+unit+"  ›",14,G);
   rr.setOnClickListener(v->ttlEdit(j));
  }
  txt(root,"缓存清理",13,S);
  LinearLayout c3=card(root);LinearLayout r3=row(c3);pad(r3,0,5);left(r3,"按店铺清理价格缓存",15,I);TextView ar=tap(r3,"›",S,()->Flow.clear(a));ar.setTextSize(18);r3.setOnClickListener(v->Flow.clear(a));
  txt(root,"1–87600 的整数；修改后立即生效。",12,S);
 }
 void ttlEdit(final int i){
  final LinearLayout l=form();
  final EditText e=field(l,Flow.labels[i],""+a.p.getInt("ttl"+i,Flow.def[i]));
  e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
  txt(l,i==0?"单位：小时（1–87600）":"单位：天（1–87600）",12,S);
  final AlertDialog d=sheet(Flow.labels[i],l,"保存");
  d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   try{int n=Integer.parseInt(val(e));if(n<1||n>87600)throw new Exception();a.p.edit().putInt("ttl"+i,n).apply();d.dismiss();a.msg("已保存");a.render();}catch(Exception ex){e.setError("请输入 1 至 87600 的整数");}
  });
 }

 // ======================= tasks (tab 6) =======================
 String tstate="all",ttype="all";boolean tmanage;Set<Long> tpicked=new HashSet<>();
 void tasksUi(){
  LinearLayout top=row(root);tap(top,"‹  ",I,()->go(0)).setTextSize(28);left(top,"任务记录与续查",22,I);tap(top,tmanage?"完成":"管理",G,()->{tmanage=!tmanage;tpicked.clear();a.render();});
  List<Long> ids=Flow.ids(a);int pend=0,done=0;for(long id:ids){String st=Flow.state(a,id);if(st.equals("未完成"))pend++;if(st.equals("已完成"))done++;}
  txt(root,"共 "+ids.size()+" 条 · "+pend+" 条未完成",13,S);
  final HorizontalScrollView hs=new HorizontalScrollView(a);final LinearLayout chips=new LinearLayout(a);chips.setOrientation(0);hs.addView(chips);root.addView(hs,-1,-2);
  final String[] sk={ "all","未完成","已完成"};String[] sl={"全部","未完成 "+pend,"已完成 "+done};
  for(int i=0;i<3;i++){final String v=sk[i];TextView tv=chipView(sl[i],tstate.equals(v),()->{tstate=v;a.render();});chips.addView(tv);}
  for(final String v:new String[]{"列表","UPC"}){TextView tv=chipView(v,ttype.equals(v),()->{ttype=ttype.equals(v)?"all":v;a.render();});chips.addView(tv);}
  boolean any=false;
  for(final long id:ids){
   String st=Flow.state(a,id);if(!tstate.equals("all")&&!st.equals(tstate))continue;
   JSONArray job=Flow.read(a.p,"job13:"+id);boolean list=job.optBoolean(0);if(ttype.equals("列表")&&!list||ttype.equals("UPC")&&list)continue;
   any=true;
   final LinearLayout c=card(root);
   LinearLayout top2=row(c);
   if(tmanage){CheckBox cb=new CheckBox(a);cb.setChecked(tpicked.contains(id));cb.setOnCheckedChangeListener((v,b)->{if(b)tpicked.add(id);else tpicked.remove(id);});top2.addView(cb);}
   else{left(top2,shortTime(id),15,I);}
   int color=st.equals("未完成")?O:st.equals("已完成")?G:S;
   if(tmanage)left(top2,"  "+shortTime(id),15,I);
   txt(top2,"● "+st,13,color);
   if(a.p.getBoolean("pin13:"+id,false))txt(top2,"★",13,O);
   tap(top2,"⋯",G,()->Flow.actions(a,id)).setTextSize(20);
   int total=a.p.getInt("size13:"+id,job.optInt(4));int dn=0;
   for(int j=0;j<total;j++){String[] rr=a.record("r:"+(id+j));if(rr.length>=14&&!rr[13].equals("未执行"))dn++;}
   txt(c,(list?"按列表查":"按 UPC 查")+" · "+total+" 件 · 已处理 "+dn+"/"+total,13,S);
   if(st.equals("未完成")&&total>0){ProgressBar pb=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);pb.setMax(total);pb.setProgress(dn);pb.setProgressTintList(android.content.res.ColorStateList.valueOf(G));c.addView(pb,-1,d(8));}
   LinearLayout ops=row(c);
   if(st.equals("未完成"))btn(ops,"继续查询",true,()->continueTask(id));
   btn(ops,"查看结果",!st.equals("未完成"),()->viewTask(id));
  }
  if(!any)txt(root,"暂无任务记录",15,S);
  if(tmanage&&!tpicked.isEmpty()){
   btn(row(root),"删除所选 "+tpicked.size()+" 项",false,()->confirm("删除 "+tpicked.size()+" 项任务和对应结果？此操作无法撤销。",()->{for(long id:new ArrayList<>(tpicked))Flow.erase(a,id);tpicked.clear();a.render();})).setTextColor(R);
  }
 }
 TextView chipView(String text,boolean on,Runnable r){TextView v=new TextView(a);v.setText(text);v.setTextSize(13);v.setGravity(17);v.setMinHeight(d(36));v.setPadding(d(12),d(6),d(12),d(6));v.setTextColor(on?W:G);v.setBackground(bg(on?G:L,12));v.setOnClickListener(x->r.run());LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.setMargins(d(3),d(2),d(3),d(2));v.setLayoutParams(lp);return v;}
 void continueTask(final long id){
  if(Reader.busy){a.msg("已有任务运行中");return;}
  confirm("请确认美团在首页，从上次进度继续？",()->{try{Tasks.Plan b=Flow.load(a,id);Flow.start(a,b,true);}catch(Exception ex){a.msg("任务缺少数据，无法恢复");}});
 }
 void viewTask(final long id){
  Tasks.Plan b;try{b=Flow.load(a,id);}catch(Exception ex){a.msg("任务缺少数据，无法恢复");return;}
  a.upc.reset();a.mine.tab=-1;
  if(b.records.isEmpty()){a.lists=true;a.viewList=true;a.report=""+id;}
  else{a.selected="r:"+id;a.lists=false;a.showing=true;a.filter=0;a.closed.clear();}
  a.render();
 }

 // ======================= prices (tab 7) =======================
 String pq="",pstat="全部";
 void pricesUi(){
  header("价格历史与缓存");
  List<String> keys=new ArrayList<>();for(String k:a.p.getAll().keySet())if(k.startsWith("trend:"))keys.add(k.substring(6));Collections.sort(keys);
  int valid=0,drop=0;for(String k:keys){JSONArray x=Flow.read(a.p,"trend:"+k);String st=priceStatus(k,x);if(st.equals("有效缓存"))valid++;if(st.equals("疑似下架"))drop++;}
  txt(root,"共 "+keys.size()+" 件 · 有效缓存 "+valid+" · 疑似下架 "+drop,13,S);
  final LinearLayout body=new LinearLayout(a);body.setOrientation(1);
  searchBox("搜索商品名 / 店铺",pq,s->{pq=s;drawPrices(body,keys);});
  final HorizontalScrollView hs=new HorizontalScrollView(a);final LinearLayout chips=new LinearLayout(a);chips.setOrientation(0);hs.addView(chips);root.addView(hs,-1,-2);
  for(final String v:new String[]{"全部","有效缓存","无有效缓存","疑似下架"})chips.addView(chipView(v,pstat.equals(v),()->{pstat=v;a.render();}));
  root.addView(body,-1,-2);
  drawPrices(body,keys);
 }
 String priceStatus(String k,JSONArray x){int miss=a.p.getInt("miss13:"+k,0);if(miss>=3)return "疑似下架";if(miss>0)return "连续未找到 "+miss+" 次";if(a.p.contains("price:"+k)&&Flow.now()-x.optLong(2)<Flow.ttl(a.p,0))return "有效缓存";return "无有效缓存";}
 String priceCat(String st){return st.equals("有效缓存")?"有效缓存":st.equals("疑似下架")?"疑似下架":"无有效缓存";}
 void drawPrices(LinearLayout body,List<String> keys){
  body.removeAllViews();String kw=pq.toLowerCase(Locale.ROOT);int n=0;
  for(final String k:keys){
   final JSONArray x=Flow.read(a.p,"trend:"+k);String title=x.optString(0);String shop=k.split("\n")[0];String st=priceStatus(k,x);
   if(!pstat.equals("全部")&&!pstat.equals(priceCat(st)))continue;
   if(!kw.isEmpty()&&!(title+" "+shop).toLowerCase(Locale.ROOT).contains(kw))continue;n++;
   final String status=st;
   LinearLayout c=card(body);
   LinearLayout r1=row(c);left(r1,title,15,I);txt(r1,"¥"+x.optString(3),16,G);
   txt(c,shop,13,S);
   int col=st.equals("有效缓存")?G:st.equals("疑似下架")?R:O;
   txt(c,shortTime(x.optLong(2))+" · ● "+st,12,col);
   c.setOnClickListener(v->priceDetail(k,x,status));
  }
  if(n==0)txt(body,"暂无价格记录",15,S);
 }
 void priceDetail(final String k,final JSONArray x,String st){
  final LinearLayout l=form();
  txt(l,x.optString(0),17,I);
  txt(l,k.split("\n")[0]+" · ¥"+x.optString(3),14,G);
  txt(l,"首次 "+fullTime(x.optLong(1))+"   最后 "+fullTime(x.optLong(2)),13,S);
  txt(l,"最低 ¥"+x.optString(4)+" · 最高 ¥"+x.optString(5),13,S);
  div(l);
  JSONArray c=x.optJSONArray(6);int len=c==null?0:c.length();
  if(len==0)txt(l,"暂无价格变化记录",13,S);
  for(int j=len-1;j>=0;j--){JSONArray v=c.optJSONArray(j);if(v==null)continue;long t=v.optLong(0);String p=v.optString(1);String delta="";int col=S;
   if(j>0){JSONArray pv=c.optJSONArray(j-1);String pp=pv==null?"":pv.optString(1);try{java.math.BigDecimal diff=new java.math.BigDecimal(p).subtract(new java.math.BigDecimal(pp));int sg=diff.signum();if(sg>0){delta="  ↑ +"+diff.stripTrailingZeros().toPlainString();col=O;}else if(sg<0){delta="  ↓ "+diff.stripTrailingZeros().toPlainString();col=R;}else{delta="  不变";col=S;}}catch(Exception e){}}
   else delta="  首次记录";
   LinearLayout r=row(l);pad(r,0,3);left(r,fullTime(t),13,S);txt(r,"¥"+p+delta,13,col);
  }
  AlertDialog d=new AlertDialog.Builder(a).setTitle("价格历史").setView(new ScrollView(a){{addView(l);}}).setPositiveButton("关闭",null).show();
  bottom(d);
 }

 // ======================= matches (tab 8) =======================
 String mq="",mshop="";
 void matchesUi(){
  header("已记住的同款");
  final Map<String,String> pairs=new LinkedHashMap<>();
  for(String k:a.p.getAll().keySet())if(k.startsWith("pair:"))pairs.put(k,a.p.getString(k,""));
  Map<String,Integer> cnt=new LinkedHashMap<>();
  for(String k:pairs.keySet()){String[] p=k.substring(5).split("\n",-1);String shop=p.length>0?p[0]:"";cnt.put(shop,cnt.getOrDefault(shop,0)+1);}
  StringBuilder sb=new StringBuilder("共 "+pairs.size()+" 组");for(Map.Entry<String,Integer> e:cnt.entrySet())sb.append(" · ").append(Core.brand(e.getKey())).append(" ").append(e.getValue());
  txt(root,sb.toString(),13,S);
  final LinearLayout body=new LinearLayout(a);body.setOrientation(1);
  searchBox("搜索商品名 / UPC / 美团标题",mq,s->{mq=s;drawMatches(body,pairs);});
  final HorizontalScrollView hs=new HorizontalScrollView(a);final LinearLayout chips=new LinearLayout(a);chips.setOrientation(0);hs.addView(chips);root.addView(hs,-1,-2);
  chips.addView(chipView("全部店铺",mshop.isEmpty(),()->{mshop="";a.render();}));
  for(final String sh:cnt.keySet())chips.addView(chipView(Core.brand(sh),mshop.equals(sh),()->{mshop=mshop.equals(sh)?"":sh;a.render();}));
  root.addView(body,-1,-2);
  drawMatches(body,pairs);
 }
 void drawMatches(LinearLayout body,Map<String,String> pairs){
  body.removeAllViews();String kw=mq.toLowerCase(Locale.ROOT);int n=0;
  for(final Map.Entry<String,String> e:pairs.entrySet()){
   String[] p=e.getKey().substring(5).split("\n",-1);String shop=p.length>0?p[0]:"",upc=p.length>1?p[1]:"",name=p.length>2?p[2]:"";String title=e.getValue();
   if(!mshop.isEmpty()&&!mshop.equals(shop))continue;
   if(!kw.isEmpty()&&!(name+" "+upc+" "+title).toLowerCase(Locale.ROOT).contains(kw))continue;n++;
   LinearLayout c=card(body);
   txt(c,name,15,I);
   txt(c,upc+" · "+shop,13,S);
   txt(c,"美团标题："+title,13,S);
   LinearLayout r=row(c);
   flex(txt(r,"",12,S));
   TextView rm=tap(r,"解除",R,()->confirm("解除这条关系？历史记录保留。",()->{a.p.edit().remove(e.getKey()).apply();a.render();}));rm.setBackground(bg(0xffffeaea,10));pad(rm,14,4);rm.setMinHeight(d(36));
  }
  if(n==0)txt(body,"暂无已记住的同款",15,S);
 }

 // ======================= backup (tab 9) =======================
 void backupUi(){
  header("备份与恢复");
  txt(root,"本机自动保留近 7 份，卸载前请手动备份到文件。\n备份不加密，请妥善保管。",13,S);
  btn(row(root),"手动备份到文件",true,()->Flow.selectBackup(a,()->a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/zip").putExtra(Intent.EXTRA_TITLE,"门店备份-"+System.currentTimeMillis()+".zip"),31)));
  btn(row(root),"从文件恢复",false,()->a.pick(32));
  txt(root,"本机每日备份",16,I);
  File[] files=Vault.files(a);
  if(files.length==0){txt(root,"暂无每日备份",14,S);return;}
  LinearLayout c=card(root);
  for(int i=0;i<files.length;i++){
   if(i>0)div(c);
   final File f=files[i];long len=f.length();
   LinearLayout r=row(c);pad(r,0,5);left(r,f.getName(),14,I);txt(r,len>=1024?(len/1024)+" KB":len+" B",12,S);
   TextView rv=tap(r,"恢复",G,()->{try{Vault.restore(a,new FileInputStream(f));}catch(Exception ex){a.msg("备份不可用");}});rv.setBackground(bg(L,10));pad(rv,14,4);rv.setMinHeight(d(36));
  }
 }
}
