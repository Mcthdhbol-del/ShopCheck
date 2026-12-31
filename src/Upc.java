package local.shopcheck;
import android.app.*;
import android.content.*;
import android.widget.*;
import android.view.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import java.util.*;
import org.json.*;
import static local.shopcheck.Goods.*;
class Upc {
 final Main a;final SharedPreferences p;final Tasks t;final Mine m;
 static final int G=0xff116455,I=0xff142321,S=0xff596b66,W=-1,B=0xfff1f8f5,L=0xffdaf3e9,O=0xffad6100,R=0xffc43332;
 final int[] colors={I,G,O,R};final String[] labels={"全部","已命中","待复核","未找到"};
 LinearLayout root,foot;boolean force,adding,settings,history;String shop,detail;int homeY,summaryY;
 Map<String,Integer> positions=new HashMap<>();
 Upc(Main x,LinearLayout f){a=x;p=a.p;t=a.tasks;m=a.mine;foot=f;root=a.box;}
 int d(int n){return a.dp(n);}
 GradientDrawable bg(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(d(radius));return g;}
 void pad(View v,int x,int y){v.setPadding(d(x),d(y),d(x),d(y));}
 LinearLayout layout(LinearLayout l,int dir){LinearLayout x=new LinearLayout(a);x.setOrientation(dir);x.setGravity(Gravity.CENTER_VERTICAL);l.addView(x,-1,-2);return x;}
 LinearLayout row(LinearLayout l){return layout(l,0);}
 LinearLayout card(LinearLayout l){LinearLayout x=layout(l,1);GradientDrawable g=bg(W,15);g.setStroke(1,0xffd2e4dc);x.setBackground(g);pad(x,12,9);((LinearLayout.LayoutParams)x.getLayoutParams()).setMargins(0,d(6),0,d(6));return x;}
 void flex(View v){v.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));}
 TextView txt(LinearLayout l,String s,int size,int color){TextView v=new TextView(a);v.setText(s);v.setTextColor(color);v.setTextSize(size+p.getInt("uxDensity",1)-1);v.setTypeface(Typeface.create("sans-serif",size>=16?1:0));pad(v,0,2+p.getInt("uxDensity",1)*2);l.addView(v,-2,-2);return v;}
 TextView left(LinearLayout l,String s,int size,int color){TextView v=txt(l,s,size,color);flex(v);return v;}
 TextView tap(LinearLayout l,String s,int c,Runnable r){TextView v=txt(l,s,14,c);v.setMinHeight(d(40));v.setGravity(17);v.setOnClickListener(w->r.run());return v;}
 TextView btn(LinearLayout l,String s,boolean main,Runnable r){TextView v=tap(l,s,main?W:G,r);v.setBackground(bg(main?G:L,12));v.setTypeface(null,1);v.setMinHeight(d(46));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(d(3),d(4),d(3),d(4));l.updateViewLayout(v,lp);return v;}
 void line(LinearLayout l){View v=new View(a);v.setBackgroundColor(0xffe1ebe6);l.addView(v,-1,1);}
 void header(String s){LinearLayout l=row(root);TextView b=tap(l,"‹  ",I,a::onBackPressed);b.setTextSize(31);left(l,s,22,I);}
 void move(int y){a.render();root.setAlpha(0.64f);root.animate().alpha(1).setDuration(150);a.sc.post(()->a.sc.scrollTo(0,y));}
 void enter(){homeY=a.sc.getScrollY();move(0);}
 boolean back(){
 if(detail!=null){detail=null;a.filter=0;move(summaryY);}
 else if(history){history=false;move(0);}
 else if(a.showing){a.showing=false;move(homeY);}
 else if(shop!=null){if(adding){adding=false;move(positions.getOrDefault(shop,0));}else{positions.put(shop,a.sc.getScrollY());shop=null;move(homeY);}}
 else if(settings){settings=false;move(homeY);}else return false;return true;}
 void reset(){settings=history=adding=false;shop=detail=null;query="";force=false;a.filter=0;}
 void render(){
 a.box.setPadding(d(13),d(8),d(13),d(12));a.nav.setVisibility(8);
 if(history)historyPage();else if(a.showing&&a.selected!=null&&p.contains(a.selected))results();else if(settings)settings();else if(shop!=null)goods();else{a.showing=false;a.nav.setVisibility(0);home();}
 }
 void confirm(String s,Runnable yes){new AlertDialog.Builder(a).setMessage(s).setPositiveButton("确认",(x,i)->yes.run()).setNegativeButton("取消",null).show();}
 void info(String s){new AlertDialog.Builder(a).setMessage(s).setPositiveButton("知道了",null).show();}
 void toggle(LinearLayout l,boolean on,java.util.function.Consumer<Boolean> fn){Switch sw=new Switch(a);sw.setChecked(on);sw.setThumbTintList(android.content.res.ColorStateList.valueOf(W));sw.setTrackTintList(android.content.res.ColorStateList.valueOf(on?G:0xffb6c0bd));sw.setMinHeight(d(42));l.addView(sw);sw.setOnCheckedChangeListener((v,b)->{sw.setTrackTintList(android.content.res.ColorStateList.valueOf(b?G:0xffb6c0bd));fn.accept(b);});}
 void metric(LinearLayout l,String name,String value,int color){LinearLayout x=layout(l,1);flex(x);x.setGravity(17);txt(x,name,12,S);txt(x,value,17,color);}
 int mode(String s){return p.getInt("uxMode:"+s,p.getInt("uxDefault",0));}
 boolean on(String s){return p.getBoolean("uxOn:"+s,true);}
 boolean pinned(String s){return p.getBoolean("uxPin:"+s,false);}
 String key(String s,Row r){return s+"\n"+(r.v(UPC).isEmpty()?r.uid:r.v(UPC));}
 boolean cached(String s,Row r){
 if(!p.contains("price:"+key(s,r))||!t.reason(r,false).isEmpty())return false;
 String[] x=new String[Core.head.length];Arrays.fill(x,"");x[2]=s;x[5]=r.v(UPC);x[6]=r.v(NAME);x[17]=r.uid;String[] v=t.values(r);
 return Flow.hit(p,x,Spec.rule(r,v,t.mask(r,v)),false);}
 List<String[]> ordered(){List<String[]> out=new ArrayList<>(Main.shops);out.sort(Comparator.comparingInt((String[] x)->(pinned(x[0])?0:2)+(on(x[0])?0:1)).thenComparingInt(x->p.getInt("uxOrder:"+x[0],99999)));return out;}
 void home(){
 LinearLayout h=row(root);left(h,"按UPC查",24,I);TextView gear=tap(h," ⚙ ",I,()->{settings=true;enter();});gear.setTextSize(26);gear.setContentDescription("查询设置");
 TextView summary=txt(root,"",16,G);int stores=0,total=0,need=0;
 for(boolean pin:new boolean[]{true,false}){
 boolean first=true;
 for(String[] st:ordered()){
 String s=st[0];if(pinned(s)!=pin)continue;
 if(first){txt(root,pin?"常用店铺":"其他店铺",17,I);first=false;}
 Map<String,Boolean> data=t.items(false,s);int count=0,hits=0,n=0;
 for(Row r:m.g.rows)if(data.containsKey(r.uid)){n++;if(Boolean.TRUE.equals(data.get(r.uid))){count++;if(cached(s,r))hits++;}}
 if(on(s)&&count>0){stores++;total+=count;need+=force?count:count-hits;}
 LinearLayout c=card(root),top=row(c);TextView name=left(top,s,16,I);toggle(top,on(s),v->{p.edit().putBoolean("uxOn:"+s,v).apply();a.render();});
 name.setOnClickListener(v->m.choose(s,new String[]{pin?"取消置顶":"设为常用","管理店铺"},i->{if(i==1)a.editStores();else{p.edit().putBoolean("uxPin:"+s,!pin).apply();a.render();}}));
 name.setOnLongClickListener(v->v.startDragAndDrop(ClipData.newPlainText("store",s),new View.DragShadowBuilder(v),s,0));
 c.setOnDragListener((v,e)->{if(!(e.getLocalState() instanceof String))return false;String src=(String)e.getLocalState();if(e.getAction()==DragEvent.ACTION_DROP&&pinned(src)==pin&&on(src)==on(s)){List<String> names=new ArrayList<>();for(String[] z:ordered())names.add(z[0]);int dest=names.indexOf(s);names.remove(src);names.add(dest,src);SharedPreferences.Editor ed=p.edit();int j=0;for(String z:names)ed.putInt("uxOrder:"+z,j++);ed.apply();v.post(a::render);}return true;});
 if(!on(s))txt(c,"已停用 · 保留商品选择",13,S);
 else if(count==0)txt(c,n==0?"该店铺暂无查询商品":"尚未勾选商品",14,S);
 else{
 line(c);LinearLayout md=row(c);left(md,"查询模式",14,I);tap(md,Flow.modes[mode(s)]+"  ﹀",I,()->choose("uxMode:"+s,Flow.modes));
 line(c);LinearLayout nums=row(c);metric(nums,"已选商品",count+"/"+n,I);metric(nums,"有效缓存",""+hits,I);metric(nums,"待查询",""+(force?count:count-hits),G);}
 line(c);LinearLayout ops=row(c);flex(tap(ops,"＋ 添加商品",G,()->open(s,true)));flex(tap(ops,"查看清单  ›",I,()->open(s,false)));
 }}
 summary.setText(stores+" 家店铺  ·  已选 "+total+" 件  ·  待查 "+need+" 件");
 if(Main.shops.isEmpty()){txt(root,"暂未添加店铺",16,S);a.button("添加店铺",true,v->a.editStores());}
 if(p.contains("lastStop")&&!p.getString("lastStop","").contains("批次结束"))txt(root,p.getString("lastStop",""),12,S);
 LinearLayout l=row(foot),cap=layout(l,1);flex(cap);txt(cap,"强制重新查询",16,I);txt(cap,"忽略缓存，重新获取价格",12,S);toggle(l,force,b->{force=b;a.render();});
 LinearLayout ops=row(foot);btn(ops,"查看结果",false,this::latest);btn(ops,"开始查询",true,()->t.launch(false));
 }
 void launch(Tasks.Plan b){
 b.force=force;Set<String> ss=new HashSet<>();for(String[] r:b.records){ss.add(r[2]);b.manual.put(r[2],mode(r[2]));}
 new AlertDialog.Builder(a).setTitle("确认开始查询？").setMessage("共 "+ss.size()+" 家店铺 · "+b.records.size()+" 件商品").setNegativeButton("取消",null).setPositiveButton("开始查询",(x,i)->{t.snapshot(b);Flow.start(a,b,false);}).show();}
 class Filters{String q="",brand="",group="",type="",cache="";boolean checked;Set<String> picks=new HashSet<>();}
 Map<String,Filters> saved=new HashMap<>();int limit=35;
 void open(String s,boolean add){if(shop==null)homeY=a.sc.getScrollY();else positions.put(s,a.sc.getScrollY());shop=s;adding=add;move(add?0:positions.getOrDefault(s,0));}
 void search(String initial,java.util.function.Consumer<String> f){
 EditText e=new EditText(a);e.setSingleLine();e.setHint("搜索商品名或 UPC");e.setTextSize(15);e.setTextColor(I);e.setText(initial);e.setSelection(initial.length());e.setBackground(bg(W,14));pad(e,14,10);root.addView(e,-1,-2);
 e.addTextChangedListener(new android.text.TextWatcher(){Runnable pending;public void beforeTextChanged(CharSequence s,int b,int c,int d){}public void onTextChanged(CharSequence s,int b,int c,int d){}public void afterTextChanged(android.text.Editable x){if(pending!=null)e.removeCallbacks(pending);pending=()->{if(e.isAttachedToWindow())f.accept(e.getText().toString().trim());};e.postDelayed(pending,220);}});
 }
 void lazy(LinearLayout l,int size,java.util.function.IntConsumer draw){
 int[] i={0};l.removeAllViews();Runnable more=()->{int n=Math.min(size,Math.max(limit,i[0]+35));while(i[0]<n)draw.accept(i[0]++);limit=Math.max(limit,n);};
 more.run();a.sc.setOnScrollChangeListener((v,x,y,xx,yy)->{if(i[0]<size&&y+a.sc.getHeight()+d(450)>root.getHeight())more.run();});}
 void filter(LinearLayout l,String label,String val,Collection<String> items,java.util.function.Consumer<String> set){
 TextView v=tap(l,(val.isEmpty()?label:val)+" ﹀",val.isEmpty()?I:G,()->{List<String> opts=new ArrayList<>();opts.add("全部"+label);opts.addAll(items);m.choose(label,opts.toArray(new String[0]),i->{set.accept(i==0?"":opts.get(i));move(0);});});v.setSingleLine();v.setEllipsize(android.text.TextUtils.TruncateAt.END);v.setTextSize(13);flex(v);}
 String money(String raw){String n=Compare.amount(raw);return n.isEmpty()?"—":"¥"+new java.math.BigDecimal(n).setScale(2,java.math.RoundingMode.HALF_UP);}
 String time(String x){String s=x.replace("T"," ");return s.length()<16?s:(s.startsWith(java.time.LocalDate.now().toString())?"今天 "+s.substring(11,16):s.substring(0,16));}
 void goods(){
 Filters f=saved.computeIfAbsent(shop+(adding?"/add":"/view"),k->new Filters());
 LinkedHashMap<String,Boolean> data=t.items(false,shop);String pref=t.key(false,shop);
 f.picks.removeAll(data.keySet());
 LinearLayout h=row(root);tap(h,"‹  ",I,a::onBackPressed).setTextSize(31);left(h,adding?"添加商品":"商品清单",22,I);
 if(!adding)tap(h,"＋ 添加商品",G,()->open(shop,true));txt(root,shop,15,I);
 List<Row> base=new ArrayList<>();Map<String,String[]> vs=new HashMap<>();Set<String> br=new TreeSet<>(),gr=new TreeSet<>(),ty=new TreeSet<>();
 Map<String,String> state=new HashMap<>(),desc=new HashMap<>();
 for(Row r:m.g.rows)if(adding||data.containsKey(r.uid)){
 String[] v=t.values(r);br.add(v[0]);gr.add(r.brand());gr.addAll(r.groups);ty.add(v[7]);vs.put(r.uid,v);base.add(r);
 JSONArray prev=Flow.read(p,"price:"+key(shop,r));boolean ok=prev.length()>0&&cached(shop,r);
 String st=ok?"有效缓存":prev.length()==0?"暂无缓存":Flow.now()-Flow.stamp(prev.optString(1))>=Flow.ttl(p,0)?"缓存已过期":"需重新核对";
 state.put(r.uid,st);desc.put(r.uid,(ok?"缓存 "+money(prev.optString(9)):st)+(prev.length()==0?"":" · "+time(prev.optString(1))));}
 br.remove("");Runnable[] refresh={null};search(f.q,q->{f.q=q;refresh[0].run();});
 LinearLayout filters=row(card(root));filter(filters,"品牌",f.brand,br,v->f.brand=v);filter(filters,"分组",f.group,gr,v->f.group=v);filter(filters,"品类",f.type,ty,v->f.type=v);filter(filters,"缓存",f.cache,Arrays.asList("有效缓存","暂无缓存","缓存已过期","需重新核对"),v->f.cache=v);
 LinearLayout opts=row(root),items=card(root);
 refresh[0]=()->{
 opts.removeAllViews();foot.removeAllViews();List<Row> visible=new ArrayList<>(),selectable=new ArrayList<>(),chosen=new ArrayList<>();
 for(Row r:base){
 String[] v=vs.get(r.uid);boolean exists=data.containsKey(r.uid),sel=adding?f.picks.contains(r.uid):Boolean.TRUE.equals(data.get(r.uid));
 if(!f.brand.isEmpty()&&!f.brand.equals(v[0])||!r.in(f.group)||!f.type.isEmpty()&&!f.type.equals(v[7])||!f.cache.isEmpty()&&!f.cache.equals(state.get(r.uid))||f.checked&&!sel||!(r.v(NAME)+" "+r.v(UPC)).toLowerCase(Locale.ROOT).contains(f.q.toLowerCase(Locale.ROOT)))continue;
 visible.add(r);if(!adding||!exists)selectable.add(r);if(sel)chosen.add(r);}
 java.util.function.BiConsumer<List<Row>,Boolean> check=(list,on)->{for(Row r:list)if(adding){if(on)f.picks.add(r.uid);else f.picks.remove(r.uid);}else data.put(r.uid,on);
 if(!adding)ListRun.saveConfig(p,pref,data);refresh[0].run();};
 TextView master=t.master(opts,chosen.size(),selectable.size(),b->check.accept(selectable,b));master.setBackgroundColor(0);master.setTextSize(14);master.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
 txt(opts,"仅看已选",13,S);toggle(opts,f.checked,b->{f.checked=b;refresh[0].run();});
 lazy(items,visible.size(),i->{Row r=visible.get(i);if(i>0)line(items);LinearLayout l=row(items);boolean exists=data.containsKey(r.uid);
 CheckBox cb=new CheckBox(a);cb.setChecked(adding?exists||f.picks.contains(r.uid):Boolean.TRUE.equals(data.get(r.uid)));cb.setEnabled(!adding||!exists);cb.setButtonTintList(android.content.res.ColorStateList.valueOf(cb.isEnabled()?G:S));l.addView(cb);cb.setOnClickListener(x->check.accept(Collections.singletonList(r),cb.isChecked()));
 LinearLayout mid=layout(l,1);flex(mid);pad(mid,4,5);
 TextView name=txt(mid,r.v(NAME),15,I);name.setTypeface(null,1);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);pad(name,0,1);pad(txt(mid,r.v(UPC),12,S),0,1);
 String st=state.get(r.uid);pad(txt(mid,adding&&exists?"已添加":desc.get(r.uid),12,st.equals("有效缓存")?G:st.equals("暂无缓存")?S:O),0,1);
 txt(l,money(r.v(PRICE))+" ›",16,I);
 l.setOnClickListener(x->{AlertDialog.Builder dlg=new AlertDialog.Builder(a).setTitle(r.v(NAME)).setMessage("UPC "+r.v(UPC)+"\n我的价格 "+money(r.v(PRICE))+"\n"+desc.get(r.uid)+"\n"+t.reason(r,false)).setPositiveButton("匹配规则",(dd,j)->t.configure(r,0)).setNegativeButton("关闭",null);
 if(!adding)dlg.setNeutralButton("移除",(dd,j)->remove(pref,data,r));dlg.show();});});
 if(visible.isEmpty()){txt(items,base.isEmpty()?"暂无商品":"未找到相关商品",15,S);tap(items,base.isEmpty()?(adding?"前往我的商品":"添加商品"):"清除筛选",G,()->{if(base.isEmpty()){if(adding){reset();m.go(2);}else open(shop,true);}else{saved.remove(shop+(adding?"/add":"/view"));move(0);}});}
 LinearLayout b=row(foot);
 if(adding)btn(b,"确认添加 · "+f.picks.size()+" 件",true,()->{if(f.picks.isEmpty()){a.msg("请先勾选商品");return;}for(Row r:base)if(f.picks.contains(r.uid))data.putIfAbsent(r.uid,true);ListRun.saveConfig(p,pref,data);a.msg("已添加 "+f.picks.size()+" 件");f.picks.clear();a.onBackPressed();});
 else{btn(b,"批量移除 ("+chosen.size()+")",false,()->{if(chosen.isEmpty()){a.msg("请先勾选");return;}confirm("从当前店铺清单移除筛选范围内已选的 "+chosen.size()+" 件？商品库保留。",()->{for(Row r:chosen)data.remove(r.uid);ListRun.saveConfig(p,pref,data);a.render();});}).setTextColor(R);
 btn(b,"批量设置规则",true,()->bulk(chosen));}
 };refresh[0].run();}
 void remove(String pref,Map<String,Boolean> data,Row r){
 boolean was=data.remove(r.uid);ListRun.saveConfig(p,pref,data);a.render();LinearLayout l=row(foot);left(l,"已移除 1 件商品",14,I);tap(l,"撤销",G,()->{Map<String,Boolean> now=ListRun.config(p,pref);now.putIfAbsent(r.uid,was);ListRun.saveConfig(p,pref,now);a.render();});l.postDelayed(()->foot.removeView(l),5000);}
 void bulk(List<Row> list){if(list.isEmpty()){a.msg("请先选择商品");return;}LinearLayout l=m.form();txt(l,"应用于这 "+list.size()+" 件商品的所有店铺，保留单品字段。",14,S);
 CheckBox[] bs=new CheckBox[5];for(int i=0;i<5;i++)bs[i]=t.box(l,Spec.fields[i],i<3);
 AlertDialog dlg=m.dialog("批量设置必填条件",l,"保存");dlg.getButton(-1).setOnClickListener(v->{int mask=0;for(int i=0;i<5;i++)if(bs[i].isChecked())mask|=1<<i;if((mask&3)==0){a.msg("至少选择品牌或系列");return;}
 SharedPreferences.Editor ed=p.edit();try{for(Row r:list){String k="override:"+r.uid;JSONArray j=Flow.read(p,k);j.put(8,mask);ed.putString(k,j.toString());}}catch(Exception ex){a.msg("规则保存失败");return;}ed.apply();dlg.dismiss();a.render();});}
 String query="";long bid;Map<String,String> prices=new HashMap<>();
 String own(String[] r){String id=r[17];if(prices.containsKey(id))return prices.get(id);Row x=Review.own(a,r);return x==null?"":x.v(PRICE);}
 void openBatch(String k){reset();a.selected=k;a.showing=true;query="";move(0);}
 void latest(){homeY=a.sc.getScrollY();String best=null;for(String k:p.getAll().keySet())if(k.startsWith("r:")&&!a.record(k)[0].startsWith("列表指定 ")&&(best==null||k.compareTo(best)>0))best=k;
 if(best==null){history=true;move(0);return;}openBatch(best);}
 void export(){a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,a.record(a.selected)[0]+".xlsx"),3);}
 void retry(List<String> keys){if(keys.isEmpty()){a.msg("没有可重查商品");return;}Set<String> chosen=new HashSet<>(keys);Tasks.Plan b=new Tasks.Plan();b.retry=b.force=true;
 for(String[] s:Main.shops){String n=s[0];List<String[]> rules=new ArrayList<>(),res=new ArrayList<>();
 for(String k:chosen){String[] x=a.record(k);if(!n.equals(x[2]))continue;Row g=Review.own(a,x);if(g==null)continue;String[] r=new String[Core.head.length];Arrays.fill(r,"");r[0]=Flow.label(b);r[1]=Flow.time(b.id);r[2]=n;r[5]=g.v(UPC);r[6]=g.v(NAME);r[17]=g.uid;r[13]="未执行";String err=t.reason(g,false);
 if(!err.isEmpty()){r[13]="待人工审核";r[14]=err;}else{String[] v=t.values(g);rules.add(Spec.rule(g,v,t.mask(g,v)));res.add(r);}b.records.add(r);}
 if(!rules.isEmpty()){b.stores.add(s);b.rules.put(n,rules);b.results.put(n,res);b.manual.put(n,mode(n));}}
 if(b.records.isEmpty()){a.msg("原店铺或商品不在当前商品库中");return;}
 confirm("忽略缓存，重查 "+b.records.size()+" 件商品？保留原批次结果。"+(chosen.size()>b.records.size()?"已跳过不存在的商品或门店。":""),()->{t.snapshot(b);Flow.start(a,b,false);});}
 void detail(String s,int i){summaryY=a.sc.getScrollY();detail=s;a.filter=i;move(0);}
 int[] count(List<String> keys){int[] n=new int[4];for(String k:keys){n[0]++;n[Batch.kind(a.record(k))]++;}return n;}
 void results(){
 String id=a.record(a.selected)[0];bid=0;try{bid=Long.parseLong(id.substring(id.lastIndexOf(' ')+1));}catch(Exception ignored){}
 prices.clear();JSONArray snap=Flow.read(p,"snapshot:"+id),heads=snap.optJSONArray(0);
 if(heads!=null)for(int i=2;i<snap.length();i++){JSONArray x=snap.optJSONArray(i);if(x==null)continue;for(int j=0;j<heads.length();j+=2)if(PRICE.equals(heads.optString(j)))prices.put(x.optString(3+heads.length()/2,"legacy"+i),x.optString(3+j/2));}
 LinearLayout h=row(root);tap(h,"‹  ",I,a::onBackPressed).setTextSize(31);left(h,detail==null?"查询结果":"店铺查询结果",21,I);
 List<String> all=a.groupKeys();Map<String,String> errors=new LinkedHashMap<>();for(String k:a.allKeys()){String[] x=a.record(k);if(!Batch.visible(x)&&!x[13].matches("未执行|未查询|"))errors.put(x[2],x[13]);}
 if(detail==null){
 tap(h,"历史记录",G,()->{history=true;move(0);});int[] n=count(all);Set<String> names=new HashSet<>();int hits=0;for(String k:all){String[] r=a.record(k);names.add(r[2]);if(Flow.source(r).equals("历史缓存"))hits++;}
 LinearLayout c=card(root),head=row(c);left(head,"批次概览",18,I);String status=p.getString("state13:"+bid,"历史记录");tap(head,status,G,()->{if(p.contains("job13:"+bid))Flow.actions(a,bid);});
 txt(c,(bid>0?time(Flow.time(bid)):id)+" · "+names.size()+" 家店铺 · "+n[0]+" 件商品",13,S);
 LinearLayout nums=row(c);for(int j=1;j<4;j++){int f=j;LinearLayout x=layout(nums,1);flex(x);x.setGravity(17);txt(x,""+n[j],29,colors[j]);txt(x,labels[j],14,S);x.setOnClickListener(v->detail("",f));}
 line(c);LinearLayout low=row(c);left(low,"使用缓存 "+hits+" 件",13,S);long sec=p.getLong("uxTime:"+bid,-1);if(sec>=0)txt(low,"耗时 "+sec/60+"分"+sec%60+"秒",13,S);
 if(status.equals("未完成")){txt(c,p.getString("uxStop:"+bid,"进度已保留"),14,O);tap(c,"继续查询 ›",G,()->Flow.actions(a,bid));}
 for(String s:errors.keySet())txt(c,s+" · "+errors.get(s),14,R);
 LinearLayout ops=row(root);btn(ops,"价格分析",true,()->a.analysis.open(id));btn(ops,"重新查询",false,()->retry(all));btn(ops,"导出Excel",false,this::export);
 }else{tap(h,"导出Excel",G,()->{if(detail.isEmpty())export();else a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet").putExtra(Intent.EXTRA_TITLE,detail+".xlsx"),34);});txt(root,detail.isEmpty()?"本批全部店铺":detail,16,I);}
 Runnable[] refresh={null};search(query,q->{query=q;refresh[0].run();});LinearLayout body=layout(root,1);
 refresh[0]=()->{body.removeAllViews();foot.removeAllViews();List<String> found=new ArrayList<>();Map<String,List<String>> by=new LinkedHashMap<>();
 for(String k:all){String[] r=a.record(k);if(detail!=null&&!detail.isEmpty()&&!detail.equals(r[2])||!(r[6]+" "+r[5]+" "+r[7]).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))continue;found.add(k);by.computeIfAbsent(r[2],s->new ArrayList<>()).add(k);}
 if(detail==null){
 LinearLayout title=row(body);left(title,"按店铺查看",17,I);tap(title,"横向比价 ›",G,a::compareView);
 for(String s:by.keySet()){int[] n=count(by.get(s));LinearLayout c=card(body);LinearLayout head=row(c);left(head,s,16,I);tap(head,"  ›",S,()->detail(s,0));c.setOnClickListener(v->detail(s,0));
 LinearLayout bar=row(c),stats=row(c);for(int j=1;j<4;j++){int f=j;if(n[j]>0){View seg=new View(a);seg.setBackgroundColor(colors[j]);bar.addView(seg,new LinearLayout.LayoutParams(0,d(7),n[j]));}
 TextView v=tap(stats,labels[j]+" "+n[j],colors[j],()->detail(s,f));v.setTextSize(13);flex(v);}}
 if(by.isEmpty())txt(body,"暂无符合条件的商品",15,S);
 }else{
 int[] n=count(found);LinearLayout tabs=row(body);for(int j=0;j<4;j++){int f=j;TextView x=tap(tabs,labels[j]+" "+n[j],j==a.filter?G:S,()->{a.filter=f;refresh[0].run();a.sc.scrollTo(0,0);});flex(x);x.setTextSize(13);if(j==a.filter){x.setTypeface(null,1);x.setBackground(bg(L,10));}}
 List<String> misses=new ArrayList<>();for(String k:found)if(Batch.kind(a.record(k))==3)misses.add(k);found.removeIf(k->a.filter!=0&&Batch.kind(a.record(k))!=a.filter);
 if(found.isEmpty())txt(body,"暂无符合条件的商品",15,S);
 LinearLayout cards=layout(body,1);lazy(cards,found.size(),i->resultCard(cards,all,found.get(i)));
 LinearLayout ops=row(foot);btn(ops,"重查未找到 ("+n[3]+")",false,()->retry(misses));btn(ops,"人工复核 ("+n[2]+")",true,()->{a.filter=2;refresh[0].run();a.sc.scrollTo(0,0);});}
 };refresh[0].run();}
 String delta(String x,String y){String z=Compare.diff(Compare.amount(x),Compare.amount(y));return z.isEmpty()?"—":(z.startsWith("-")?"-":z.equals("0")?"":"+")+money(z.replace("-",""));}
 void resultCard(LinearLayout l,List<String> all,String k){String[] r=a.record(k);int kind=Batch.kind(r);String base=own(r);LinearLayout c=card(l),h=row(c);left(h,r[6],16,I);TextView badge=txt(h,labels[kind],13,colors[kind]);badge.setBackground(bg(kind==1?L:kind==2?0xfffff3dc:0xffffeaea,8));pad(badge,7,4);
 txt(c,"UPC "+r[5]+(detail.isEmpty()?" · "+r[2]:""),13,S);
 if(kind==1){LinearLayout stats=row(c);metric(stats,"我的价格",money(base),I);metric(stats,"门店现价",money(r[9]),I);String z=delta(r[9],base);metric(stats,"差价",z,z.startsWith("-")?R:z.startsWith("+")?G:S);}
 else{LinearLayout b=row(c);LinearLayout mid=layout(b,1);flex(mid);int n=Review.candidates(r).length();if(kind==2&&n>0)txt(mid,"找到 "+n+" 个相似商品",15,I);txt(mid,Batch.reason(r),14,S);
 TextView action=tap(b,kind==2?"去复核 ›":"重新查询",kind==2?W:G,()->{if(kind==2)a.inspect(all,k);else retry(Collections.singletonList(k));});action.setBackground(bg(kind==2?G:L,10));pad(action,9,4);}
 line(c);LinearLayout low=row(c);left(low,kind==1?r[11]+" · "+time(r[1]):"我的价格 "+money(base),12,S);TextView extra=txt(c,r[7]+"\n"+Flow.source(r)+" · "+time(r[1])+"\n"+r[14]+"\n"+r[15],13,S);extra.setVisibility(8);
 TextView toggle=tap(low,"展开详情 ﹀",S,()->{});toggle.setOnClickListener(v->{boolean show=extra.getVisibility()!=0;extra.setVisibility(show?0:8);toggle.setText(show?"收起详情 ︿":"展开详情 ﹀");if(show){extra.setAlpha(0);extra.animate().alpha(1).setDuration(150);}});}
 void choose(String k,String[] opts){m.choose("请选择",opts,i->{p.edit().putInt(k,i).apply();a.render();});}
 void setting(LinearLayout l,String label,String val,String hint,Runnable run){if(l.getChildCount()>0)line(l);LinearLayout x=row(l);TextView title=txt(x,label,15,I);if(hint!=null)tap(x,"  ⓘ  ",S,()->info(hint));left(x,val,14,G).setGravity(Gravity.END);tap(x,"   ›",S,run);x.setOnClickListener(v->run.run());if(label.startsWith("恢复"))title.setTextColor(R);}
 void set(LinearLayout l,String s,Runnable r){setting(l,s,"",null,r);}
 void settings(){
 header("查询设置");txt(root,"查询配置",18,G);LinearLayout c=card(root);
 setting(c,"默认查询模式",Flow.modes[p.getInt("uxDefault",0)],"仅对未单独设置模式的店铺生效。智能混合按待查商品和已有栏目选择方式。",()->choose("uxDefault",Flow.modes));
 String[] speeds={"0.5×","0.75×","1.0×","1.25×","1.5×"};setting(c,"查询速度",speeds[p.getInt("rate13",2)],null,()->choose("rate13",speeds));
 for(int i=0;i<2;i++){int j=i;setting(c,i==0?"价格缓存有效期":"栏目历史有效期",p.getInt("ttl"+i,Flow.def[i])+(i==0?"小时":"天"),i==0?"有效期内优先使用匹配的历史价格。强制重新查询时忽略缓存。":"用于判断已记录的栏目内容是否仍可参考。",()->Flow.settings(a));}
 set(c,"查询失败重试",()->{history=true;move(0);});set(c,"管理店铺",a::editStores);
 txt(root,"商品匹配",18,G);c=card(root);set(c,"默认匹配规则",t::global);
 set(c,"分组匹配规则",()->{String[] groups=Arrays.copyOfRange(m.groups(),1,m.groups().length);if(groups.length==0){a.msg("暂无分组");return;}m.choose("选择分组",groups,i->t.groupRule(groups[i],-1));});
 set(c,"品类匹配规则",()->m.choose("品类",Spec.types,i->t.configure(null,i)));set(c,"已记住的匹配关系",()->Review.manage(a));
 txt(root,"界面设置",18,G);c=card(root);String[] levels={"紧凑","标准","宽松"};setting(c,"显示密度",levels[p.getInt("uxDensity",1)],null,()->choose("uxDensity",levels));
 set(c,"悬浮窗设置",()->{LinearLayout l=m.form();SeekBar[] bars=new SeekBar[2];for(int i=0;i<2;i++){int j=i;TextView v=txt(l,"",15,I);SeekBar b=bars[i]=new SeekBar(a);b.setMax(80);b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar x){}public void onStopTrackingTouch(SeekBar x){}public void onProgressChanged(SeekBar x,int n,boolean u){v.setText((j==0?"精简":"展开")+"模式透明度 "+n+"%");}});b.setProgress(p.getInt("uxAlpha"+i,i==0?55:45));if(v.length()==0)v.setText((j==0?"精简":"展开")+"模式透明度 0%");l.addView(b);}
 AlertDialog dlg=m.dialog("悬浮窗设置",l,"保存");dlg.getButton(-1).setOnClickListener(v->{p.edit().putInt("uxAlpha0",bars[0].getProgress()).putInt("uxAlpha1",bars[1].getProgress()).apply();dlg.dismiss();a.msg("已保存");});});
 txt(root,"数据管理",18,G);c=card(root);set(c,"缓存管理",()->Flow.settings(a));set(c,"查询历史",()->{history=true;move(0);});set(c,"导入旧版规则 CSV",()->a.pick(2));
 if(p.contains("batchcsv")){set(c,"开始旧版 CSV 查询",()->confirm("开始旧版查询？",()->a.start(false)));if(a.resumable())set(c,"继续旧版批次",()->a.start(true));set(c,"移除旧版规则",()->confirm("移除导入的 CSV 规则？",()->{try{a.loadRules(null);p.edit().remove("batchcsv").apply();a.render();}catch(Exception e){a.msg("加载默认规则失败");}}));}
 set(c,"恢复默认设置",()->confirm("恢复查询模式、速度、有效期、悬浮窗和显示密度？保留商品、规则和记录。",()->{SharedPreferences.Editor ed=p.edit();for(String k:p.getAll().keySet())if(k.matches("ux(Mode:.*|Default|Density|Alpha[01]|X|Y)|rate13|smart13|ttl[0-3]"))ed.remove(k);ed.apply();a.render();}));}
 String historyStore="",historyState="",historyRange="";void historyPage(){header("查询历史");tap(root,"全部任务与续查 ›",G,()->Flow.history(a));
 List<Long> ids=Flow.ids(a);Set<String> names=new TreeSet<>(),states=new TreeSet<>();Map<Long,Set<String>> stores=new HashMap<>();
 ids.removeIf(id->Flow.read(p,"job13:"+id).optBoolean(0));
 for(long id:ids){Set<String> ns=new HashSet<>();JSONArray xs=Flow.read(p,"participants:商品批次 "+id);for(int j=0;j<xs.length();j++)ns.add(xs.optString(j));names.addAll(ns);stores.put(id,ns);states.add(Flow.state(a,id));}
 LinearLayout fl=row(root);filter(fl,"日期",historyRange,Arrays.asList("今天","近7天","近30天"),s->historyRange=s);filter(fl,"店铺",historyStore,names,s->historyStore=s);filter(fl,"状态",historyState,states,s->historyState=s);
 ids.removeIf(id->{long days=java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.parse(Flow.time(id).substring(0,10)),java.time.LocalDate.now());return !historyStore.isEmpty()&&!stores.get(id).contains(historyStore)||!historyState.isEmpty()&&!Flow.state(a,id).equals(historyState)||!historyRange.isEmpty()&&days>=(historyRange.equals("今天")?1:historyRange.equals("近7天")?7:30);});ids.sort(Comparator.comparingInt(id->p.getBoolean("pin13:"+id,false)?0:1));String last="";
 if(ids.isEmpty())txt(root,"暂无 UPC 查询记录",15,S);
 for(long id:ids){String date=Flow.time(id).substring(0,10);long days=java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.parse(date),java.time.LocalDate.now());String group=p.getBoolean("pin13:"+id,false)?"置顶":days==0?"今天":days==1?"昨天":days<7?"近7天":"更早";if(!last.equals(group))txt(root,group,17,I);last=group;
 LinearLayout c=card(root),l=row(c);left(l,p.getString("uxTitle:"+id,time(Flow.time(id))),16,I);txt(l,Flow.state(a,id),14,G);
 List<String> ks=new ArrayList<>();for(int j=0;j<p.getInt("size13:"+id,0);j++){String k="r:"+(id+j);if(p.contains(k)&&Batch.visible(a.record(k)))ks.add(k);}int[] n=count(ks);txt(c,"已命中 "+n[1]+"    待复核 "+n[2]+"    未找到 "+n[3],14,S);
 LinearLayout ops=row(c);btn(ops,"查看结果",false,()->{if(p.contains("r:"+id))openBatch("r:"+id);else Flow.actions(a,id);});btn(ops,"价格分析",false,()->a.analysis.open("商品批次 "+id));tap(ops,"  •••  ",G,()->m.choose("记录操作",new String[]{"任务与续查","重命名","切换置顶","删除记录"},i->{if(i==0)Flow.actions(a,id);if(i==1){EditText e=new EditText(a);new AlertDialog.Builder(a).setTitle("重命名").setView(e).setPositiveButton("保存",(v,j)->{if(e.length()>0)p.edit().putString("uxTitle:"+id,e.getText().toString()).apply();a.render();}).setNegativeButton("取消",null).show();}if(i==2){p.edit().putBoolean("pin13:"+id,!p.getBoolean("pin13:"+id,false)).apply();a.render();}if(i==3)confirm("删除本批结果及续查进度？",()->{Flow.erase(a,id);a.render();});}));}}
 void navigation(int index){
 a.nav.removeAllViews();a.nav.setBackgroundColor(W);pad(a.nav,5,4);String[] ns={"按UPC查","按列表查","价格分析","我的"};
 for(int i=0;i<4;i++){int j=i;LinearLayout item=layout(a.nav,1);flex(item);item.setGravity(17);boolean active=index==i;
 View icon=new View(a){protected void onDraw(Canvas c){Paint z=new Paint(1);z.setColor(active?G:S);z.setStyle(Paint.Style.STROKE);z.setStrokeWidth(2);z.setStrokeCap(Paint.Cap.ROUND);c.scale(getWidth()/46f,getHeight()/30f);c.translate(11,3);
 if(j==0){for(int x:new int[]{2,6,9,14,16,21})c.drawLine(x,4,x,20,z);}
 if(j==1)for(int y=5;y<20;y+=7){c.drawCircle(3,y,0.7f,z);c.drawLine(8,y,21,y,z);}
 if(j==2){for(int x=3;x<23;x+=6)c.drawLine(x,20,x,17-x*.65f,z);}
 if(j==3){c.drawCircle(12,7,5,z);c.drawArc(3,14,21,29,180,180,false,z);}}};
 item.addView(icon,d(46),d(30));if(active)icon.setBackground(bg(L,15));pad(txt(item,ns[i],12,active?G:S),0,1);
 item.setOnClickListener(v->{if(j<2)a.changeTab(j==1);else if(j==2)a.analysis.open(null);else{a.analysis.active=false;m.go(0);}});}}
}