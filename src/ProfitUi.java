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
import static local.shopcheck.Goods.*;

class ProfitUi extends Profit{
 static final int GG=0xff116455,II=0xff142321,SS=0xff596b66,WW=-1,LL=0xffdaf3e9,OO=0xffad6100,RR=0xffc43332;
 LinearLayout root;
 ProfitUi(Main x){super(x);}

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
 AlertDialog sheet(String title,LinearLayout l,String ok){ScrollView sc=new ScrollView(a);sc.addView(l);AlertDialog dlg=new AlertDialog.Builder(a).setTitle(title).setView(sc).setPositiveButton(ok,null).setNegativeButton("取消",null).show();bottom(dlg);if(p.getBoolean("private143",false)){dialogs.add(dlg);dlg.setOnDismissListener(x->dialogs.remove(dlg));}return dlg;}
 void metric(LinearLayout l,String name,String val,int color){LinearLayout x=col(l);flex(x);x.setGravity(17);txt(x,name,12,SS);txt(x,val,17,color);}

 void show(){
  if(locked()){a.button("验证后查看成本与利润",true,v->open());a.button("返回价格分析",false,v->{active=false;a.render();});return;}
  root=a.box;
  LinearLayout h=row(root);tap(h,"‹  ",II,()->{active=false;a.render();}).setTextSize(28);left(h,"成本与定价",22,II);
  TextView pv=tap(h,p.getBoolean("private143",false)?"隐私已开":"隐私关闭",GG,()->{boolean on=p.getBoolean("private143",false);u.confirm(on?"关闭成本与利润的锁屏验证？":"开启后，离开应用会隐藏成本与利润。备份文件不加密，请妥善保管。",()->auth(()->{p.edit().putBoolean("private143",!on).apply();a.render();}));});pv.setTextSize(13);
  TextView gear=tap(h," ⚙ ",II,this::settingsSheet);gear.setTextSize(20);
  txt(root,"沿用价格分析范围。建议价取竞店参考、最低售价、利润保护价的最高值。仅修改本机商品库。",13,SS);
  if(p.contains("undo143")){TextView un=txt(root,"撤销上次批量调价",14,RR);un.setMinHeight(dp(40));un.setOnClickListener(v->undo());}
  u.search(q,s->{if(!q.equals(s)){q=s;paint();}});
  body=new LinearLayout(a);body.setOrientation(1);root.addView(body,-1,-2);
  paint();
 }

 @Override void paint(){
  body.removeAllViews();current.clear();for(Item x:ui.items)if((x.name+x.code).contains(q))current.add(x);
  int chosenCount=0;for(Item x:current)if(chosen.contains(ui.own.get(x).uid))chosenCount++;
  final LinearLayout foot=a.upc.foot;foot.removeAllViews();pad(foot,12,4);
  LinearLayout fr=row(foot);TextView fc=txt(fr,"已选 "+chosenCount+" 件",14,II);flex(fc);
  TextView pb=tap(fr,"预览调价",WW,this::preview);pb.setBackground(bg(GG,12));pb.setTypeface(null,1);pb.setMinHeight(dp(46));LinearLayout.LayoutParams plp=new LinearLayout.LayoutParams(0,-2,1);plp.setMargins(dp(3),dp(4),dp(3),dp(4));fr.updateViewLayout(pb,plp);

  LinearLayout bar=row(body);left(bar,"商品列表",15,II);txt(bar,"共 "+current.size()+" 件",13,SS);
  if(current.isEmpty()){txt(body,"当前范围没有商品，请查看商品库或调整价格分析筛选。",14,SS);return;}
  for(final Item x:current){
   final Row r=ui.own.get(x);Pricing b=calc(x);LinearLayout c=card(body);
   LinearLayout r1=row(c);final CheckBox cb=new CheckBox(a);cb.setChecked(chosen.contains(r.uid));r1.addView(cb);
   TextView nm=left(r1,x.name,15,II);nm.setMaxLines(2);nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
   cb.setOnClickListener(v->{if(cb.isChecked())chosen.add(r.uid);else chosen.remove(r.uid);paint();});
   txt(c,x.code+"   ·   "+r.brand(),12,SS);
   LinearLayout nums=row(c);metric(nums,"现价",price(x.own),II);metric(nums,"成本",price(b.cost),II);metric(nums,"预估利润",price(b.profit(x.own)),GG);
   txt(c,"毛利 "+price(b.cost<0||x.own<0?NONE:x.own-b.cost)+"   毛利率 "+b.margin(x.own),13,II);
   txt(c,"建议售价 "+price(b.suggest)+"   "+b.reason,15,GG);
   txt(c,refs[b.ref]+"调整后 "+price(b.competition)+" · 利润保护价 "+price(b.protect)+" · 底价 "+price(b.floor),12,SS);
   LinearLayout ops=row(c);
   TextView e1=tap(ops,"填写成本",GG,()->edit(r));e1.setTextSize(13);e1.setBackground(bg(LL,10));flex(e1);
   TextView e2=tap(ops,"单品策略",GG,()->setup("row:"+r.uid,r.v(NAME)));e2.setTextSize(13);e2.setBackground(bg(LL,10));flex(e2);
   TextView e3=tap(ops,"历史走势",GG,()->history(r));e3.setTextSize(13);e3.setBackground(bg(LL,10));flex(e3);
  }
 }

