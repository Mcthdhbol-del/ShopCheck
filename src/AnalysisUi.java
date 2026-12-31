package local.shopcheck;
import android.app.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import java.time.LocalDate;
import java.util.*;
import static local.shopcheck.Market.*;

class AnalysisUi extends Analysis{
 static final int GG=0xff116455,II=0xff142321,SS=0xff596b66,WW=-1,LL=0xffdaf3e9,OO=0xffad6100,RR=0xffc43332;
 LinearLayout root;
 AnalysisUi(Main x){super(x);}

 int dp(int n){return a.dp(n);}
 GradientDrawable bg(int c,int r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));return g;}
 void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
 LinearLayout row(LinearLayout l){LinearLayout x=new LinearLayout(a);x.setOrientation(0);x.setGravity(Gravity.CENTER_VERTICAL);l.addView(x,-1,-2);return x;}
 LinearLayout col(LinearLayout l){LinearLayout x=new LinearLayout(a);x.setOrientation(1);l.addView(x,-1,-2);return x;}
 void flex(View v){v.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));}
 TextView txt(LinearLayout l,String s,int size,int color){TextView v=new TextView(a);v.setText(s);v.setTextColor(color);v.setTextSize(size);v.setTypeface(Typeface.create("sans-serif",size>=16?1:0));pad(v,0,3);l.addView(v,-2,-2);return v;}
 TextView left(LinearLayout l,String s,int size,int color){TextView v=txt(l,s,size,color);flex(v);return v;}
 TextView tap(LinearLayout l,String s,int c,Runnable r){TextView v=txt(l,s,14,c);v.setMinHeight(dp(40));v.setGravity(17);v.setOnClickListener(w->r.run());return v;}
 LinearLayout card(LinearLayout l){LinearLayout x=col(l);GradientDrawable gd=bg(WW,15);gd.setStroke(1,0xffd2e4dc);x.setBackground(gd);pad(x,12,10);((LinearLayout.LayoutParams)x.getLayoutParams()).setMargins(0,dp(6),0,dp(6));return x;}
 void bottom(AlertDialog d){Window w=d.getWindow();if(w!=null){w.setGravity(Gravity.BOTTOM);w.setLayout(-1,-2);w.setBackgroundDrawable(bg(WW,22));}}
 AlertDialog sheet(String title,LinearLayout l,String ok){ScrollView sc=new ScrollView(a);sc.addView(l);AlertDialog dlg=new AlertDialog.Builder(a).setTitle(title).setView(sc).setPositiveButton(ok,null).setNegativeButton("取消",null).show();bottom(dlg);if(a.profit!=null&&a.p.getBoolean("private143",false)){a.profit.dialogs.add(dlg);dlg.setOnDismissListener(x->a.profit.dialogs.remove(dlg));}return dlg;}

 void show(){
  root=a.box;
  if(a.profit.active){tabBar(5);a.profit.show();return;}
  if(a.radar.tab>=0){tabBar(a.radar.tab+1);a.radar.show();return;}
  linearHeader();
  tabBar(0);
  renderMain();
 }
 void linearHeader(){
  LinearLayout h=row(root);left(h,"价格分析",24,II);
  if(linked){TextView b=tap(h,"‹ 返回查询结果",GG,this::close);b.setTextSize(13);b.setBackground(bg(LL,10));}
 }
 void tabBar(int active){
  HorizontalScrollView hs=new HorizontalScrollView(a);hs.setHorizontalScrollBarEnabled(false);LinearLayout t=new LinearLayout(a);t.setOrientation(0);hs.addView(t);root.addView(hs,-1,-2);
  String[] tabs={"价格分析","竞争商品","关注清单","销量排行","调价提醒","成本与定价","报表"};
  for(int i=0;i<tabs.length;i++){final int j=i;TextView v=new TextView(a);v.setText(tabs[i]);v.setTextSize(13);v.setGravity(17);v.setMinHeight(dp(36));v.setPadding(dp(12),dp(6),dp(12),dp(6));v.setTextColor(j==active?WW:GG);v.setBackground(bg(j==active?GG:LL,12));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.setMargins(dp(3),dp(3),dp(3),dp(3));v.setLayoutParams(lp);v.setOnClickListener(x->switchTab(j));t.addView(v);}
 }
 void switchTab(int i){
  if(i==0){if(a.radar.tab>=0)a.radar.tab=-1;if(a.profit!=null)a.profit.active=false;a.render();a.sc.scrollTo(0,0);return;}
  if(i>=1&&i<=4){a.radar.open(i-1);return;}
  if(i==5){a.profit.open();return;}
  if(i==6){a.profit.reports();return;}
 }
 String refName(){return ref==3?(custom.isEmpty()?"指定日期":custom):refs[ref];}

 void renderMain(){
  compute();
  if(!p.contains("layout14"))style=1;
  LinearLayout rc=card(root);rc.setBackground(bg(GG,16));pad(rc,14,10);
  LinearLayout r=row(rc);left(r,"分析范围",16,WW);TextView sb=tap(r,"⚙ 设置",WW,this::settingsSheet);sb.setTextSize(13);sb.setBackground(bg(0x33000000,12));
  String rt=!batch.isEmpty()?"批次 · "+batch:from.isEmpty()?"最近成功查询":from+" 至 "+to;
  TextView rr=tap(rc,rt+"  ›",WW,this::range);rr.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);rr.setTextSize(15);
  txt(rc,"对比 "+shops.size()+" 家店铺 · 差价阈值 "+price(p.getLong("gap14:",0))+" · "+(stale?"含过期价格":"不含过期价格"),12,WW);

  LinearLayout hh=row(root);left(hh,"价格概况",18,II);
  TextView basis=tap(hh,"涨跌基准："+refName()+" ﹀",GG,()->m.choose("与哪次价格比较",refs,i->{if(i==3)date("选择对比日期",LocalDate.now().minusDays(1),d->{custom=d.toString();ref=3;refresh();});else{ref=i;refresh();}}));basis.setTextSize(13);
  int[] cnt=new int[9];for(Item x:items)for(int k=0;k<9;k++)if(x.accepts(k))cnt[k]++;
  LinearLayout gc=card(root);
  int[] order={8,5,1,2,3,4,6,7};
  for(int i=0;i<8;i+=2){LinearLayout tr=row(gc);for(int j=0;j<2;j++){final int k=order[i+j];TextView v=new TextView(a);v.setText(statuses[k]+"  "+cnt[k]+" 件");v.setTextSize(14);v.setTypeface(null,1);v.setGravity(Gravity.CENTER);v.setMinHeight(dp(52));v.setTextColor(colors[k]);v.setBackground(bg(filter==k?LL:0xfff6faf8,12));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(4),dp(4),dp(4),dp(4));v.setLayoutParams(lp);v.setOnClickListener(x->{filter=filter==k?0:k;refresh();});tr.addView(v);}}
  txt(gc,"涨跌按商品计，多店涨跌方向不同时两项都会计入。",12,SS);

  List<Item> vis=new ArrayList<Item>();for(Item x:items)if(x.accepts(filter))vis.add(x);
  int fc=0;for(int i=1;i<values.length;i++)if(!values[i].isEmpty())fc++;if(!brand.isEmpty())fc++;if(!category.isEmpty())fc++;if(!group.isEmpty())fc++;

  LinearLayout tools=row(root);
  TextView f=tap(tools,"筛选"+(fc>0?" "+fc:"")+" ﹀",fc>0?GG:II,this::filters);f.setTextSize(13);f.setBackground(bg(fc>0?0xffd8efe5:LL,10));flex(f);
  TextView so=tap(tools,"排序："+sorts[sort]+" ﹀",II,()->m.choose("排序",sorts,i->{sort=i;refresh();}));so.setTextSize(13);so.setBackground(bg(LL,10));flex(so);
  final String[] vn={"精简列表","商品卡片","横向表格"};
  TextView vi=tap(tools,"视图："+vn[Math.max(0,Math.min(2,style))]+" ﹀",II,()->m.choose("视图",vn,i->style(i)));vi.setTextSize(13);vi.setBackground(bg(LL,10));flex(vi);
  TextView tl=tap(tools,"工具 ﹀",GG,this::toolsSheet);tl.setTextSize(13);tl.setBackground(bg(LL,10));

  txt(root,statuses[filter]+" · "+vis.size()+" 件",17,II);
  txt(root,"差价 = 对方价 − 我的当前价。点击商品查看明细和走势。",12,SS);
  if(vis.isEmpty()){txt(root,"暂无符合条件的商品，请检查商品库、店铺和筛选条件。",15,SS);return;}
  int max=Math.max(0,(vis.size()-1)/30);page=Math.min(page,max);List<Item> part=vis.subList(page*30,Math.min(vis.size(),page*30+30));
  if(style==2)table(part);else for(Item x:part)renderCard(x);
  if(max>0){LinearLayout pg=row(root);TextView pv=tap(pg,"上一页",GG,()->{page=Math.max(0,page-1);a.render();a.sc.scrollTo(0,0);});pv.setBackground(bg(LL,10));flex(pv);TextView ind=txt(pg,(page+1)+" / "+(max+1),13,SS);ind.setGravity(17);flex(ind);ind.setGravity(17);TextView nx=tap(pg,"下一页",GG,()->{page=Math.min(max,page+1);a.render();a.sc.scrollTo(0,0);});nx.setBackground(bg(LL,10));flex(nx);}
 }

 void renderCard(final Item x){
  final LinearLayout c=card(root);
  LinearLayout r1=row(c);TextView nm=left(r1,x.name,16,II);nm.setMaxLines(2);nm.setEllipsize(TextUtils.TruncateAt.END);txt(r1,"¥"+price(x.own),16,GG);
  txt(c,summary(x),13,colors[x.kind]);
  final LinearLayout extra=new LinearLayout(a);extra.setOrientation(1);c.addView(extra,-1,-2);
  for(Quote q:x.quotes)txt(extra,q.shop+"\n"+detail(q),13,q.valid?II:SS);
  TextView g=tap(extra,"查看价格走势 ›",GG,()->graph(x));g.setGravity(Gravity.END);
  if(style==0)extra.setVisibility(View.GONE);
  c.setOnClickListener(v->extra.setVisibility(extra.getVisibility()==0?View.GONE:View.VISIBLE));
 }

 void settingsSheet(){
  final LinearLayout l=m.form();
  LinearLayout r1=row(l);pad(r1,0,6);left(r1,"对比店铺",15,II);txt(r1,shops.size()+" 家 ›",14,GG);
  LinearLayout r2=row(l);pad(r2,0,6);left(r2,"差价阈值",15,II);txt(r2,"按分组设置 ›",14,GG);
  LinearLayout r3=row(l);pad(r3,0,6);left(r3,"包含已过期价格",15,II);
  final Switch sw=new Switch(a);sw.setChecked(stale);r3.addView(sw);
  txt(l,"差价绝对值不超过阈值视为持平；分组留空继承全局。",12,SS);
  final AlertDialog d=sheet("分析设置",l,"关闭");
  d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{d.dismiss();a.render();});
  r1.setOnClickListener(v->{d.dismiss();stores();});
  r2.setOnClickListener(v->{d.dismiss();threshold();});
  sw.setOnCheckedChangeListener((v,b)->{stale=b;a.render();});
 }

 void toolsSheet(){
  final LinearLayout l=m.form();
  final AlertDialog[] hold=new AlertDialog[1];
  String[] ops={"多店对比","价格走势","常用方案","重置筛选与排序"};
  for(int i=0;i<ops.length;i++){final int k=i;if(i>0){View dv=new View(a);dv.setBackgroundColor(0xffe1ebe6);l.addView(dv,-1,1);}TextView v=txt(l,ops[i],i==3?RR:II,15);v.setMinHeight(dp(46));pad(v,6,6);v.setOnClickListener(x->{if(hold[0]!=null)hold[0].dismiss();if(k==0)style(2);else if(k==1)pickChart();else if(k==2)presets();else{reset();refresh();}});}
  hold[0]=sheet("工具",l,"关闭");
 }
}
