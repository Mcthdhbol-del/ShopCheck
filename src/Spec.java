package local.shopcheck;
import java.util.*;
import java.util.regex.*;
import static local.shopcheck.Goods.*;
final class Spec {
 static String[] types={"避孕套","润滑液","湿巾","情趣内衣","情趣丝袜","男用器具","女用器具","其他"};
 static String[] fields={"品牌","系列 / 款式 / 型号","数量 / 容量 / 尺码","材质","尺寸","系列别名（用 | 分隔）","复核关键词（用 | 分隔）"};
 static int defaults(int i){return i==3||i==4?6:i==5||i==6?3:7;}
 static int type(String t){
  if(t.matches("(?s).*(湿巾|湿纸巾|延时巾|延迟巾).*"))return 2;
  if(t.matches("(?s).*(避孕套|安全套|男用套|保险套|计生套|(?i:byt)).*"))return 0;
  if(t.matches("(?s).*(延时喷|延迟喷|喷剂|喷雾).*"))return 8;
  if(t.matches("(?s).*(润滑液|润滑剂|润滑油).*"))return 1;
  if(t.contains("丝袜"))return 4;
  if(t.matches("(?s).*(内衣|睡裙|兔女郎|女仆装).*"))return 3;
  if(t.matches("(?s).*(男用器具|名器|锁精环|阴茎环|飞机杯|倒模).*"))return 5;
  if(t.matches("(?s).*(女用器具|震动器|震动棒|振动器|跳蛋).*"))return 6;
  return 7;
 }
 static String find(String p,String s){Matcher m=Pattern.compile(p).matcher(s);return m.find()?m.group():"";}
 static String[] auto(Row r){
  String n=r.v(NAME).trim(),brand=n.startsWith("[")?find("^\\[[^\\]]+\\]",n).replace("[","").replace("]","").trim():"";
  String t=n.replaceFirst("^\\[[^\\]]+\\]","");int kind=type(r.v("商品类目"));if(kind==7)kind=type(t);if(kind==8)kind=7;
  String count="(?i)(?<![0-9.])[1-9][0-9]*(?:\\.\\d+)?\\s*(?:ml|毫升|只|片|个|枚|支|件|双|袋|克|g)";
  String size="(?i)均码|大码|小码|中码|(?<![a-z])(?:x{0,3}l|m|s)码?(?![a-z])";
  String spec=find(kind==3||kind==4?size:kind==1?"(?i)\\d+(?:\\.\\d+)?\\s*(?:ml|毫升)":count,t);
  String series=t.split(count,2)[0].split("均码|大码|小码|中码",2)[0].replaceAll("(?i)延[时迟]湿巾|湿巾|润滑液|润滑剂|润滑油|避孕套|安全套|润滑|系列|情趣内衣|丝袜|持久|款|均码|大码|小码|中码|[\\s()（）]","").trim();
  if(!canonical(t).contains(canonical(series)))series=t.split(count,2)[0].split("均码|大码|小码|中码",2)[0].trim();
  if(series.matches(".*[+赠].*")||series.length()>22||series.matches("润薄|超薄|玻尿酸|经典|装|外用|人体|装外用"))series="";
  if(kind==0&&!spec.matches(".*[只片个枚]"))spec="";
  if(kind==2&&!spec.matches(".*[片个枚]"))spec="";
  return new String[]{brand,series,spec,find("聚氨酯|天然乳胶|聚异戊二烯|硅胶",t),find("(?i)\\d+(?:\\.\\d+)?(?:mm|cm|毫米|厘米)",t),series.equals("润薄玻尿酸")?"小水库":"","",types[kind]};
 }
 static String missing(String[] v,int mask){
  if(mask==0)return "未指定条件";
  for(int i=0;i<5;i++)if((mask&(1<<i))!=0&&Core.norm(v[i]).isEmpty())return "缺少"+fields[i].split(" ")[0];
  if((mask&3)==0)return "缺少品牌或款式条件";
  return "";
 }
 static String[] rule(Row r,String[] v,int mask){
  String b=(mask&1)!=0?v[0]:v[1];
  return new String[]{r.v(UPC).isEmpty()?"无条码-"+r.uid:r.v(UPC),r.v(NAME),v[5],v[2],v[6],b,v[1],v[2],"auto_enriched","high",r.v(CODE),v[7],""+mask,v[3],v[4],v[0],r.uid};
 }
 static String canonical(String s){return Batch.normal(s.replaceAll("(?i)毫升","ml").replace("厘米","cm").replace("毫米","mm"));}
 static int match(String[] r,String title){
  int mask=Integer.parseInt(r[12]);if(title.length()<2)return 0;String t=canonical(title);
  if((mask&1)!=0&&!t.contains(canonical(r[15])))return 0;
  boolean uncertain=false;
  if((mask&2)!=0){
   boolean ok=false;
   for(String alias:(r[6]+"|"+r[2]).split("\\|")){
    String x=canonical(alias);if(x.isEmpty())continue;
    if(x.matches("\\d+")?Pattern.compile("(?<!\\d)"+x+"(?!\\d)").matcher(t).find():t.contains(x)){ok=true;break;}
   }
   if(!ok){
    if((mask&1)==0||r[6].matches("[0-9]+")||!canonical(title).replace(canonical(r[15]),"").replaceAll("人体|润滑液|润滑剂|避孕套|安全套|湿巾|[0-9只片个枚装盒]|ml","").isEmpty())return 0;
    uncertain=true;
   }
  }
  int kind=type(title);if(kind==8&&!r[11].equals("其他"))return 0;if(kind!=7&&kind!=8&&!types[kind].equals(r[11])&&!r[11].equals("其他"))return 0;
  if((mask&4)!=0){
   String wanted=r[7].replaceAll("\\s","").replace("毫升","ml").toLowerCase(Locale.ROOT);
   if(wanted.matches("\\d+(只|片|个|枚|支|双|件|袋)?")){
    String num=find("\\d+",wanted);
    Matcher m=Pattern.compile("(?<![.\\d])([1-9]\\d*)\\s*(只|片|个|枚|支|件|双|袋)").matcher(title);
    Set<String> ns=new HashSet<>();while(m.find())ns.add(m.group(1));
    if(ns.size()>1||title.matches(".*(组合装|混合装|加赠|拍一发|[×x*]\\d).*"))return 60;
    if(ns.isEmpty())return 60;
    if(!ns.contains(num))return 0;
   }else if(wanted.endsWith("ml")&&title.matches("(?is).*\\d+\\s*(ml|毫升).*")&&!Pattern.compile("(?<![0-9.])"+Pattern.quote(wanted)).matcher(title.toLowerCase(Locale.ROOT).replace("毫升","ml").replaceAll("\\s","")).find())return 0;else if(!Pattern.compile("(?<![0-9.])"+Pattern.quote(wanted)+"(?![0-9])").matcher(title.toLowerCase(Locale.ROOT).replace("毫升","ml").replaceAll("\\s","")).find())return 60;
  }
  if((mask&8)!=0&&!t.contains(canonical(r[13]))||(mask&16)!=0&&!t.contains(canonical(r[14])))return 60;
  if(uncertain||(mask&6)==0||!Batch.flag(r,title).isEmpty()||r[11].equals("其他")||kind==7||r[6].equals("001")&&r[15].contains("杜蕾斯"))return 60;
  return 96;
 }
}
