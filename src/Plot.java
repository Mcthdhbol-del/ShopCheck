package local.shopcheck;
import android.app.*;
import android.view.*;
import android.widget.*;
import android.graphics.Canvas;
import android.graphics.Paint;
import java.time.*;
import java.util.*;
import static local.shopcheck.Market.*;
final class Plot extends View {
 final Analysis ui;final Main a;final Goods.Row row;
 long start,end,own;
 boolean historical;
 int[] colors={0xff495769,0xff087c63,0xffbd572a,0xff574cc7,0xff0679a7,0xffa03669,0xff976000};
 List<String> names=new ArrayList<>();List<Series> all=new ArrayList<>();List<CheckBox> visible=new ArrayList<>();
 List<List<Point>> lines=new ArrayList<>();List<float[]> dots=new ArrayList<>();
 TextView note,range;LinearLayout stats;Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
 Plot(Analysis u,Goods.Row r){
  super(u.a);ui=u;a=u.a;row=r;own=cents(r.v(Goods.PRICE));names.add("我的商品");all.add(u.data("my14:"+r.uid));
  for(String s:u.shops){names.add(s);all.add(u.data(Analysis.key(s,r)));}
  setBackgroundColor(0xfff6faf9);setClickable(true);
 }
 void show(){
  LinearLayout l=ui.m.form();range=Review.label(a,l,"",14,ui.green);
  LinearLayout bar=new LinearLayout(a);l.addView(bar);
  for(int n:new int[]{7,30,90})ui.action(bar,n+"天",false,()->period(LocalDate.now().minusDays(n-1),LocalDate.now()));
  ui.action(bar,"自选",false,()->ui.dates(this::period));
  CheckBox history=a.tasks.box(l,"我的历史售价（关闭显示当前参考线）",false);
  history.setOnCheckedChangeListener((v,on)->{historical=on;update();});
  l.addView(this,new LinearLayout.LayoutParams(-1,a.dp(226)));note=Review.label(a,l,"",14,ui.ink);
  for(int i=0;i<names.size();i++){
   CheckBox c=a.tasks.box(l,names.get(i),true);c.setTextColor(colors[i%colors.length]);visible.add(c);
   c.setOnCheckedChangeListener((v,on)->update());
  }
  stats=new LinearLayout(a);stats.setOrientation(1);l.addView(stats);
  if(!ui.from.isEmpty())period(LocalDate.parse(ui.from),LocalDate.parse(ui.to));else period(LocalDate.now().minusDays(29),LocalDate.now());
  ScrollView scroll=new ScrollView(a);scroll.addView(l);
  AlertDialog d=new AlertDialog.Builder(a).setTitle(row.v(Goods.NAME)).setView(scroll).setPositiveButton("关闭",null).show();
  d.getWindow().setLayout(-1,-2);
 }
 void period(LocalDate s,LocalDate e){start=day(s);end=Math.min(Flow.now(),day(e.plusDays(1))-1);range.setText(s+" 至 "+e);update();}
 void update(){
  lines.clear();dots.clear();stats.removeAllViews();int count=0;
  for(int i=0;i<names.size();i++){
   List<Point> pts=new ArrayList<>();lines.add(pts);if(!visible.get(i).isChecked())continue;
   if(i==0&&!historical){if(own!=NONE)Review.label(a,stats,"我的当前价  ¥"+price(own),14,colors[0]);continue;}
   pts.addAll(all.get(i).subMap(start,true,end,true).values());count+=pts.size();
   String s=names.get(i)+" · "+pts.size()+" 个记录点";
   if(!pts.isEmpty()){
    LongSummaryStatistics st=pts.stream().mapToLong(v->v.value).summaryStatistics();
    s+="\n最高 "+price(st.getMax())+"   最低 "+price(st.getMin())+"   均价 "+price(Math.round(st.getAverage()));
   }
   Review.label(a,stats,s,14,colors[i%colors.length]);
  }
  note.setText(count==0?"该时段暂无历史节点":"点击圆点看时间和价格。均价按可用记录点计算。");invalidate();
 }
 int dp(int n){return a.dp(n);}
 protected void onDraw(Canvas canvas){
  super.onDraw(canvas);dots.clear();long lo=Long.MAX_VALUE,hi=0;boolean base=visible.get(0).isChecked()&&!historical&&own!=NONE;
  if(base)lo=hi=own;
  for(List<Point> pts:lines)for(Point p:pts){lo=Math.min(lo,p.value);hi=Math.max(hi,p.value);}
  if(lo==Long.MAX_VALUE)return;
  if(lo==hi){lo=Math.max(0,lo-100);hi+=100;}
  float left=dp(56),right=getWidth()-dp(10),top=dp(16),bottom=getHeight()-dp(28);
  pen.setTextSize(dp(10));pen.setStrokeWidth(dp(1));
  for(int i=0;i<=4;i++){
   float y=bottom-(bottom-top)*i/4;pen.setColor(0xffd6e3df);canvas.drawLine(left,y,right,y,pen);
   pen.setColor(ui.muted);canvas.drawText(price(lo+Math.round((hi-lo)*i/4d)),dp(2),y+dp(4),pen);
  }
  canvas.drawText(Flow.time(start).substring(5,10),left,bottom+dp(18),pen);
  canvas.drawText(Flow.time(end).substring(5,10),right-dp(35),bottom+dp(18),pen);
  pen.setStrokeWidth(dp(2));if(base){pen.setColor(colors[0]);float y=bottom-(bottom-top)*(own-lo)/(hi-lo);for(float x=left;x<right;x+=dp(9))canvas.drawLine(x,y,Math.min(x+dp(5),right),y,pen);}
  for(int i=0;i<lines.size();i++){
   float px=0,py=0;int j=0;pen.setColor(colors[i%colors.length]);
   for(Point p:lines.get(i)){
    float x=left+(right-left)*(p.time-start)/Math.max(1,end-start),y=bottom-(bottom-top)*(p.value-lo)/(hi-lo);
    if(j>0)canvas.drawLine(px,py,x,y,pen);canvas.drawCircle(x,y,dp(4),pen);dots.add(new float[]{x,y,i,j++});px=x;py=y;
   }
  }
 }
 public boolean onTouchEvent(MotionEvent event){
  if(event.getAction()==MotionEvent.ACTION_UP){
   performClick();double best=dp(25);float[] chosen=null;
   for(float[] d:dots){double dist=Math.hypot(event.getX()-d[0],event.getY()-d[1]);if(dist<best){best=dist;chosen=d;}}
   if(chosen!=null){int i=(int)chosen[2];Point p=lines.get(i).get((int)chosen[3]);note.setText(names.get(i)+"  ¥"+price(p.value)+"\n"+Flow.time(p.time).replace("T"," ")+" · "+p.source);}
  }return true;
 }
 public boolean performClick(){super.performClick();return true;}
}
