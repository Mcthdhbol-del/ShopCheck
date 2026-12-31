package local.shopcheck;
import android.view.*;
import android.widget.*;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import java.util.*;
final class Panel{
 final Reader a;
 final WindowManager wm;
 final WindowManager.LayoutParams p;
 final LinearLayout box,body,actions;final android.content.SharedPreferences prefs;final GradientDrawable bg=new GradientDrawable();
 final TextView title,meta,pause;
 final ProgressBar bar;
 final long start=SystemClock.elapsedRealtime();
 boolean open=false;
 int dp(int n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
 TextView text(LinearLayout parent,int size,int color){
  TextView t=new TextView(a);t.setTextSize(size);t.setShadowLayer(dp(3),0,1,0xff06241c);t.setTypeface(null,1);t.setTextColor(color);t.setPadding(dp(8),dp(5),dp(8),dp(5));parent.addView(t,-1,-2);return t;
 }
 Panel(Reader service){
  a=service;prefs=a.getSharedPreferences("data",0);wm=a.getSystemService(WindowManager.class);
  p=new WindowManager.LayoutParams(dp(228),-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
   WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
  p.gravity=Gravity.TOP|Gravity.LEFT;p.y=a.getResources().getDisplayMetrics().heightPixels/3;p.x=Math.max(dp(8),a.getResources().getDisplayMetrics().widthPixels-p.width-dp(8));
  box=new LinearLayout(a);box.setOrientation(1);box.setPadding(dp(4),dp(3),dp(4),dp(3));
  p.x=prefs.getInt("uxX",p.x);p.y=prefs.getInt("uxY",p.y);bg.setCornerRadius(dp(14));bg.setColor(0xf0193936);box.setBackground(bg);
  title=text(box,13,0xffffffff);title.setMaxLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);
  body=new LinearLayout(a);body.setOrientation(1);box.addView(body,-1,-2);
  bar=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);bar.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff76eed1));box.addView(bar,-1,dp(6));
  meta=text(body,12,0xffdbf6ee);
  actions=new LinearLayout(a);box.addView(actions,-1,-2);
  pause=text(actions,14,0xff70f5ce);TextView stop=text(actions,14,0xffffb8a8);
  for(TextView t:new TextView[]{pause,stop}){t.setGravity(Gravity.CENTER);t.setLayoutParams(new LinearLayout.LayoutParams(0,dp(44),1));}
  pause.setText("暂停");stop.setText("停止");stop.setOnClickListener(v->{if(stop.getText().equals("确认停止"))a.finishRun("已停止","手动停止");else{stop.setText("确认停止");stop.postDelayed(()->stop.setText("停止"),4000);}});
  pause.setOnClickListener(v->{a.togglePause();stop.setText("停止");refresh();});
  title.setOnClickListener(v->{open=!open;refresh();});
  title.setOnTouchListener(new View.OnTouchListener(){
   float x,y;int sx,sy;boolean moved;
   public boolean onTouch(View v,MotionEvent e){
    float dx=e.getRawX()-x,dy=e.getRawY()-y;
    switch(e.getActionMasked()){
     case MotionEvent.ACTION_DOWN:x=e.getRawX();y=e.getRawY();sx=p.x;sy=p.y;moved=false;break;
     case MotionEvent.ACTION_MOVE:if(Math.abs(dx)+Math.abs(dy)>dp(7))moved=true;
      if(moved){p.x=sx+(int)dx;p.y=sy+(int)dy;fit();}break;
     case MotionEvent.ACTION_UP:if(!moved)v.performClick();else prefs.edit().putInt("uxX",p.x).putInt("uxY",p.y).apply();break;
    }return true;
   }
  });
  body.setVisibility(View.GONE);wm.addView(box,p);box.post(this::fit);clock.run();
 }
 int moves=0;
 boolean avoid(android.graphics.Rect area){
  if(!box.isShown()||box.getWidth()==0)return false;
  int[] xy=new int[2];box.getLocationOnScreen(xy);
  int bw=box.getWidth(),bh=box.getHeight(),gap=dp(10);
  area=new android.graphics.Rect(area);area.inset(-gap,-gap);
  if(!area.intersects(xy[0],xy[1],xy[0]+bw,xy[1]+bh)){moves=0;return false;}
  android.util.DisplayMetrics m=a.getResources().getDisplayMetrics();
  int dx=xy[0]-p.x,dy=xy[1]-p.y;
  int[] place=Core.freeSpot(m.widthPixels,m.heightPixels-dp(60)+dy,bw,bh,gap,area.left,area.top,area.right,area.bottom);
  if(place!=null&&moves++<2){
   p.x=place[0]-dx;p.y=place[1]-dy;fit();
  }else{
   moves=0;box.setVisibility(View.INVISIBLE);
   a.h.postDelayed(()->{if(box.isAttachedToWindow()){box.setVisibility(View.VISIBLE);fit();}},1450);
  }
  return true;
 }
 void fit(){
  if(!box.isAttachedToWindow())return;
  android.util.DisplayMetrics m=a.getResources().getDisplayMetrics();
  p.x=Math.max(0,Math.min(p.x,m.widthPixels-p.width));p.y=Math.max(0,Math.min(p.y,m.heightPixels-box.getHeight()-dp(60)));
  wm.updateViewLayout(box,p);
 }
 final Runnable clock=new Runnable(){public void run(){if(a.busy){refresh();a.h.postDelayed(this,1000);}}};
 void refresh(){
  int alpha=prefs.getInt(open?"uxAlpha1":"uxAlpha0",open?45:55);
  bg.setColor(((100-alpha)*255/100<<24)|0x003e33);actions.setVisibility(open?0:8);
  int width=Math.min(dp(open?296:218),a.getResources().getDisplayMetrics().widthPixels-dp(12));if(p.width!=width){p.width=width;box.post(this::fit);}
  bar.setVisibility(View.VISIBLE);pause.setText(a.paused?"继续":"暂停");
  if(a.listing!=null){
   ListRun l=a.listing;
   if(l.jobs!=null&&!l.jobs.list){
    int n=0,ok=0,rev=0,fail=0;String next="";
    for(String[] x:l.jobs.records)if(x[2].equals(l.shop)){n++;if(x[13].equals("未执行")){if(next.isEmpty()||a.row==x)next=x[6];}else if(Batch.kind(x)==1)ok++;else if(Batch.kind(x)==2)rev++;else fail++;}
    int done=ok+rev+fail;String progress=done+"/"+n+"   "+(100*done/Math.max(1,n))+"%";
    bar.setMax(Math.max(1,n));bar.setProgress(done,true);
    String stage=l.named?next:l.message;
    title.setText((open?"︿ ":"﹀ ")+(a.paused?"已暂停 ":"")+(open?l.shop:"店 "+(l.pos+1)+"/"+l.stores.size()+"  "+progress+"\n"+stage));
    body.setVisibility(open?0:8);
    if(open)meta.setText("店 "+(l.pos+1)+"/"+l.stores.size()+"  ·  "+progress+"\n"+stage+"\n已命中 "+ok+"   待复核 "+rev+"   未找到 "+fail);
    box.post(this::fit);return;
   }
   bar.setVisibility(open?0:8);
   if(l.named){int done=0;String next="";for(String[] x:a.results)if(!x[13].equals("未执行"))done++;else if(next.isEmpty()||a.row==x)next=x[6];l.message=done+"/"+a.results.size()+"\n"+next;}
   String where=l.named||l.targets.isEmpty()?"":" 栏 "+(l.index+1)+"/"+l.targets.size()+"\n";
   title.setText((open?"▴ ":"▾ ")+(a.paused?"暂停 ":"")+"店 "+(l.pos+1)+"/"+l.stores.size()+where+" · "+l.message);
   body.setVisibility(open?View.VISIBLE:View.GONE);
   if(open){
    bar.setMax(Math.max(1,l.targets.size()));bar.setProgress(l.index);
    meta.setText(l.shop+"\n"+l.message+"\n本店 "+(l.items.data.size()-l.shopStart)+" 件 · 共 "+l.items.data.size()+" 件\n跨栏合并 "+l.items.merges+" 次");
    pause.setText(a.paused?"继续":"暂停");box.post(this::fit);
   }
   return;
  }
  int done=0,ok=0,review=0,total=a.results.size();List<String[]> list=new ArrayList<>();
  for(int i=0;i<total;i++){
   String status=a.results.get(i)[13];String[] r=Main.rules.get(i);
   if(!status.equals("未执行"))done++;else if(r[5].equals(a.group))list.add(r);
   if(status.startsWith("标题"))ok++;if(status.equals("需人工复核"))review++;
  }
  String[] stages={"打开综合搜索框","清空旧搜索词","提交门店搜索","核对门店及分类","输入品牌","提交店内搜索","核对商品","选择门店","读取售价","返回商品列表","返回分类页","等待店内结果","切换门店","核对空框并输入店名"};
  String action=stages[a.stage];if(a.stage==7)action=a.tried>=Core.STORE_LIMIT?"已核对 3 家":"打开第 "+(a.tried+1)+"/3 家";
  if(a.stage==3&&!a.confirmed)action="核对店名 "+a.tried+"/3";
  String name=action,upc="";
  if(a.stage==8){name=a.row[6];upc=a.row[5];}
  else if(!list.isEmpty()){
   name=list.size()==1?list.get(0)[1]:a.group+" · "+list.size()+" 款";
   for(String[] r:list)upc+=(upc.isEmpty()?"":"\n")+r[0]+" "+r[6];
  }else if(!a.group.isEmpty())name=a.group+" · "+action;
  title.setText((open?"▴ ":"▾ ")+"店"+(a.shopIndex+1)+"/"+Main.shops.size()+" · "+done+"/"+total+"  "+(a.paused?"暂停 · ":"")+name);
  body.setVisibility(open?View.VISIBLE:View.GONE);
  if(open){
   long sec=(SystemClock.elapsedRealtime()-start)/1000;bar.setMax(a.all.size());bar.setProgress(a.shopIndex*total+done);
   meta.setText("总进度 "+(a.shopIndex*total+done)+"/"+a.all.size()+"\n"+Main.shop[0]+"\n"+action+(upc.isEmpty()?"":"\n"+upc)+"\n命中 "+ok+"   待复核 "+review+"   "+String.format(Locale.ROOT,"%02d:%02d",sec/60,sec%60));
   meta.setMaxLines(12);meta.setEllipsize(android.text.TextUtils.TruncateAt.END);
   pause.setText(a.paused?"继续":"暂停");box.post(this::fit);
  }
 }
 void close(){if(box.getParent()!=null)wm.removeViewImmediate(box);}
}

