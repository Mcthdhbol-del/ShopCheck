package local.shopcheck;
import android.app.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import java.util.*;
import org.json.*;
import static local.shopcheck.Market.*;

class RadarUi extends Radar{
 static final int GG=0xff116455,II=0xff142321,SS=0xff596b66,WW=-1,LL=0xffdaf3e9,OO=0xffad6100,RR=0xffc43332;
 LinearLayout root;
 RadarUi(Main x){super(x);}

 int dp(int n){return a.dp(n);}
 GradientDrawable bg(int c,int r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));return g;}
 void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
 LinearLayout row(LinearLayout l){LinearLayout x=new LinearLayout(a);x.setOrientation(0);x.setGravity(Gravity.CENTER_VERTICAL);l.addView(x,-1,-2);return x;}
 LinearLayout col(LinearLayout l){LinearLayout x=new LinearLayout(a);x.setOrientation(1);l.addView(x,-1,-2);return x;}
 void flex(View v){v.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));}
 TextView txt(LinearLayout l,String s,int size,int color){TextView v=new TextView(a);v.setText(s);v.setTextColor(color);v.setTextSize(size);v.setTypeface(Typeface.create("sans-serif",size>=16?1:0));pad(v,0,3);l.addView(v,-2,-2);return v;}
 TextView left(LinearLayout l,String s,int size,int color){TextView v=txt(l,s,size,color);flex(v);return v;}
 TextView tap(LinearLayout l,String s,int c,Runnable r){TextView v=txt(l,s,14,c);v.setMinHeight(dp(38));v.setGravity(17);v.setOnClickListener(w->r.run());return v;}
 LinearLayout card(LinearLayout l){LinearLayout x=col(l);GradientDrawable gd=bg(WW,15);gd.setStroke(1,0xffd2e4dc);x.setBackground(gd);pad(x,12,10);((LinearLayout.LayoutParams)x.getLayoutParams()).setMargins(0,dp(6),0,dp(6));return x;}
 void div(LinearLayout l){View v=new View(a);v.setBackgroundColor(0xffe1ebe6);l.addView(v,-1,1);}
 void chipsRow(final LinearLayout parent,final String label,final String val,Collection<String> items,final java.util.function.Consumer<String> setter){
  TextView v=tap(parent,(val.isEmpty()?label:val)+"  ﹀",val.isEmpty()?II:GG,()->{List<String> opts=new ArrayList<>();opts.add("全部"+label);opts.addAll(items);m.choose(label,opts.toArray(new String[0]),i->{setter.accept(i==0?"":opts.get(i));a.render();});});v.setTextSize(13);v.setBackground(bg(val.isEmpty()?LL:0xffd8efe5,10));v.setMaxLines(1);v.setEllipsize(android.text.TextUtils.TruncateAt.END);
 }
 String statusText(Entry e){Point x=e.end();return "¥"+price(x.value)+"   "+(x.sales.isEmpty()?"销量未展示":x.sales+"  "+e.delta());}

 void show(){
  root=a.box;
  if(!p.getBoolean("indexed142",false)){txt(root,"正在整理本地查询历史…",16,GG);return;}
  reload();
  if(!focus.isEmpty()){for(Entry e:all)if(e.id.equals(focus)){historyUi(e);return;}txt(root,"暂无记录",15,SS);return;}
  if(tab==3){alertsUi();return;}
  LinearLayout h=row(root);tap(h,"‹  ",II,this::back).setTextSize(28);left(h,pages[tab],22,II);tap(h,"导出 Excel",GG,this::export).setTextSize(13);
  if(tab==0)txt(root,"我的商品库未匹配 · 来自列表查询，按店铺保留价格和销量",13,SS);
  if(tab==2)txt(root,"按页面销量数字排序。带 + 或 万 的销量按档位展示，月售和已售口径可能不同。",12,SS);
  Set<String> brands=new TreeSet<String>(),cats=new TreeSet<String>(),groups=new TreeSet<String>(),shops=new TreeSet<String>();List<Entry> pool=new ArrayList<Entry>();
  for(Entry e:all){if(tab==0&&(e.own||e.cols().isEmpty())||tab==1&&!e.saved||tab==2&&Pulse.value(e.end().sales)<0)continue;pool.add(e);brands.add(e.brand);cats.add(e.cat);groups.add(e.group);shops.add(e.shop);}
  if(tab==1){LinearLayout qb=row(root);TextView qbtn=tap(qb,"独立查询当前筛选的关注商品",WW,this::query);qbtn.setBackground(bg(GG,12));qbtn.setTypeface(null,1);qbtn.setMinHeight(dp(46));LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)qbtn.getLayoutParams();lp.weight=1;lp.setMargins(0,dp(4),0,dp(4));qb.updateViewLayout(qbtn,lp);}
  final LinearLayout fl=row(root);
  chipsRow(fl,"品牌",brand,brands,s->brand=s);
  chipsRow(fl,"品类",cat,cats,s->cat=s);
  shopChips(fl,shops);
  if(tab==1)chipsRow(fl,"分组",group,groups,s->group=s);
  LinearLayout sr=row(root);final EditText text=new EditText(a);text.setSingleLine();text.setHint("搜索商品名称");text.setTextSize(14);text.setTextColor(II);text.setText(q);text.setBackground(bg(WW,12));pad(text,12,8);sr.addView(text,-1,-2);LinearLayout.LayoutParams tlp=(LinearLayout.LayoutParams)text.getLayoutParams();tlp.weight=1;sr.updateViewLayout(text,tlp);
  tap(sr,"筛选",GG,()->{q=m.val(text);redraw();}).setTextSize(13);
  text.setOnEditorActionListener((v,id,k)->{q=m.val(text);redraw();return true;});

  view.clear();
  for(Entry e:pool)if((brand.isEmpty()||brand.equals(e.brand))&&(cat.isEmpty()||cat.equals(e.cat))&&(group.isEmpty()||group.equals(e.group))&&(store.isEmpty()||store.equals(e.shop))&&Pulse.canonical(e.title).contains(Pulse.canonical(q)))view.add(e);
  view.sort((x,y)->rank?Long.compare(Pulse.value(y.end().sales),Pulse.value(x.end().sales)):y.end().time.compareTo(x.end().time));
  Map<String,List<Entry>> matches=new LinkedHashMap<String,List<Entry>>();for(Entry e:view)matches.computeIfAbsent(tab==2?e.id:e.match,k->new ArrayList<Entry>()).add(e);

  LinearLayout sum=row(root);
  if(tab==1){Set<String> gs=new HashSet<String>();for(Entry e:view)gs.add(e.group);left(sum,view.size()+" 件 · "+gs.size()+" 个分组",14,SS);}
  else left(sum,matches.size()+" 组 · "+view.size()+" 条",14,SS);
  tap(sum,rank?"销量优先 ﹀":"最新优先 ﹀",GG,()->{rank=!rank;redraw();}).setTextSize(13);

  if(view.isEmpty()){txt(root,tab==1?"暂无关注商品，可在竞争商品或销量排行中添加。":"暂无符合条件的查询记录",15,SS);return;}
  final List<List<Entry>> groupsList=new ArrayList<List<Entry>>(matches.values());
  LinearLayout list=new LinearLayout(a);list.setOrientation(1);root.addView(list,-1,-2);
  final int tabNow=tab;
  u.lazy(list,groupsList.size(),idx->{List<Entry> set=groupsList.get(idx);drawGroup(list,set,tabNow);});
 }
 void shopChips(LinearLayout parent,final Set<String> allShops){
  TextView v=tap(parent,(store.isEmpty()?"店铺":store)+"  ﹀",store.isEmpty()?II:GG,()->shopSheet(allShops));v.setTextSize(13);v.setBackground(bg(store.isEmpty()?LL:0xffd8efe5,10));v.setMaxLines(1);v.setEllipsize(android.text.TextUtils.TruncateAt.END);
 }
 void confirmDeleteShop(final String shop,final AlertDialog[] hold){
  new AlertDialog.Builder(a).setTitle("删除历史店铺“"+shop+"”？").setMessage("将删除该旧店名下的历史扫描记录，以及由它生成的关注、提醒；它会从店铺筛选、竞争商品、关注清单、销量排行、调价提醒中消失。\n价格/销量历史、缓存、栏目历史、查询记录保留。\n删除后不可恢复（备份除外）。").setNegativeButton("取消",null).setPositiveButton("删除",(d,i)->{int n=0;SharedPreferences.Editor e=p.edit();for(String k:new ArrayList<String>(p.getAll().keySet())){boolean del=k.startsWith("scan142:"+shop+"\n")||k.startsWith("follow:"+shop+"\n")||k.startsWith("same:"+shop+"\n")||(k.startsWith("alarm142:")&&k.contains("\n"+shop+"\n"));if(del){e.remove(k);n++;}}e.apply();if(store.equals(shop))store="";if(hold[0]!=null)hold[0].dismiss();focus="";a.msg("已删除历史店铺记录 "+n+" 项");a.render();a.sc.scrollTo(0,0);}).show();
 }
 void shopSheet(Set<String> allShops){
  final LinearLayout l=m.form();
  Set<String> cur=new LinkedHashSet<String>();for(String[] s:Main.shops)cur.add(s[0]);
  List<String> hist=new ArrayList<String>();for(String s:allShops)if(!cur.contains(s))hist.add(s);
  final AlertDialog[] hold=new AlertDialog[1];
  TextView all=txt(l,"全部店铺",15,store.isEmpty()?GG:II);all.setMinHeight(dp(44));all.setOnClickListener(x->{if(hold[0]!=null)hold[0].dismiss();store="";a.render();});
  txt(l,"当前店铺",12,SS);
  for(final String s:cur){TextView v=txt(l,(store.equals(s)?"✓ ":"")+s,15,store.equals(s)?GG:II);v.setMinHeight(dp(44));v.setOnClickListener(x->{if(hold[0]!=null)hold[0].dismiss();store=s;a.render();});}
  if(!hist.isEmpty()){
   final LinearLayout box=new LinearLayout(a);box.setOrientation(1);box.setVisibility(View.GONE);final boolean[] open={false};
   final TextView hd=txt(l,"▸ 历史店铺（"+hist.size()+"）",14,OO);hd.setMinHeight(dp(44));
   hd.setOnClickListener(x->{open[0]=!open[0];box.setVisibility(open[0]?0:8);hd.setText((open[0]?"▾":"▸")+" 历史店铺（"+hist.size()+"）");});
   for(final String s:hist){LinearLayout rw=row(box);rw.setMinimumHeight(dp(44));TextView nm=txt(rw,s,15,II);flex(nm);TextView tag=new TextView(a);tag.setText("历史");tag.setTextSize(11);tag.setTextColor(OO);tag.setBackground(bg(0xffffefdb,8));tag.setPadding(dp(8),dp(2),dp(8),dp(2));rw.addView(tag);rw.setOnClickListener(x->{if(hold[0]!=null)hold[0].dismiss();store=s;a.render();});rw.setOnLongClickListener(x->{confirmDeleteShop(s,hold);return true;});}
   l.addView(box);
  }
  ScrollView sc=new ScrollView(a);sc.addView(l);
  AlertDialog d=new AlertDialog.Builder(a).setTitle("店铺").setView(sc).setPositiveButton("关闭",null).show();Window w=d.getWindow();if(w!=null){w.setGravity(Gravity.BOTTOM);w.setLayout(-1,-2);w.setBackgroundDrawable(bg(WW,22));}
  hold[0]=d;
 }
 void drawGroup(LinearLayout parent,List<Entry> set,int tabNow){
  LinearLayout c=card(parent);
  if(set.size()>1)txt(c,"同款 · "+set.size()+" 条门店记录",13,GG);
  for(int k=0;k<set.size();k++){
   final Entry e=set.get(k);Point x=e.end();
   if(k>0)div(c);
   LinearLayout top=row(c);
   if(tabNow==2){int pos=view.indexOf(e)+1;TextView rk=new TextView(a);rk.setText(""+(pos<10?" "+pos:""+pos));rk.setTextSize(13);rk.setTypeface(null,1);rk.setGravity(17);rk.setMinWidth(dp(26));rk.setMinHeight(dp(26));rk.setTextColor(pos<=3?WW:SS);rk.setBackground(bg(pos<=3?GG:LL,13));top.addView(rk);LinearLayout.LayoutParams rlp=(LinearLayout.LayoutParams)rk.getLayoutParams();rlp.setMargins(0,0,dp(6),0);top.updateViewLayout(rk,rlp);}
   TextView nm=left(top,e.title,16,II);nm.setMaxLines(2);nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
   nm.setOnClickListener(v->{focus=e.id;a.render();a.sc.scrollTo(0,0);});
   txt(c,e.shop+" · "+u.time(x.time),13,SS);
   TextView pr=txt(c,statusText(e),16,GG);pr.setOnClickListener(v->{focus=e.id;a.render();a.sc.scrollTo(0,0);});
   if(tabNow==1&&e.saved)txt(c,"分组："+e.group+(e.note.isEmpty()?"":"  ·  备注："+e.note),13,OO);
   LinearLayout ops=row(c);
   final String watchLabel=tabNow==1?"编辑关注":"＋ 关注";
   TextView w=tap(ops,watchLabel,GG,()->watch(e));w.setTextSize(13);pad(w,6,2);
   TextView hi=tap(ops,"价量历史",GG,()->{focus=e.id;a.render();a.sc.scrollTo(0,0);});hi.setTextSize(13);pad(hi,6,2);
   TextView mg=tap(ops,"同款复核",GG,()->merge(e));mg.setTextSize(13);pad(mg,6,2);
   TextView mo=tap(ops,"更多",SS,()->more(e));mo.setTextSize(13);pad(mo,6,2);
  }
 }

 void alertsUi(){
  LinearLayout h=row(root);tap(h,"‹  ",II,this::back).setTextSize(28);left(h,"调价提醒",22,II);
  final long up=p.getLong("alarmUp",0),down=p.getLong("alarmDown",0);boolean on=up!=0||down!=0;
  LinearLayout rc=card(root);
  LinearLayout r1=row(rc);left(r1,"提醒规则",16,II);txt(r1,on?"已开启 ●":"未开启",13,on?GG:SS);
  txt(rc,on?"涨价 "+price(up)+" 元 · 降价 "+price(down)+" 元":"提醒未开启",16,II);
  txt(rc,new String[]{"单次","累计","单次及累计"}[p.getInt("alarmMode",2)]+" · "+(p.getBoolean("alarmWatch",true)?"仅关注商品":"全部商品"),13,SS);
  TextView st=tap(rc,"设置调价提醒 ›",GG,this::setup);st.setGravity(Gravity.END);
  txt(root,"提醒记录 · "+events.size()+" 条",16,II);
  if(events.isEmpty()){txt(root,"暂无提醒记录",14,SS);return;}
  int shown=0;
  for(int i=0;i<events.size()&&shown<80;i++,shown++){
   JSONArray x=events.get(i);String key=x.optString(0);String[] id=key.split("\n",2);String title=id.length>1?id[1]:id[0],shop=id.length>1?id[0]:"";
   final String foc=id.length>1?id[0]+"\n"+title:key;
   LinearLayout c=card(root);
   txt(c,title,15,II);
   txt(c,reason(x)+" · "+u.time(x.optString(1))+(shop.isEmpty()?"":" · "+shop),13,SS);
   long cur=x.optLong(3),prev=x.optLong(2),base=x.optLong(4);
   long diff=cur-prev;String arrow=diff>0?"涨 "+price(diff):diff<0?"跌 "+price(-diff):"不变";
   txt(c,"¥"+price(prev)+" → ¥"+price(cur)+"    "+arrow,16,diff>0?RR:diff<0?GG:SS);
   txt(c,"单次 "+signed(diff)+" 元  ·  累计 "+signed(cur-base)+" 元",13,SS);
   c.setOnClickListener(v->{focus=foc;a.render();a.sc.scrollTo(0,0);});
  }
 }

 void historyUi(final Entry e){
  LinearLayout h=row(root);tap(h,"‹ 返回",GG,()->{focus="";a.render();a.sc.scrollTo(0,0);}).setTextSize(14);left(h,"商品历史",21,II);tap(h,"导出 Excel",GG,this::export).setTextSize(13);
  txt(root,e.title,17,II);txt(root,e.shop+" · "+e.cols(),13,SS);
  Point last=e.end(),prev=e.log.size()>1?e.log.get(e.log.size()-2):null;
  LinearLayout sum=card(root);
  LinearLayout sr=row(sum);left(sr,"当前价 ¥"+price(last.value),18,GG);
  if(prev!=null){long d=last.value-prev.value;txt(sr,(d>0?"↑ +":d<0?"↓ ":"")+price(d),14,d>0?OO:d<0?RR:SS);}
  txt(sum,"销量 "+(last.sales.isEmpty()?"未展示":last.sales)+(prev==null?"":" · 较上次 "+Pulse.change(prev.sales,last.sales)),13,SS);
  LinearLayout pc=card(root);txt(pc,"价格与销量走势",16,II);txt(pc,"绿线为价格，橙线为销量或销量档位。两条线独立缩放，按查询顺序排列。",12,SS);
  if(e.log.size()<2)txt(pc,"再次查询后可查看走势",14,SS);
  else pc.addView(new View(a){
   protected void onDraw(Canvas c){Paint paint=new Paint(1);paint.setStrokeWidth(dp(2));int w=getWidth()-dp(16),h=getHeight()-dp(20);c.translate(dp(8),dp(10));
    for(int v=0;v<2;v++){long min=Long.MAX_VALUE,max=-1;for(Point x:e.log){long y=v==0?x.value:Pulse.value(x.sales);if(y>=0){min=Math.min(min,y);max=Math.max(max,y);}}
     paint.setColor(v==0?GG:OO);float px=-1,py=0;String lastS="";
     for(int i=0;i<e.log.size();i++){Point x=e.log.get(i);long y=v==0?x.value:Pulse.value(x.sales);if(y<0){px=-1;continue;}
      float xx=(float)i*w/(e.log.size()-1),yy=max==min?h*(v==0?.35f:.65f):h*(1-(float)(y-min)/(max-min));
      if(px>=0&&(v==0||lastS.contains("月售")==x.sales.contains("月售")))c.drawLine(px,py,xx,yy,paint);c.drawCircle(xx,yy,dp(3),paint);px=xx;py=yy;lastS=x.sales;
     }
    }
   }
  },-1,dp(150));
  txt(root,"查询记录 · 仅展示实际读取",16,II);
  for(int i=e.log.size()-1;i>=0;i--){Point x=e.log.get(i),pv=i>0?e.log.get(i-1):null;LinearLayout c=card(root);
   txt(c,x.time.replace("T"," "),13,SS);
   LinearLayout lr=row(c);left(lr,"¥"+price(x.value),16,II);txt(lr,"销量 "+(x.sales.isEmpty()?"未展示":x.sales),13,SS);
   if(pv!=null)txt(c,"价格 "+signed(x.value-pv.value)+" 元   销量 "+Pulse.change(pv.sales,x.sales),13,GG);
  }
  LinearLayout ops=row(root);
  TextView w=tap(ops,e.saved?"编辑关注":"＋ 加入关注",GG,()->watch(e));w.setBackground(bg(LL,10));w.setTextSize(13);flex(w);
  TextView mg=tap(ops,"同款复核",GG,()->merge(e));mg.setBackground(bg(LL,10));mg.setTextSize(13);flex(mg);
  TextView mo=tap(ops,"更多",GG,()->more(e));mo.setBackground(bg(LL,10));mo.setTextSize(13);flex(mo);
 }
}
