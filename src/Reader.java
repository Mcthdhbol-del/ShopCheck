package local.shopcheck;
import android.graphics.Rect;
import android.graphics.Path;
import android.accessibilityservice.GestureDescription;
import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.*;
import android.os.*;
import android.widget.Toast;
import java.util.*;
import java.util.regex.*;
public class Reader extends AccessibilityService {
 static Reader instance;static boolean busy;
 Handler h=new Handler(Looper.getMainLooper());
 int stage;long until;String[] row;
 List<AccessibilityNodeInfo> nodes=new ArrayList<>();
 String submitted=""; String page;boolean entered;
 protected void onServiceConnected(){
  android.accessibilityservice.AccessibilityServiceInfo info=getServiceInfo();
  if(info!=null){info.flags|=android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;setServiceInfo(info);}
  instance=this;
 }
 public void onAccessibilityEvent(AccessibilityEvent e){}
 public void onInterrupt(){finishRun("任务中断","服务中断");}
 public void onDestroy(){onInterrupt();instance=null;super.onDestroy();}
 List<String[]> results;Set<String> visited=new HashSet<>();String group;boolean confirmed;
 boolean searching;Set<String> searched=new HashSet<>();
 int index; long batchId;int sideSteps;
 Map<String,Integer> misses=new HashMap<>();
 int shopIndex;
 List<String[]> all;
 ListRun listing;
 List<String[]> rules(){return listing!=null&&listing.named?listing.jobs.rules.get(listing.shop):Main.rules;}
 void startLists(List<String[]> plan,boolean fetch){startLists(plan,fetch,null);}
 void startLists(List<String[]> plan,boolean fetch,Tasks.Plan jobs){
  if(busy||plan.isEmpty())return;
  retries.clear();paused=entered=false;stage=0;listing=new ListRun(this,plan,fetch);listing.jobs=jobs;listing.select();busy=true;
  try{panel=new Panel(this);next(0);}catch(Exception ex){finishRun("启动失败","进度窗不可用");}
 }
 boolean checkpoint(){
  if(listing!=null){listing.save();return true;}
  android.content.SharedPreferences.Editor e=getSharedPreferences("data",0).edit();
  for(int i=0;i<all.size();i++)e.putString("r:"+(batchId+i),String.join("\ue001",all.get(i)));
  if(Core.remaining(all)>=0)e.putLong("resumeId",batchId).putString("plan",Main.plan());else e.remove("resumeId").remove("plan");
  return e.remove("pending").commit();
 }
 void use(int i){index=i;row=results.get(i);Main.rule=rules().get(i);}
 Panel panel;boolean paused;int cutoff=Integer.MAX_VALUE;
 Map<String,Integer> categories=new HashMap<>();
 void togglePause(){
  if(!busy)return;
  paused=!paused;h.removeCallbacks(loop);
  if(paused)checkpoint();
  else{until=SystemClock.elapsedRealtime()+12000;h.postDelayed(loop,500);}
 }
 void rememberCategories(){
  categories.clear();if(nodes.isEmpty())return;
  int w=bounds(nodes.get(0)).width();
  for(AccessibilityNodeInfo n:nodes){
   Rect b=bounds(n);String name=Batch.normal(label(n));
   if(b.right<=w*.26&&name.length()>=2&&name.length()<=15)
    categories.put(name,b.centerY());
  }
 }
 int boundary(){
  if(searching||nodes.isEmpty())return Integer.MAX_VALUE;
  int edge=Integer.MAX_VALUE,w=bounds(nodes.get(0)).width(),height=bounds(nodes.get(0)).height();
  for(AccessibilityNodeInfo n:nodes){
   Rect b=bounds(n);String text=Batch.normal(label(n));
   if(b.left<w*.20||b.left>w*.38||b.top<height*.11||b.height()>height*.1||text.length()<2)continue;
   if(Batch.nextSection(group,text,categories))edge=Math.min(edge,b.top);
  }
  return edge;
 }
 int tried,offset,scrollCount,anchorTop,anchorHeight;
 String stableHeader="";
 boolean adjusting;
 void rejectCandidate(){
  if(!performGlobalAction(GLOBAL_ACTION_BACK)){finishRun("查询不完整","未能返回搜索结果");return;}
  stableHeader="";
  next(7);
 }
 void selectShop(int i){
  tried=offset=scrollCount=0;adjusting=false;stableHeader="";
  misses.clear();shopIndex=i;Main.shop=Main.shops.get(i);int n=rules().size();
  results=all.subList(i*n,(i+1)*n);
  categories.clear();turns=sideSteps=0;last=pending=submitted=group="";
  searching=confirmed=false;searched.clear();visited.clear();cutoff=Integer.MAX_VALUE;
  for(String[] rule:rules())visited.add(rule[5]);
  for(int j=0;j<n;j++)if(results.get(j)[13].equals("未执行"))visited.remove(rules().get(j)[5]);
  use(Math.max(0,Core.remaining(results)));
 }
 void begin(boolean resume){
  android.content.SharedPreferences prefs=getSharedPreferences("data",0);
  batchId=resume?prefs.getLong("resumeId",0):System.currentTimeMillis();
  all=new ArrayList<>();
  for(String[] s:Main.shops)for(String[] r:rules()){
   Main.shop=s;Main.rule=r;String[] a=Main.fresh("批次 "+batchId);a[13]="未执行";a[14]="店内码 "+r[10];
   if(resume){
    String[] old=prefs.getString("r:"+(batchId+all.size()),"").split("\ue001",-1);
    if(old.length!=a.length||!old[2].equals(s[0])||!old[5].equals(r[0])){Toast.makeText(this,"进度已失效，请重新开始",1).show();return;}
    if(!old[13].equals("未执行"))a=old;
   }
   all.add(a);
  }
  int pos=Core.remaining(all);if(pos<0)return;
  paused=entered=false;busy=true;stage=0;selectShop(pos/rules().size());
  prefs.edit().remove("lastStop").apply();
  if(!checkpoint()){finishRun("保存失败","无法建立批次");return;}try{panel=new Panel(this);}catch(Exception e){finishRun("启动失败","无法创建进度窗");return;}next(0);
 }
 void next(int s){stage=s;if(panel!=null)panel.refresh();until=SystemClock.elapsedRealtime()+12000;h.postDelayed(loop,1500);}
 void finishRun(String status,String why){
  if(!busy)return;
  if(listing!=null){
   if(listing.named&&status.equals("批次结束")){listing.completeNamed();return;}
   busy=false;paused=false;h.removeCallbacksAndMessages(null);if(panel!=null){panel.close();panel=null;}
   listing.finish(status,why);listing=null;nodes.clear();page="";
   if(status.equals("批次结束"))try{startActivity(new android.content.Intent(this,Main.class).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK|android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP|android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP));}catch(Exception ignored){}
   Toast.makeText(this,status+" · "+why,Toast.LENGTH_LONG).show();return;
  }
  if(stage==6&&status.equals("需人工复核")){record(status,why);next(6);return;}
  if(status.equals("批次结束")){
   for(String[] a:results)if(a[13].equals("未执行")){a[13]="未发现分类";a[14]+=" · "+why;}
   int pos=Core.remaining(all);
   if(pos>=0){
    if(!checkpoint()){finishRun("保存失败","切换门店前写入失败");return;}
    selectShop(pos/rules().size());
    if(stage==7){next(12);return;}
    if(performGlobalAction(GLOBAL_ACTION_BACK)){next(12);return;}
    status="切换门店失败";why="请回美团首页后续查";
   }else why="共 "+Main.shops.size()+" 家门店，"+all.size()+" 条记录";
  }
  busy=false;paused=false;h.removeCallbacksAndMessages(null);if(panel!=null){panel.close();panel=null;}
  getSharedPreferences("data",0).edit().putString("lastStop",status+" · "+why).apply();
  nodes.clear();page="";boolean ok=checkpoint();
  Toast.makeText(this,ok?status+"，请返回门店核对查看记录":"保存失败",Toast.LENGTH_LONG).show();
 }
 void skipStore(String reason){
  if(listing!=null){listing.nextStore(reason);return;}
  for(String[] a:results)if(a[13].equals("未执行")){a[13]=reason;a[14]=reason;}
  finishRun("批次结束",reason);
 }
 void record(String status,String reason){
  row[13]=status;row[14]="店内码 "+Main.rule[10]+" · "+reason;
  row[1]=java.time.LocalDateTime.now().withNano(0).toString();if(listing!=null)Review.memory(listing.p,row);checkpoint();
 }
 void endGroup(String why){
  for(int i=0;i<results.size();i++)if(rules().get(i)[5].equals(group)&&results.get(i)[13].equals("未执行")){
   use(i);int cause=misses.getOrDefault(Main.rule[0],0);
   boolean partial=why.contains("上限")||why.contains("未读全");
   record(partial?"查询失败":"未匹配",partial?"浏览未完成":cause>0?Batch.causes[cause]:"未找到商品");
  }
  if(searching){searching=false;group="";last="";turns=0;
   if(performGlobalAction(GLOBAL_ACTION_BACK))next(10);else finishRun("查询不完整","未能退出店内搜索");return;}
  visited.add(group);group="";last="";turns=sideSteps;next(3);
 }
 void missingBrand(){
  for(int i=0;i<results.size();i++){
   if(!results.get(i)[13].equals("未执行"))continue;
   String brand=rules().get(i)[5];if(searched.contains(brand))continue;
   for(AccessibilityNodeInfo n:nodes)if(Core.shopSearch(label(n))||Core.shopSearch(n.getHintText())||Core.shopSearch(n.getContentDescription())){
    if(avoid(bounds(n)))return;
    if(!n.isEditable()&&!click(n))continue;
    searched.add(brand);searching=true;group=brand;last="";turns=0;pending="";next(4);return;
   }
   break;
  }
  finishRun("批次结束","未找到品牌分类或店内搜索入口");
 }
 String label(AccessibilityNodeInfo n){
  CharSequence s=n.getText();if(s==null||s.length()==0)s=n.getContentDescription();
  return s==null?"":s.toString().trim();
 }
 void collect(AccessibilityNodeInfo n,int depth,List<AccessibilityNodeInfo> out){
  if(n==null||depth>(stage==7?60:34)||out.size()>=(stage==7?1800:650))return;
  if(n.isVisibleToUser()&&!n.isPassword())out.add(n);
  for(int i=0;i<n.getChildCount();i++)collect(n.getChild(i),depth+1,out);
 }
 String join(List<AccessibilityNodeInfo> arr){
  StringBuilder b=new StringBuilder();for(AccessibilityNodeInfo n:arr){String s=label(n);if(!s.isEmpty())b.append(s).append("\n");}return b.toString();
 }
 String area(AccessibilityNodeInfo n){List<AccessibilityNodeInfo> l=new ArrayList<>();collect(n,0,l);return join(l);}
 boolean avoid(Rect target){
  if(panel==null||!panel.avoid(target))return false;
  until+=300;h.postDelayed(loop,240);return true;
 }
 boolean click(AccessibilityNodeInfo n){
  for(int i=0;n!=null&&i<4;i++,n=n.getParent())if(n.isClickable()&&n.isEnabled())return n.performAction(AccessibilityNodeInfo.ACTION_CLICK);
  return false;
 }
 String find(String p,String s){Matcher m=Pattern.compile(p).matcher(s);return m.find()?m.group():"";}
 void waitPage(){waitPage(stage==4?"未发现店内输入框":stage==5?"未确认商品词或搜索按钮":stage==6?"未识别商品卡片":"未识别到所需页面");}
 Set<String> retries=new HashSet<>();
 void waitPage(String reason){
  if(SystemClock.elapsedRealtime()>until&&listing!=null&&entered&&retries.add(listing.shop+"|"+stage+"|"+group+"|"+reason)){until=SystemClock.elapsedRealtime()+8000;h.postDelayed(loop,750);return;}
  if(SystemClock.elapsedRealtime()>until)finishRun("查询不完整","步骤 "+stage+" "+reason+"，已停止");
  else h.postDelayed(loop,550);
 }
 Runnable loop=()->{if(busy&&!paused)try{tick();}catch(Exception ex){finishRun("页面异常","步骤 "+stage+" 读取失败");}};
 void tick(){
  AccessibilityNodeInfo root=getRootInActiveWindow();
  if(!getSystemService(PowerManager.class).isInteractive()||getSystemService(android.app.KeyguardManager.class).isKeyguardLocked()){finishRun("任务中断","锁屏");return;}
  if(root==null||!Main.pkg.contentEquals(String.valueOf(root.getPackageName()))){
   if(!entered)waitPage();else finishRun("任务中断","已失去美团前台焦点");return;
  }
  entered=true;nodes.clear();collect(root,0,nodes);page=join(nodes);
  if(!find("请按照说明拖动滑块|请完成验证|验证码|滑块|身份核实|安全验证|请求异常|拒绝操作|访问频繁|操作频繁|登录|验证中心",page).isEmpty()){
   finishRun("需要人工处理","登录、验证或异常提示，已停止");return;}
  if(!find("网络异常|加载失败|请重试",page).isEmpty()){
   if(listing!=null&&retries.add("net:"+listing.shop+":"+stage+":"+group+":"+listing.cat)){
    for(AccessibilityNodeInfo n:nodes)if(label(n).matches("重试|点击重试|重新加载")&&n.isClickable()){n.performAction(AccessibilityNodeInfo.ACTION_CLICK);break;}
    until=SystemClock.elapsedRealtime()+12000;h.postDelayed(loop,3500);return;
   }
   finishRun("查询中断","网络异常，已保存进度");return;
  }
  if(listing!=null&&listing.p.getBoolean("smart13",true)&&page.matches("(?s).*(正在加载|加载中|请稍候).*")&&SystemClock.elapsedRealtime()<until){h.postDelayed(loop,600);return;}
  if(stage==14&&listing!=null){listing.tick();return;}
  if(stage==12||stage==0||stage==1||stage==13){
   Rect screen=bounds(root);
   if(screen.isEmpty()||page.contains("全部商品")||page.contains("搜索店内商品")||page.contains("店内搜索")||page.contains("立即购买")||(page.contains("自取")&&page.contains("神券"))){
    waitPage("请返回美团综合首页，再继续上次批次");return;
   }
   AccessibilityNodeInfo input=null;Rect submit=null,prior=null;
   for(AccessibilityNodeInfo n:nodes){
    Rect b=bounds(n);
    if(b.isEmpty()||!screen.contains(b)||b.centerY()>screen.top+screen.height()*.21||b.height()>screen.height()*.12||!n.isEnabled())continue;
    if(n.isEditable()&&!n.isPassword()&&b.width()>screen.width()*.25){
     if(input!=null&&!bounds(input).equals(b)){waitPage("顶部有多个输入框");return;}
     input=n;
    }
    if(label(n).matches("搜索(按钮)?")&&Batch.entryX(screen.width(),b.left-screen.left)>0)submit=b;
    for(String[] shop:Main.shops)if(label(n).equals(shop[1])&&b.centerX()<screen.centerX()+screen.width()*.2)prior=b;
   }
   if(stage==0||stage==12){
    boolean home=Batch.home(page);
    if(!home&&prior==null&&!page.contains("历史搜索")&&!page.contains("热门搜索")&&!(page.contains("综合排序")&&page.contains("团购"))){
     waitPage("未确认综合首页或门店搜索页");return;
    }
    int x,y;
    if(input!=null){Rect b=bounds(input);x=b.left+b.width()/3;y=b.centerY();}
    else if(submit!=null){x=screen.left+Batch.entryX(screen.width(),submit.left-screen.left);y=submit.centerY();}
    else if(prior!=null&&!home){x=prior.centerX();y=prior.centerY();}
    else{waitPage("未定位顶部搜索栏");return;}
    if(avoid(new Rect(screen.left,y-screen.height()/32,screen.right,y+screen.height()/32)))return;
    Path tap=new Path();tap.moveTo(x,y);
    if(dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(tap,0,90)).build(),null,null))next(1);
    else finishRun("查询不完整","未能打开顶部搜索框");
    return;
   }
   if(input==null){waitPage("未发现可编辑的门店搜索框");return;}
   if(avoid(bounds(input)))return;
   boolean empty=Batch.cleared(input.isShowingHintText(),input.getText());
   if(stage==1&&empty){next(13);return;}
   if(stage==13&&!empty){waitPage("旧门店词未清空，未提交");return;}
   Bundle args=new Bundle();
   args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,stage==1?"":Main.shop[1]);
   if(input.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,args))next(stage==1?13:2);
   else finishRun("查询不完整",stage==1?"旧词清空失败":"门店词写入失败");
   return;
  }
  if(stage==10){
   if(!page.contains("全部商品")){waitPage("未返回门店分类页");return;}
   missingBrand();return;
  }
  if(stage==3){
   {
    if(!confirmed){
     String name="";int bestHeaderTop=Integer.MAX_VALUE;
     Rect view=bounds(root);
     boolean shopPage=page.contains("全部商品");
     if(shopPage)for(AccessibilityNodeInfo n:nodes){
      Rect b=bounds(n);
      if(n.isEditable()||!n.isVisibleToUser()||b.isEmpty()||!"android.widget.TextView".contentEquals(String.valueOf(n.getClassName())))continue;
      String header=label(n);
      if(!Core.headerArea(header,b.left-view.left,b.top-view.top,b.width(),b.height(),view.width(),view.height()))continue;
      if(name.isEmpty()||b.top<bestHeaderTop){name=header;bestHeaderTop=b.top;}
     }
     boolean expired=SystemClock.elapsedRealtime()>until;
     if(!name.isEmpty()&&name.equals(stableHeader)){
      if(!Core.norm(name).contains(Core.norm(Main.check(Main.shop)))){rejectCandidate();return;}
     }else{
      stableHeader=name;
      if(expired){
       if(shopPage){rejectCandidate();return;}
       if(page.contains("综合排序")&&page.contains("团购")){next(7);return;}
       if(page.contains("商家详情")||page.contains("到店")||page.contains("团购套餐")){rejectCandidate();return;}
       finishRun("查询不完整","未确认门店页");return;
      }
      waitPage("核对店名");return;
     }
     confirmed=true;String sales=find("月售\\s*[\\d.]+万?\\+?",page);
     if(listing!=null&&!listing.named){listing.tick();return;}
     for(String[] a:results)if(a[13].equals("未执行")){a[3]=name;a[4]=sales;}checkpoint();
    }
    rememberCategories();
    for(AccessibilityNodeInfo n:nodes)if(left(n))for(String[] r:rules()){
     if(visited.contains(r[5]))continue;
     if(!Batch.brand(r[5],label(n))&&!Batch.brand(r[5],String.valueOf(n.getContentDescription())))continue;
     if(avoid(bounds(n)))return;
     if(!click(n)){finishRun("查询不完整","分类节点不可点击");return;}
     group=r[5];sideSteps=turns;last="";turns=0;pending="";next(6);return;
    }
    boolean missing=false;for(String[] r:rules())if(!visited.contains(r[5]))missing=true;
    if(!missing){finishRun("批次结束","已完成");return;}
    advance(true);return;
   }
  }
  String q=stage<3?Main.shop[1]:group;
  if(stage==4){
   for(AccessibilityNodeInfo n:nodes)if(n.isEditable()&&!n.isPassword()&&n.isEnabled()){
    if(avoid(bounds(n)))return;
    Bundle b=new Bundle();b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,q);
    if(!n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,b))finishRun("页面异常","搜索框无法输入");
    else next(stage+1);return;
   }
   waitPage();return;
  }
  if(stage==5||stage==2){
   AccessibilityNodeInfo input=null;
   for(AccessibilityNodeInfo n:nodes)if(n.isEditable()&&!n.isPassword()&&n.isEnabled()&&(stage!=2||(!n.isShowingHintText()&&bounds(n).centerY()<bounds(root).top+bounds(root).height()*.21))&&label(n).equals(q)){input=n;break;}
   if(input==null){waitPage("搜索词未正确写入："+q);return;}
   Rect field=bounds(input),screen=bounds(nodes.get(0));
   if(field.isEmpty()||screen.isEmpty()){waitPage("输入框位置尚未确定");return;}
   Rect target=null;
   for(AccessibilityNodeInfo n:nodes){
    if(n.isEditable()||!n.isVisibleToUser()||!n.isEnabled()||!Main.pkg.contentEquals(String.valueOf(n.getPackageName())))continue;
    Rect b=bounds(n);
    if(b.isEmpty()||!screen.contains(b)||b.width()>screen.width()/3||b.height()>field.height()*2)continue;
    if(!Batch.submitButton(label(n),b.centerX()-screen.left,b.centerY(),field.right-screen.left,field.centerY(),field.height(),screen.width()))continue;
    if(target!=null&&!target.contains(b)&&!b.contains(target)){
     finishRun("查询不完整","同一行有多个搜索目标，未点击");return;
    }
    if(target==null||target.contains(b))target=b;
   }
   if(target==null){waitPage("未找到输入框右侧可见的搜索文字："+q);return;}
   int x=target.centerX(),y=target.centerY();
   Rect bar=new Rect(field);bar.union(target);if(avoid(bar))return;
   if(!input.refresh()||!input.isVisibleToUser()||!label(input).equals(q)||!bounds(input).equals(field)){
    waitPage("搜索框位置或文字变化，未点击");return;
   }
   Path point=new Path();point.moveTo(x,y);
   GestureDescription tap=new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(point,0,90)).build();
   submitted="搜索文字中心点击";
   if(!dispatchGesture(tap,null,null)){finishRun("查询不完整","搜索手势未发出："+q);return;}
   next(stage==2?7:11);return;
  }
  if(stage==11||(stage==6&&searching)){
   int state=Batch.searchState(page,group,resultCard());
   if(state<0){endGroup("店内搜索「"+group+"」无相关结果");return;}
   if(state==0){waitPage(submitted+"已发出，未确认「"+group+"」商品结果页，停止滑动");return;}
   if(stage==11){next(6);return;}
  }
  if(stage==7){
   Rect screen=bounds(root);int w=screen.width(),height=screen.height();
   boolean filled=false;
   List<Rect> cards=new ArrayList<>();
   for(AccessibilityNodeInfo n:nodes){
    Rect b=bounds(n);
    if(b.centerY()<screen.top+height*.15&&Core.norm(label(n)).equals(Core.norm(Main.shop[1])))filled=true;
    if(!screen.contains(b)||!Core.card(n.isEnabled(),n.isClickable(),b.top-screen.top,b.width(),b.height(),w,height))continue;
    cards.add(b);
   }
   cards.sort(Comparator.comparingInt(b->b.top));
   for(int j=cards.size()-1;j>0;j--)if(cards.get(j).top<cards.get(j-1).bottom-w*.05)cards.remove(j);
   if(filled&&cards.isEmpty()&&page.matches("(?s).*(没有找到相关|暂无相关|未找到相关|没有相关结果).*")){skipStore("未找到门店");return;}
   if(!filled||!(page.contains("综合排序")||page.contains("外卖")&&page.contains("团购"))){
    if(filled&&page.matches("(?s).*(没有找到|暂无相关|未找到相关|没有相关结果).*")){skipStore("未找到门店");return;}
    waitPage("未确认综合搜索结果");return;
   }
   if(tried>=Core.STORE_LIMIT){skipStore("门店不符");return;}
   if(adjusting&&!cards.isEmpty()){
    adjusting=false;
    // Keep the last attempted card on screen as the scroll anchor.
    int anchor=-1;
    for(int k=0;k<cards.size();k++){
     Rect b=cards.get(k);
     if(b.top<=anchorTop+w*.025&&Math.abs(b.height()-anchorHeight)<w*.05)anchor=k;
    }
    if(anchor<0){skipStore("未找到门店");return;}
    offset=tried-anchor-1;
   }
   int candidate=Core.candidateIndex(tried,offset,cards.size());
   if(candidate<0){
    if(tried>0&&!cards.isEmpty()&&scrollCount<2&&tried-offset==cards.size()){
     Rect lastCard=cards.get(cards.size()-1);
     int distance=Math.min((int)(lastCard.height()*.66),Math.min(lastCard.top-screen.top-(int)(height*.21),(int)(w*.32)));
     if(distance>w*.08){
      anchorTop=lastCard.top;anchorHeight=lastCard.height();
      Path move=new Path();float sx=screen.left+w*.55f,sy=screen.top+height*.76f;
      if(avoid(new Rect((int)sx-1,(int)sy-distance,(int)sx+1,(int)sy)))return;
      move.moveTo(sx,sy);move.lineTo(sx,sy-distance);
      if(dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(move,0,Flow.speed(getSharedPreferences("data",0),850))).build(),null,null)){
       adjusting=true;scrollCount++;next(7);return;
      }
     }
    }
    if(SystemClock.elapsedRealtime()>until){skipStore(tried>0?"门店不符":"未找到门店");return;}
    waitPage("等待下一家门店");return;
   }
   Rect first=cards.get(candidate);
   int x=first.left+first.width()/8,y=first.top+Math.min(first.height()/2,w/8);
   if(avoid(first))return;
   Path point=new Path();point.moveTo(x,y);
   if(dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(point,0,90)).build(),null,null)){tried++;stableHeader="";next(3);}
   else finishRun("需先定位门店","门店点击未发出");return;
  }
  if(stage!=6)return;
  cutoff=boundary();
  boolean outstanding=false;
  for(int k=0;k<results.size();k++){
   boolean current=rules().get(k)[5].equals(group);
   if(!current)continue;
   if(!current&&!Batch.normal(page).contains(Batch.normal(rules().get(k)[5])))continue;
   if(!results.get(k)[13].equals("未执行")){
    String[] prev=results.get(k),rule=rules().get(k);
    if(prev[7].isEmpty()||prev[14].startsWith("历史缓存"))continue;
    for(AccessibilityNodeInfo n:nodes){
     String text=label(n);
     if(bounds(n).top>=cutoff||left(n)||!Core.titleOnly(rule,text)&&Batch.match(rule,text)!=60||text.contains("元")||text.length()>140)continue;
     if(Batch.match(rule,text)==0||prev[15].contains(text)||prev[7].contains(text)||prev[15].length()>2000)continue;
     prev[13]="需人工复核";prev[14]="多个相似候选，请核对";String extra=text;AccessibilityNodeInfo parent=n;
     for(int depth=0;depth<5&&parent!=null;depth++,parent=parent.getParent()){
      String candidate=area(parent);if(candidate.length()>460)break;
      if(!Batch.price(candidate).isEmpty()){extra=candidate;break;}
     }
     prev[15]+="\n其他候选："+extra;Review.add(prev,text,Batch.price(extra),find("(?:已售|月售)\\s*[\\d.]+万?\\+?",extra),extra);if(listing!=null)Review.memory(listing.p,prev);checkpoint();
    }
    continue;
   }
   if(current)outstanding=true;use(k);
   if(scan())return;
  }
  if(cutoff!=Integer.MAX_VALUE){endGroup("已到下一分类");return;}
  if(!outstanding&&!(listing!=null&&rules().stream().anyMatch(x->x[5].equals(group)&&(Integer.parseInt(x[12])&2)==0))){endGroup("已处理");return;}
  advance(false);
 }
 boolean resultCard(){
  for(AccessibilityNodeInfo n:nodes){
   String t=label(n);
   if(n.isEditable()||t.length()<6||t.length()>210||!Batch.normal(t).contains(Batch.normal(listing!=null&&listing.strategy==1?Main.rule[15]:group)))continue;
   AccessibilityNodeInfo a=n;
   for(int i=0;i<6&&a!=null;i++,a=a.getParent()){
    String v=area(a);
    if(v.length()>460||v.contains("综合排序"))break;
    if(Batch.cardEvidence(v))return true;
   }
  }
  return false;
 }
 boolean scan(){
  AccessibilityNodeInfo target=null,boundary=null;
  int best=0,second=0;String title="",card="";
  Set<String> seen=new HashSet<>();
  for(AccessibilityNodeInfo n:nodes){
   String t=label(n);
   if(t.matches("(?s).*\\d+(?:\\.\\d+)?元$")&&n.getChildCount()>0)continue;
   if(bounds(n).top>=cutoff||(!searching&&left(n))||t.length()>220||t.length()<4)continue;
   if(Batch.match(Main.rule,t)==0){
    int miss=Batch.miss(Main.rule,t);
    if(miss>0)misses.merge(Main.rule[0],miss,Math::max);
    continue;
   }
   misses.put(Main.rule[0],4);
   AccessibilityNodeInfo a=n;
   for(int i=0;i<6&&a!=null;i++,a=a.getParent()){
    String c=area(a);
    if(c.length()>460||c.contains("配送")||c.contains("起送")||c.contains("全部商品"))break;
    if(find("[¥￥]\\s*\\d",c).isEmpty()){pending=t;continue;}
    Matcher sales=Pattern.compile("(已售|月售)\\s*\\d").matcher(c);
    if(sales.find()&&sales.find())break;
    if(!c.contains("已售")&&!c.contains("月售")&&bounds(a).height()<bounds(nodes.get(0)).width()*.18)continue;
    if(!seen.add(c))break;
    int score=Batch.score(rules(),Main.rule,t);
    if(listing!=null&&Review.remembered(listing.p,row,t))score=100;
    Review.add(row,t,Batch.price(c),find("(?:已售|月售)\\s*[\\d.]+万?\\+?",c),c);
    if(score>best){second=best;best=score;title=t;card=c;target=n;boundary=a;}else second=Math.max(score,second);
    break;
   }
  }
  if(best==0)return false;
  row[7]=title;row[8]=find("(?<!\\d)(?:\\d+|十)\\s*(?:只|片)装?",card);
  if(row[8].isEmpty())row[8]=String.join("/",Batch.numbers(title));
  if(card.contains("均码"))row[8]="均码";
  row[9]=Batch.price(card);row[10]="";if(listing==null)row[17]="";
  row[11]=find("(?:已售|月售)\\s*[\\d.]+万?\\+?",card);row[12]=""+best;row[15]=card;
  for(String c:seen)if(!c.equals(card)&&row[15].length()<1700)row[15]+="\n其他候选："+c;

  String flag=Batch.flag(Main.rule,title);
  String why=row[9].isEmpty()?"价格缺失":second>0?"多个候选":!flag.isEmpty()?"排除词待核对":best<85?"相似商品":"标题规格命中";
  record(best<85||row[9].isEmpty()||second>0||!flag.isEmpty()?"需人工复核":Core.decide(best,second),why);
  next(6);return true;
 }
 int turns;String last="",pending="";
 Rect bounds(AccessibilityNodeInfo n){Rect r=new Rect();n.getBoundsInScreen(r);return r;}
 boolean left(AccessibilityNodeInfo n){return bounds(n).centerX()<bounds(nodes.get(0)).width()*0.28;}
 void advance(boolean sidebar){
  if(nodes.isEmpty()){waitPage();return;}
  Rect screen=bounds(nodes.get(0));int w=screen.width(),height=screen.height();
  int top=screen.top+height/3,bottom=screen.bottom-height/8;
  StringBuilder signature=new StringBuilder();AccessibilityNodeInfo list=null;
  for(AccessibilityNodeInfo n:nodes){
   Rect r=bounds(n);
   if((!searching&&left(n)!=sidebar)||r.bottom<top||r.top>bottom)continue;
   if(!label(n).isEmpty())signature.append(label(n)).append('|').append(r.top/15);
   if(n.isScrollable()&&r.height()>height/4&&(sidebar?r.right<w*.42:r.left>w*.14))list=n;
  }
  String now=signature.toString();
  String why=sidebar?"可见侧栏未找到目标品牌":pending.isEmpty()?"可见商品未匹配，未确认全店库存":"发现匹配标题，未读全同卡价格和销量";
  if(now.isEmpty()||now.equals(last)){
   if(SystemClock.elapsedRealtime()<until){h.postDelayed(loop,700);return;}
   if(now.isEmpty()){finishRun("查询不完整","列表无法读取");return;}
   if(sidebar)missingBrand();else endGroup(why);return;
  }
  if(turns>=(sidebar?6:18)){if(sidebar)missingBrand();else endGroup(why+"，达到浏览上限");return;}

  // Timed gestures keep both lists at the same relative speed.
  if(w<100||height<300||(!page.contains("全部商品")&&!page.contains("起送")&&!(searching&&page.contains("搜索")))){finishRun("查询不完整","无法确认列表范围");return;}
  int x=screen.left+(sidebar?w/10:w*7/10);
  if(avoid(new Rect(x-1,top+height/12,x+1,bottom-height/12)))return;
  last=now;turns++;
  Path path=new Path();path.moveTo(x,bottom-height/12);path.lineTo(x,top+height/12);
  GestureDescription g=new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,Flow.speed(getSharedPreferences("data",0),786))).build();
  if(dispatchGesture(g,null,null))pauseScroll();else finishRun("查询不完整","滚动不可用");
 }
 void pauseScroll(){until=SystemClock.elapsedRealtime()+5500;h.postDelayed(loop,2214+Flow.speed(getSharedPreferences("data",0),786));}
}