 @Override void preview(){
  final List<Row> rows=new ArrayList<Row>();final List<String> prices=new ArrayList<String>();final LinearLayout l=m.form();int skipped=0;
  for(Item x:current){Row r=ui.own.get(x);if(!chosen.contains(r.uid))continue;Pricing b=calc(x);if(b.suggest<0||x.own<0||x.own==b.suggest){skipped++;continue;}
   rows.add(r);prices.add(price(b.suggest));
   txt(l,x.name,15,II);txt(l,"售价 "+price(x.own)+" → "+price(b.suggest)+"   差价 "+signed(b.suggest-x.own),14,II);
   txt(l,"利润 "+price(b.profit(x.own))+" → "+price(b.profit(b.suggest))+"   · "+b.reason,13,SS);
  }
  if(rows.isEmpty()){a.msg("请勾选有有效建议且需要改价的商品");return;}
  txt(l,"仅修改本机商品库，不改美团实际售价。",13,OO);
  final String title="调价预览 · 调价 "+rows.size()+" 件 · 跳过 "+skipped+" 件";
  final AlertDialog d=sheet(title,l,"确认改价（"+rows.size()+" 件）");
  d.setOnDismissListener(null);
  d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   d.dismiss();
   u.confirm("确认仅修改本地商品库的 "+rows.size()+" 个价格？将替换上一次撤销记录。",()->{
    if(locked()||m.locked){a.msg("请重新验证");return;}
    JSONArray old=new JSONArray();for(int i=0;i<rows.size();i++){Row r=rows.get(i);old.put(new JSONArray().put(r.uid).put(r.v(PRICE)).put(prices.get(i)).put(r.dirty.contains(PRICE)));r.put(PRICE,prices.get(i));r.dirty.add(PRICE);}
    p.edit().putString("undo143",old.toString()).apply();chosen.clear();m.save("建议价批量修改");refresh();
   });
  });
 }
 void settingsSheet(){
  final LinearLayout l=m.form();
  final AlertDialog[] hold=new AlertDialog[1];
  String[] ops={"成本导入","定价策略（全局 / 按分组）","报表导出"};
  for(int i=0;i<ops.length;i++){final int k=i;if(i>0){View dv=new View(a);dv.setBackgroundColor(0xffe1ebe6);l.addView(dv,-1,1);}TextView v=txt(l,ops[i],15,II);v.setMinHeight(dp(46));pad(v,6,6);v.setOnClickListener(x->{if(hold[0]!=null)hold[0].dismiss();if(k==0)costImport();else if(k==1)policyScope();else reports();});}
  hold[0]=sheet("成本与定价 · 设置",l,"关闭");
 }
 void costImport(){
  final LinearLayout l=m.form();final AlertDialog[] hold=new AlertDialog[1];
  String[] ops={"导入商品表或成本表","导出成本模板"};
  for(int i=0;i<ops.length;i++){final int k=i;if(i>0){View dv=new View(a);dv.setBackgroundColor(0xffe1ebe6);l.addView(dv,-1,1);}TextView v=txt(l,ops[i],15,II);v.setMinHeight(dp(46));pad(v,6,6);v.setOnClickListener(x->{if(hold[0]!=null)hold[0].dismiss();if(k==0)a.pick(44);else template();});}
  hold[0]=sheet("按 UPC 读取首张表的成本列",l,"关闭");
 }
 void policyScope(){
  final LinearLayout l=m.form();final AlertDialog[] hold=new AlertDialog[1];
  String[] ops={"全局","按分组"};
  for(int i=0;i<ops.length;i++){final int k=i;if(i>0){View dv=new View(a);dv.setBackgroundColor(0xffe1ebe6);l.addView(dv,-1,1);}TextView v=txt(l,ops[i],15,II);v.setMinHeight(dp(46));pad(v,6,6);v.setOnClickListener(x->{if(hold[0]!=null)hold[0].dismiss();if(k==0)setup("global","全局");else{String[] gg=Arrays.copyOfRange(m.groups(),1,m.groups().length);m.choose("选择分组",gg,j->setup("group:"+gg[j],gg[j]));}});}
  hold[0]=sheet("选择定价策略作用范围",l,"关闭");
 }
}
