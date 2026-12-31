package local.shopcheck;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.text.Normalizer;
class Core {
 static boolean titleOnly(String[] rule,String t){
  return t.length()<=150&&!t.matches("(?s).*(加购|购物车|领券|选规格|购买|下单|¥|￥|[0-9]元|已售|月售).*")&&strict(rule,t)>=85;
 }

 static String original(String line,String paid){
  String text=line.replaceAll("\\s+","").replace('￥','¥');
  String amount=paid.replaceAll("[¥￥\\s]","");
  if(!amount.matches("\\d+(?:\\.\\d{1,2})?"))return "";
  java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?:折后价?|到手价)?[:：]?¥?(\\d+(?:\\.\\d{1,2})?)(?:元)?(?:原价[:：]?¥?|¥)(\\d+(?:\\.\\d{1,2})?)(?:元)?").matcher(text);
  if(!m.matches())return "";
  java.math.BigDecimal sale=new java.math.BigDecimal(amount);
  return sale.compareTo(new java.math.BigDecimal(m.group(1)))==0&&sale.compareTo(new java.math.BigDecimal(m.group(2)))<0?"¥"+m.group(2):"";
 }

 static boolean category(String text){
  return norm(text).replaceAll("[❤♥️♡]","").matches("杜蕾斯|durex|杜蕾斯durex|durex杜蕾斯");
 }
 static int strict(String[] rule,String title){
  if(rule.length>=11)return Batch.match(rule,title);
  String t=java.text.Normalizer.normalize(title,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replaceAll("\\s","").replace("durex","杜蕾斯");
  if(!rule[0].equals("6923146105016")||!t.contains("杜蕾斯")||!t.contains("大胆爱吧"))return 0;
  if(t.matches(".*(组合|混合|套装|加赠|赠品|买一|[×x*][2-9]|\\+\\d).*"))return 0;
  java.util.regex.Matcher m=java.util.regex.Pattern.compile("([0-9一二三四五六七八九十两百]+)(只|片|枚|个)").matcher(t);
  if(!m.find()||!m.group().matches("(10|十)(只|片)")||m.find())return 0;
  return score(rule,t);
 }

 static boolean shopSearch(CharSequence label){
  return label!=null&&norm(label.toString()).matches("(搜索(店内|本店)?商品|店内搜索)(约?[0-9]+[+]?件(商品)?)?");
 }
 static boolean shopHeader(String target,String confirmed,String header){
  if(!store(target,confirmed))return false;
  if(store(target,header))return true;
  String prefix=brand(header),b=brand(base(target));
  return prefix.length()>b.length()&&brand(target).startsWith(prefix);
 }
 static String cardTitle(String target,String raw){
  String main=brand(base(target)),full=brand(target);
  String clean=raw.replaceAll("\\p{Cf}","").replaceAll("[丨|]"," ").trim();
  String value=brand(clean);
  int start=value.indexOf(main);
  if(main.isEmpty()||start<0||value.indexOf(main,start+main.length())>=0)return "";
  if(!full.equals(main)&&!value.startsWith(full,start))return "";
  if(full.equals(main)&&!value.equals(full))return "";
  int begin=-1;
  for(int i=0;i<clean.length();i++){
   if(brand(clean.substring(i,Math.min(clean.length(),i+base(target).length()+8))).startsWith(main)){begin=i;break;}
  }
  if(begin<0)return "";
  for(int end=begin+1;end<=Math.min(clean.length(),begin+target.length()+16);end++){
   String s=clean.substring(begin,end);
   if(brand(s).equals(full)){
    if(end<clean.length()&&"）)".indexOf(clean.charAt(end))>=0)s+=clean.charAt(end);
    return s;
   }
  }
  return "";
 }
 static int remaining(List<String[]> rows){
  for(int i=0;i<rows.size();i++)if("未执行".equals(rows.get(i)[13]))return i;
  return -1;
 }
 static String[] head={"来源","查询时间","目标门店","官方店名","门店月售原文","UPC","标准品名","商品原文","规格","折后价原文","原价（见来源）","商品销量原文","匹配分","状态","依据","卡片原文","原价来源","已优惠金额"};
 static String norm(String s){return Normalizer.normalize(s,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replaceAll("[\\p{P}\\s]+","");}
 static String base(String s){return s.replaceFirst("[（(].*$","").trim();}
 static String query(String target,String ignored){return base(target);}
 static String checkWord(String target){
  String s=target.trim();int pos=s.indexOf('（'),other=s.indexOf('(');
  if(pos<0||other>=0&&other<pos)pos=other;
  if(pos<0)return s;
  String branch=s.substring(pos+1).split("[）)]",2)[0].trim();
  return norm(branch).isEmpty()?base(s):branch;
 }
 static boolean card(boolean enabled,boolean clickable,int top,int width,int height,int w,int h){
  return enabled&&clickable&&top>=h*.13&&width>=w*.87&&height>=w*.17&&height<=h*.47;
 }
 static int[] freeSpot(int w,int h,int bw,int bh,int gap,int l,int t,int r,int b){
  int right=w-bw-gap,bottom=h-bh-gap;
  for(int y:new int[]{h/3, gap,bottom})for(int x:new int[]{right,gap}){
   if(x<0||y<0||x+bw>w||y+bh>h)continue;
   if(x+bw<=l||x>=r||y+bh<=t||y>=b)return new int[]{x,y};
  }
  return null;
 }
 static final int STORE_LIMIT=3;
 static boolean verifiedName(String target,String actual){
  String t=norm(checkWord(target));
  return !t.isEmpty()&&norm(actual).contains(t);
 }
 static boolean headerArea(String text,int left,int top,int width,int height,int w,int h){
  return w>0&&h>0&&top>=h*.075&&top<=h*.225&&height<h*.075&&left>=w*.12&&left<=w*.42
    &&width>=w*.18&&text.length()>=2&&text.length()<=100&&!text.matches(".*(商家视频|下拉播放|搜索店内|搜索本店).*|评分|月售.*|全部商品");
 }
 static int candidateIndex(int tried,int offset,int count){
  int index=tried-offset;
  return tried>=0&&tried<STORE_LIMIT&&index>=0&&index<count?index:-1;
 }
 static String brand(String s){return norm(s).replace("考拉可可情趣成人用品","可可考拉情趣成人用品");}
 static boolean store(String target,String s){
  String b=base(target);
  String branch=norm(target.substring(b.length()));
  String candidate=brand(s);
  return branch.isEmpty()?candidate.equals(brand(target)):candidate.contains(brand(b))&&candidate.contains(branch);
 }
 static boolean has(String s,String t){
  String q=norm(t);
  if(q.isEmpty())return false;
  if(Character.isDigit(q.charAt(0)))return java.util.regex.Pattern.compile("(?<![0-9])"+java.util.regex.Pattern.quote(q)).matcher(s).find();
  return s.contains(q);
 }
 static int score(String[] rule,String title){
  String n=norm(title);
  for(String x:rule[4].split("\\|"))if(has(n,x))return 0;
  boolean spec=false;
  for(String x:rule[3].split("\\|"))if(has(n,x))spec=true;
  int best=0;
  for(String a:rule[2].split("\\|")){
   if(norm(a).isEmpty())continue;
   boolean all=true;
   for(String t:a.trim().split("\\s+"))if(!has(n,t))all=false;
   int v=n.equals(norm(a))?100:n.contains(norm(a))?96:all?91:0;
   best=Math.max(best,v);
  }
  return spec?best:Math.min(60,best);
 }
 static String decide(int best,int second){
  return best>=85&&best-second>=10?"标题/规格规则命中（未经条码核验）":best>=45?"需人工复核":"未找到匹配商品";
 }
 static boolean valid(String v){
  if(!v.matches("\\d{8}|\\d{12,14}"))return false;
  int sum=0;for(int i=0;i<v.length();i++)sum+=(v.charAt(v.length()-1-i)-48)*(i%2==0?1:3);
  return sum%10==0;
 }
 static String xml(String s){return s.replaceAll("[\\p{Cntrl}&&[^\n\t]]","").replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");}
 static void put(ZipOutputStream z,String path,String v)throws IOException{
  z.putNextEntry(new ZipEntry(path));z.write(v.getBytes("UTF-8"));z.closeEntry();
 }
 static void export(OutputStream out,String[] r)throws IOException{exportAll(out,Collections.singletonList(r));}
 static void exportAll(OutputStream out,List<String[]> all)throws IOException{
  all=new ArrayList<>(all);all.removeIf(a->!Batch.visible(a));if(all.isEmpty())throw new IOException("暂无已查询记录");
  Set<String> names=new LinkedHashSet<>();for(String[] a:all)names.add(a[2]);String[] r=all.get(0);int hit=0,rev=0;for(String[] a:all){if(a[13].startsWith("标题")||a[13].equals("人工确认"))hit++;if(a[13].equals("需人工复核"))rev++;}
  String rel="http://schemas.openxmlformats.org/officeDocument/2006/relationships";
  String ns="http://schemas.openxmlformats.org/spreadsheetml/2006/main";
  String links="<Relationships xmlns='http://schemas.openxmlformats.org/package/2006/relationships'>";
  String type="application/vnd.openxmlformats-officedocument.spreadsheetml.";
  try(ZipOutputStream z=new ZipOutputStream(out)){
   put(z,"[Content_Types].xml","<Types xmlns='http://schemas.openxmlformats.org/package/2006/content-types'><Default Extension='rels' ContentType='application/vnd.openxmlformats-package.relationships+xml'/><Default Extension='xml' ContentType='application/xml'/><Override PartName='/xl/workbook.xml' ContentType='"+type+"sheet.main+xml'/><Override PartName='/xl/worksheets/sheet1.xml' ContentType='"+type+"worksheet+xml'/><Override PartName='/xl/worksheets/sheet2.xml' ContentType='"+type+"worksheet+xml'/></Types>");
   put(z,"_rels/.rels",links+"<Relationship Id='r1' Type='"+rel+"/officeDocument' Target='xl/workbook.xml'/></Relationships>");
   put(z,"xl/workbook.xml","<workbook xmlns='"+ns+"' xmlns:r='"+rel+"'><sheets><sheet name='运行概览' sheetId='1' r:id='r1'/><sheet name='商品明细' sheetId='2' r:id='r2'/></sheets></workbook>");
   put(z,"xl/_rels/workbook.xml.rels",links+"<Relationship Id='r1' Type='"+rel+"/worksheet' Target='worksheets/sheet1.xml'/><Relationship Id='r2' Type='"+rel+"/worksheet' Target='worksheets/sheet2.xml'/></Relationships>");
   for(int k=1;k<=2;k++){
    String[][] rows=k==1?new String[][]{{"门店核对","商品查询"},{"来源",r[0]},{"时间",r[1]},{"门店",String.join(" / ",names)},{"任务数",""+all.size()},{"命中",""+hit},{"待复核",""+rev},{"其他",""+(all.size()-hit-rev)}}:Batch.sheet(all);
    StringBuilder b=new StringBuilder("<worksheet xmlns='"+ns+"'><cols><col min='1' max='18' width='38' customWidth='1'/></cols><sheetData>");
    for(String[] row:rows){b.append("<row>");for(String v:row)b.append("<c t='inlineStr'><is><t xml:space='preserve'>").append(xml(v)).append("</t></is></c>");b.append("</row>");}
    put(z,"xl/worksheets/sheet"+k+".xml",b+"</sheetData></worksheet>");
   }
  }
 }
}
















