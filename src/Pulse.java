package local.shopcheck;
import java.util.*;
import java.util.regex.*;
import java.math.*;
final class Pulse {
 static final Pattern SALE=Pattern.compile("(已售|月售)\\s*([0-9]+(?:\\.[0-9]+)?)(万?)(\\+?)");
 static String sold(String s){Matcher m=SALE.matcher(s);return m.find()?m.group():"";}
 static long value(String s){Matcher m=SALE.matcher(s);if(!m.find())return -1;try{return new BigDecimal(m.group(2)).movePointRight(m.group(3).isEmpty()?0:4).longValueExact();}catch(Exception e){return -1;}}
 static String change(String a,String b){
  long x=value(a),y=value(b);if(x<0||y<0||a.contains("月售")!=b.contains("月售"))return "不可比较";
  if((a+b).matches("(?s).*[+万].*")){
   boolean ax=a.contains("+")||a.contains("万"),by=b.contains("+")||b.contains("万");
   if(ax&&by)return y>x?"档位上升":y<x?"档位下降":"档位不变";
   return by&&y>x?"档位上升":ax&&y<x?"档位下降":"口径变化";
  }
  return (y>x?"+":"")+(y-x);
 }
 static boolean passes(long diff,long up,long down){return diff>0?up>0&&diff>=up:diff<0&&down>0&&-diff>=down;}
 static int trigger(long prev,long base,long cur,long up,long down,int mode){
  if(prev<0||base<0||cur<0||cur==prev)return 0;
  return (mode!=1&&passes(cur-prev,up,down)?1:0)|(mode!=0&&passes(cur-base,up,down)?2:0);
 }
 static String canonical(String title){return java.text.Normalizer.normalize(title,java.text.Normalizer.Form.NFKC).replaceAll("\\s+","").toLowerCase(Locale.ROOT);}
 static String brand(String title){
  Matcher m=Pattern.compile("^[\\[【]([^\\]】]{1,12})[\\]】]").matcher(title);
  for(String b:new String[]{"杜蕾斯","杰士邦","大象","冈本","谜姬","倍力乐","名流","第六感","相模","倍耐力"})if(title.contains(b))return b;
  return m.find()?m.group(1):"未识别";
 }
 static String category(String t){int n=Spec.type(t);return n==8?"喷剂":Spec.types[n];}
 static String group(String title,String id){
  String s=canonical(title);return (s.contains("杜蕾斯")&&s.contains("001"))||brand(title).equals("未识别")||category(title).equals("其他")||!s.matches(".*\\d+(只|个|片|ml|毫升|支|件|枚|盒|袋).*")?"id:"+id:"title:"+s;
 }
}