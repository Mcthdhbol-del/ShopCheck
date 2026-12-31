package local.shopcheck;
import java.util.*;
import java.util.regex.*;
import java.io.*;
class Batch {
 static int entryX(int width,int buttonLeft){
  return width>0&&buttonLeft>width*.6&&buttonLeft<width?buttonLeft/2:-1;
 }
 static boolean home(String s){
  return s.contains("外卖")&&s.contains("团购")&&(s.contains("闪购")||s.contains("酒店"))&&!s.contains("附近商家\n神券");
 }
 static boolean cleared(boolean hint,CharSequence text){
  return hint||text==null||text.length()==0;
 }
 static boolean submitButton(String text,int x,int y,int right,int cy,int height,int width){
  return text.replaceAll("\\s","").matches("搜索(按钮)?")&&x>right&&x<width&&Math.abs(y-cy)<=height*.75;
 }

 static boolean nextSection(String current,String heading,Map<String,Integer> order){
  if(brand(current,heading)||!order.containsKey(heading))return false;
  for(String name:order.keySet())if(brand(current,name))return order.get(heading)>order.get(name);
  return false;
 }

 static boolean cardEvidence(String text){
  return text.length()<=460&&!text.contains("起送")&&Pattern.compile("[¥￥]\\s*\\d").matcher(text).find()
    ;
 }
 static int searchState(String page,String word,boolean hasCard){
  if(word.isEmpty()||!page.contains(word)||page.matches("(?s).*(验证码|滑块|安全验证|请求异常|访问频繁).*"))return 0;
  boolean sort=page.contains("综合排序")||page.contains("销量优先")||page.contains("价格排序");
  if(sort&&hasCard)return 1;
  if(page.matches("(?s).*(没有找到相关商品|未找到相关商品|暂无相关商品|没有搜索结果).*"))return -1;
  return 0;
 }
 static String money(java.math.BigDecimal v){return "¥"+v.stripTrailingZeros().toPlainString();}
 static void listPrice(String[] row,String card){
  row[9]=price(card);row[10]="";row[16]="未获取";row[17]="";
  String t=card.replace('￥','¥');
  Matcher direct=Pattern.compile("原价\\s*[:：]?\\s*¥?\\s*(\\d+(?:\\.\\d{1,2})?)(?![\\d.])").matcher(t);
  if(direct.find()){
   String v=direct.group(1);
   if(!direct.find()){row[10]=money(new java.math.BigDecimal(v));row[16]="列表明示原价";}
   return;
  }
  if(row[9].isEmpty()||t.matches("(?s).*(会员价|券后|起购价|每件价|单价起|满\\s*\\d+\\s*减).*"))return;
  Matcher discount=Pattern.compile("已优惠\\s*[:：]?\\s*(?:¥\\s*(\\d+(?:\\.\\d{1,2})?)(?![\\d.%％折])|(\\d+(?:\\.\\d{1,2})?)\\s*元)").matcher(t);
  if(!discount.find())return;
  String value=discount.group(1)==null?discount.group(2):discount.group(1);
  if(discount.find()||t.indexOf("已优惠")!=t.lastIndexOf("已优惠"))return;
  java.math.BigDecimal saved=new java.math.BigDecimal(value);
  if(saved.signum()<=0)return;
  row[17]=money(saved);row[10]=money(new java.math.BigDecimal(row[9].substring(1)).add(saved));
  row[16]="推算（售价＋已优惠）";
 }
 static List<String[]> parse(String text)throws Exception{
  BufferedReader b=new BufferedReader(new StringReader(text.replace("\ufeff","")));
  String[] h=b.readLine().split(",",-1);
  List<String[]> out=new ArrayList<>();Set<String> ids=new HashSet<>();int line=1;
  for(String s;(s=b.readLine())!=null;){
   line++;if(s.trim().isEmpty())continue;
   String[] f=s.split(",",-1);
   if(f.length!=h.length)throw new Exception("第"+line+"行列数不符");
   Map<String,String> m=new HashMap<>();
   for(int i=0;i<h.length;i++)m.put(h[i].trim(),f[i].trim());
   if("0".equals(m.get("enabled"))||"unresolved".equals(m.get("status")))continue;
   String[] keys={"upc","standard_name","search_keywords","spec_include","exclude_keywords","brand","series","spec","status","confidence","store_code"};
   String[] r=new String[keys.length];
   for(int i=0;i<r.length;i++){r[i]=m.getOrDefault(keys[i],"");if(i!=4&&i!=10&&r[i].isEmpty())throw new Exception("第"+line+"行缺少"+keys[i]);}
   r[0]=r[0].replaceAll("[ -]","");
   if(!Core.valid(r[0])||!ids.add(r[0]))throw new Exception("第"+line+"行条码错误或重复");
   if(!"1".equals(m.get("enabled"))||!r[8].matches("verified|auto_enriched|needs_review")||!r[9].matches("low|medium|high"))throw new Exception("第"+line+"行状态异常");
   out.add(r);
  }
  if(out.size()<1||out.size()>30)throw new Exception("测试版支持 1–30 条");
  return out;
 }
 static String normal(String t){return Core.norm(t).replace("durex","杜蕾斯").replace("jissbon","杰士邦").replaceAll("[❤♥️♡]","");}
 static boolean brand(String b,String t){String v=normal(t).replaceAll("[^\\p{L}\\p{N}]","");String z=normal(b);return v.equals(z)||v.equals(z+z)||v.matches(Pattern.quote(z)+"(?:专区|系列|品牌|避孕套|安全套|官方|旗舰店|套套|热卖|推荐|新品|成人用品|情趣用品|[0-9]+件?){1,3}")||("大象".equals(z)&&v.matches("大象[a-z]{1,12}|[a-z]{1,12}大象"));}
 static boolean conflict(String[] r,String title){
  return r[1].contains("避孕套")&&normal(title).matches(".*(延时巾|湿巾|湿纸巾|喷雾|清洁巾|按摩油).*");
 }
 static String price(String s){
  String v=s.replaceAll("\\s","").replace('￥','¥');
  v=v.replaceAll("(?:已优惠|已省|立减|直降|最高报销|原价)[:：]?¥?\\d+(?:\\.\\d+)?元?","");
  v=v.replaceAll("¥\\d+(?:\\.\\d+)?(?:会员价|券后价|起购价)","").replaceAll("(?:会员价|券后价)[:：]?¥\\d+(?:\\.\\d+)?","");
  Matcher m=Pattern.compile("¥\\d+(?:\\.\\d+)?").matcher(v);
  if(!m.find())return "";
  String first=m.group();
  return m.find()?"":money(new java.math.BigDecimal(first.substring(1)));
 }
 static String flag(String[] r,String title){
  for(String w:r[4].split("\\|"))if(!normal(w).isEmpty()&&Core.has(normal(title),normal(w)))return w;
  return "";
 }
 static Set<String> numbers(String title){
  String v=java.text.Normalizer.normalize(title,java.text.Normalizer.Form.NFKC)
    .replaceAll("[¥￥]\\s*\\d+(?:\\.\\d+)?|\\d+(?:\\.\\d+)?\\s*(?:元|人|折|%|件已售)|(?:月售|已售)\\s*\\d+|\\d+\\.\\d+"," ");
  Set<String> out=new LinkedHashSet<>();
  Matcher m=Pattern.compile("(?<!\\d)[1-9]\\d*(?!\\d)").matcher(v);
  while(m.find())out.add(m.group());
  return out;
 }
 static int match(String[] r,String title){
  if(r.length>=17)return Spec.match(r,title);
  String t=normal(title);
  if(!t.contains(normal(r[5])))return 0;
  boolean ok=false;
  for(String alias:r[2].split("\\|")){
   boolean all=true;
   for(String q:alias.trim().split("\\s+"))if(!Core.has(t,normal(q)))all=false;
   if(all&&!normal(alias).equals(normal(r[5])))ok=true;
  }
  if(!ok)return 0;
  if(conflict(r,title))return 0;
  Set<String> counts=numbers(title),wanted=numbers(r[7]);
  boolean spec=false;
  if(!wanted.isEmpty()){
   if(counts.size()>1||title.matches("(?s).*(组合装|混合装|加赠|[×x*][2-9]|\\+\\d|[一二三四五六七八九十两]+[只片枚个]).*"))return 60;
   spec=!Collections.disjoint(counts,wanted);
   if(!spec&&!counts.isEmpty())return 0;
  }else{
   for(String w:r[3].split("\\|"))if(Core.has(t,normal(w)))spec=true;
  }
  if(!flag(r,title).isEmpty())return 60;
  if(!spec||!t.contains(normal(r[6]))||r[8].equals("needs_review")||(!r[8].equals("verified")&&!r[9].equals("high")))return 60;
  return 96;
 }
 static int score(List<String[]> rules,String[] rule,String title){
  int x=match(rule,title);if(x<85)return x;
  for(String[] other:rules)if(!other[0].equals(rule[0])&&match(other,title)>0)return 60;
  return x;
 }
 static String[] causes={"未找到商品","系列不符","品类不符","规格不符","价格缺失"};
 static int miss(String[] rule,String title){
  String s=normal(title);
  if(!s.contains(normal(rule[5]))||!s.matches(".*(避孕套|安全套|湿巾|延时巾|喷雾|内衣|兔女郎).*"))return 0;
  if(!s.contains(normal(rule[6])))return 1;
  if(conflict(rule,title))return 2;
  return 3;
 }
 static boolean visible(String[] r){return !r[13].matches("未执行|未查询|门店不符|未找到门店|门店超时|未发现分类|");}
 static int kind(String[] r){
  if(r[13].equals("需人工复核")||r[13].equals("待人工审核"))return 2;
  return r[13].startsWith("标题")||r[13].equals("人工确认")?1:3;
 }
 static String state(String[] r){return new String[]{"全部","已命中","待复核","失败"}[kind(r)];}
 static String reason(String[] r){
  String s=r[13],v=r[14];if(v.matches("疑似下架|本次未找到|连续2次未找到"))return v;if(s.equals("待人工审核")||s.equals("查询失败"))return v;
  if(kind(r)==1)return "";
  if(s.equals("候选不符")||s.equals("本店无此商品"))return s;
  for(String cause:causes)if(v.endsWith("· "+cause))return cause;
  if(v.contains("多个")||v.contains("其他候选"))return "多个候选";
  if(v.contains("排除词"))return "标题待核对";
  if(v.contains("价格缺失")||v.contains("未读全")||kind(r)==2&&r[9].isEmpty())return "价格缺失";
  if(kind(r)==2)return v.contains("规格不明")?"规格不明":"相似商品";
  if(v.contains("达到浏览上限"))return "浏览未完成";
  if(v.contains("超时"))return "页面超时";
  if(v.contains("验证"))return "需要验证";
  if(v.contains("中断")||s.contains("中断"))return "查询中断";
  return "未找到商品";
 }
 static String[][] sheet(List<String[]> all){
  List<String[]> out=new ArrayList<>();
  out.add(new String[]{"查询时间","门店名称","UPC","标准品名","实际品名","当前价格","销量","查询状态","失败或复核原因"});
  for(String[] a:all)if(visible(a))out.add(new String[]{a[1],a[2],a[5],a[6],a[7],a[9],a[11],state(a),reason(a)});
  return out.toArray(new String[0][]);
 }
}
