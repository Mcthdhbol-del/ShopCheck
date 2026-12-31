package local.shopcheck;
import java.util.*;
import java.math.BigDecimal;
import java.io.*;
import java.util.zip.*;
final class Catalog {
 static String key(String s){return Core.norm(s).replaceAll("[\\p{S}\\p{M}\\p{Cf}]","");}
 static boolean matches(String actual,String word){String k=key(word);return !k.isEmpty()&&key(actual).contains(k);}
 static List<String> select(Collection<String> names,Collection<String> words){
  List<String> out=new ArrayList<>();
  for(String s:names)for(String q:words)if(matches(s,q)){out.add(s);break;}
  return out;
 }
 static String price(String s){
  s=s.replaceAll("[\\s￥¥]","");
  if(!s.matches("[0-9]+(?:\\.[0-9]+)?"))return "";
  return new BigDecimal(s).stripTrailingZeros().toPlainString();
 }
 static class Item{
  String sales="",store,title,price,time=java.time.LocalDateTime.now().withNano(0).toString(),source="实际读取";LinkedHashSet<String> groups=new LinkedHashSet<>();
  Item(String s,String t,String p){store=s;title=t;price=p;}
 }
 LinkedHashMap<String,Item> data=new LinkedHashMap<>();
 int merges;
 void add(String store,String cat,String title,String raw){
  String p=price(raw);title=title.trim();if(title.isEmpty()||p.isEmpty())return;
  String k=store+"\u0000"+title+"\u0000"+p;
  Item it=data.get(k);if(it==null){it=new Item(store,title,p);data.put(k,it);}
  if(it.groups.add(cat)&&it.groups.size()>1)merges++;
 }
 void stamped(String store,String cat,String title,String raw,String time,String source){
  add(store,cat,title,raw);Item it=data.get(store+"\u0000"+title.trim()+"\u0000"+price(raw));if(it!=null){it.time=time;it.source=source;}
 }
 void sales(String store,String title,String raw,String s){
  Item it=data.get(store+"\u0000"+title.trim()+"\u0000"+price(raw));if(it!=null&&!s.isEmpty())it.sales=s;
 }
 static void excel(OutputStream out,List<String[]> rows)throws IOException{List<String[]> trimmed=new ArrayList<>();for(String[] x:rows)trimmed.add(x.length>6?Arrays.copyOf(x,6):x);excel(out,trimmed,"列表查询",new String[]{"门店名称","栏目名称","商品名称","当前价格","查询时间","数据来源"});}
 static void excel(OutputStream out,List<String[]> rows,String sheet,String[] header)throws IOException{
  String rel="http://schemas.openxmlformats.org/officeDocument/2006/relationships";
  String ns="http://schemas.openxmlformats.org/spreadsheetml/2006/main";
  String links="<Relationships xmlns='http://schemas.openxmlformats.org/package/2006/relationships'>";
  String type="application/vnd.openxmlformats-officedocument.spreadsheetml.";
  try(ZipOutputStream z=new ZipOutputStream(out)){
   Core.put(z,"[Content_Types].xml","<Types xmlns='http://schemas.openxmlformats.org/package/2006/content-types'><Default Extension='rels' ContentType='application/vnd.openxmlformats-package.relationships+xml'/><Default Extension='xml' ContentType='application/xml'/><Override PartName='/xl/workbook.xml' ContentType='"+type+"sheet.main+xml'/><Override PartName='/xl/worksheets/sheet1.xml' ContentType='"+type+"worksheet+xml'/></Types>");
   Core.put(z,"_rels/.rels",links+"<Relationship Id='r1' Type='"+rel+"/officeDocument' Target='xl/workbook.xml'/></Relationships>");
   Core.put(z,"xl/workbook.xml","<workbook xmlns='"+ns+"' xmlns:r='"+rel+"'><sheets><sheet name='"+sheet+"' sheetId='1' r:id='r1'/></sheets></workbook>");
   Core.put(z,"xl/_rels/workbook.xml.rels",links+"<Relationship Id='r1' Type='"+rel+"/worksheet' Target='worksheets/sheet1.xml'/></Relationships>");
   StringBuilder b=new StringBuilder("<worksheet xmlns='"+ns+"'><sheetViews><sheetView workbookViewId='0'><pane ySplit='1' topLeftCell='A2' state='frozen'/></sheetView></sheetViews><cols><col min='1' max='2' width='36' customWidth='1'/><col min='3' max='3' width='76' customWidth='1'/><col min='4' max='4' width='16' customWidth='1'/><col min='5' max='20' width='24' customWidth='1'/></cols><sheetData>");
   for(int i=-1;i<rows.size();i++){
    String[] cells=i<0?header:rows.get(i);b.append("<row>");
    for(int j=0;j<cells.length;j++)if(j==3&&i>=0)b.append("<c><v>").append(price(cells[j])).append("</v></c>");
    else b.append("<c t='inlineStr'><is><t>").append(Core.xml(cells[j])).append("</t></is></c>");
    b.append("</row>");
   }
   Core.put(z,"xl/worksheets/sheet1.xml",b+"</sheetData><autoFilter ref='A1:"+(char)('A'+header.length-1)+(rows.size()+1)+"'/></worksheet>");
  }
 }
}

