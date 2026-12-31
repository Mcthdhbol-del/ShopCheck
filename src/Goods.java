package local.shopcheck;
import java.util.*;
import java.io.*;
import java.util.zip.*;
import java.util.regex.*;
import javax.xml.parsers.*;
import org.xml.sax.*;
import org.xml.sax.helpers.DefaultHandler;
final class Goods {
 static final String NAME="商品名称",UPC="UPC编码",PRICE="价格",CODE="店内码",SALE="门店是否在售",INDEX="销售指数";
 static String key(String k){
  if(k.matches("商品名|商品标题|名称"))return NAME;
  if(k.matches("(?i)UPC|商品条码|条形码|条码"))return UPC;
  if(k.matches("商品价格|售价|销售价|本店价格|商品售价|价格[（(]元[）)]"))return PRICE;
  return k;
 }
 static class Row extends LinkedHashMap<String,String>{
  Set<String> dirty=new LinkedHashSet<>(), groups=new LinkedHashSet<>();
  String uid=UUID.randomUUID().toString();int order;
  String v(String k){return getOrDefault(k,"");}
  String brand(){Matcher m=Pattern.compile("^\\[([^\\]]+)\\]").matcher(v(NAME));return m.find()&&!m.group(1).trim().isEmpty()?m.group(1).trim():groups.isEmpty()?"未分组":groups.iterator().next();}
  boolean in(String g){return g.isEmpty()||brand().equals(g)||groups.contains(g);}
  double number(String k){try{return Double.parseDouble(v(k).replaceAll("[¥￥, ]",""));}catch(Exception e){return -1;}}
 }
 List<Row> rows=new ArrayList<>();
 Set<String> custom=new LinkedHashSet<>();
 LinkedHashMap<String,String> heads=new LinkedHashMap<>();
 void defaults(){for(String k:new String[]{NAME,UPC,PRICE,CODE,"商品类目",SALE,INDEX})heads.putIfAbsent(k,k);}
 int merge(Goods in,int how){
  Map<String,Row> map=new HashMap<>();int dup=0;
  for(Row r:rows)map.put(r.v(UPC),r);
  if(rows.isEmpty())heads.clear();
  in.heads.forEach(heads::putIfAbsent);
  int next=rows.stream().mapToInt(x->x.order).max().orElse(0);
  for(Row a:in.rows){
   String code=a.v(UPC);Row r=code.isEmpty()?null:map.get(code);
   if(r==null){r=new Row();rows.add(r);map.put(code,r);r.order=++next;}
   else{dup++;if(how==2)continue;}
   for(String k:in.heads.keySet())if(how==0||!r.dirty.contains(k)){r.put(k,a.v(k));r.dirty.remove(k);}
  }
  return dup;
 }
 static Goods read(InputStream stream)throws Exception{return read(stream,false);} static Goods read(InputStream stream,boolean costs)throws Exception{
  Goods g=new Goods();List<String> ss=new ArrayList<>();List<Map<Integer,String>> data=new ArrayList<>();
  try(ZipInputStream z=new ZipInputStream(stream)){
   ZipEntry en;int budget=24000000;
   while((en=z.getNextEntry())!=null){
    boolean strings=en.getName().equals("xl/sharedStrings.xml"),sheet=en.getName().equals("xl/worksheets/sheet1.xml");
    ByteArrayOutputStream bytes=new ByteArrayOutputStream();byte[] buf=new byte[8192];int len;
    while((len=z.read(buf))!=-1){if((budget-=len)<0)throw new IOException("内容超过24 MB");if(strings||sheet)bytes.write(buf,0,len);}
    if(!strings&&!sheet)continue;
    String xml=new String(bytes.toByteArray(),"UTF-8");
    if(xml.contains("<!DOCTYPE")||xml.contains("<!ENTITY")||xml.indexOf(0)>=0)throw new IOException("不支持的 XML");
    SAXParserFactory f=SAXParserFactory.newInstance();f.setNamespaceAware(true);
    f.newSAXParser().parse(new InputSource(new StringReader(xml)),new DefaultHandler(){
     StringBuilder b=new StringBuilder();boolean capture;String type;int col;Map<Integer,String> row;
     public void startElement(String u,String n,String q,Attributes a)throws SAXException{
      if(n.equals("row")){row=new TreeMap<>();data.add(row);col=-1;}
      if(n.equals("si")||n.equals("c"))b.setLength(0);
      if(n.equals("c")){
       type=a.getValue("t");String ref=a.getValue("r");
       if(ref==null)col++;else{int v=0;for(char c:ref.toCharArray()){if(c<'A'||c>'Z')break;v=v*26+c-64;}col=v-1;}
       if(col<0||col>=16384)throw new SAXException("列号异常");
      }
      if(n.equals("t")||n.equals("v"))capture=true;
     }
     public void characters(char[] c,int i,int l){if(capture)b.append(c,i,l);}
     public void endElement(String u,String n,String q){
      if(n.equals("t")||n.equals("v"))capture=false;
      if(n.equals("si"))ss.add(b.toString());
      if(n.equals("c")&&row!=null&&b.length()>0){
       String v=b.toString();
       if((type==null||type.equals("n"))&&v.matches("[0-9.]+[Ee][+-]?[0-9]{1,3}"))v=new java.math.BigDecimal(v).toPlainString();
       row.put(col,("s".equals(type)?"#":":")+v);
      }
     }
    });
   }
  }
  Map<Integer,String> cols=new LinkedHashMap<>();int line=0;
  for(Map<Integer,String> raw:data){
   line++;if(raw.isEmpty())continue;
   raw.replaceAll((k,v)->v.startsWith("#")?ss.get(Integer.parseInt(v.substring(1))):v.substring(1));
   if(cols.isEmpty()){
    for(int i:raw.keySet()){
     String h=raw.get(i).trim(),k=key(h);if(h.isEmpty())continue;
     if(g.heads.containsKey(k))k=h;
     if(g.heads.put(k,h)!=null)throw new IOException("重复表头 "+h);
     cols.put(i,k);
    }
    if(!costs&&!g.heads.containsKey(NAME))throw new IOException("首行缺少商品名称");
   }else{
    Row r=new Row();cols.forEach((i,k)->r.put(k,raw.getOrDefault(i,"")));
    r.put(UPC,r.v(UPC).trim());if(!costs&&r.v(NAME).trim().isEmpty())throw new IOException("第 "+line+" 行缺少商品名称");
    g.rows.add(r);
   }
  }
  if(g.rows.isEmpty())throw new IOException("未找到商品，请选择 xlsx");return g;
 }
 void excel(OutputStream out,List<Row> rows)throws IOException{
  String rel="http://schemas.openxmlformats.org/officeDocument/2006/relationships";
  String ns="http://schemas.openxmlformats.org/spreadsheetml/2006/main";
  String links="<Relationships xmlns='http://schemas.openxmlformats.org/package/2006/relationships'>";
  String type="application/vnd.openxmlformats-officedocument.spreadsheetml.";
  try(ZipOutputStream z=new ZipOutputStream(out)){
   Core.put(z,"[Content_Types].xml","<Types xmlns='http://schemas.openxmlformats.org/package/2006/content-types'><Default Extension='rels' ContentType='application/vnd.openxmlformats-package.relationships+xml'/><Default Extension='xml' ContentType='application/xml'/><Override PartName='/xl/workbook.xml' ContentType='"+type+"sheet.main+xml'/><Override PartName='/xl/worksheets/sheet1.xml' ContentType='"+type+"worksheet+xml'/></Types>");
   Core.put(z,"_rels/.rels",links+"<Relationship Id='r1' Type='"+rel+"/officeDocument' Target='xl/workbook.xml'/></Relationships>");
   Core.put(z,"xl/workbook.xml","<workbook xmlns='"+ns+"' xmlns:r='"+rel+"'><sheets><sheet name='我的商品' sheetId='1' r:id='r1'/></sheets></workbook>");
   Core.put(z,"xl/_rels/workbook.xml.rels",links+"<Relationship Id='r1' Type='"+rel+"/worksheet' Target='worksheets/sheet1.xml'/></Relationships>");
   StringBuilder b=new StringBuilder("<worksheet xmlns='"+ns+"'><sheetViews><sheetView workbookViewId='0'><pane ySplit='1' topLeftCell='A2' state='frozen'/></sheetView></sheetViews><cols><col min='1' max='2' width='36' customWidth='1'/><col min='3' max='3' width='76' customWidth='1'/><col min='4' max='4' width='16' customWidth='1'/></cols><sheetData>");
   for(int i=-1;i<rows.size();i++){
    Row cells=i<0?null:rows.get(i);b.append("<row>");
    for(String k:heads.keySet()){
     String v=i<0?heads.get(k):cells.v(k);
     if(i>=0&&k.equals(PRICE)&&v.matches("[0-9]+(\\.[0-9]+)?"))b.append("<c><v>").append(v).append("</v></c>");
     else b.append("<c t='inlineStr'><is><t xml:space='preserve'>").append(Core.xml(v)).append("</t></is></c>");
    }
    b.append("</row>");
   }
   Core.put(z,"xl/worksheets/sheet1.xml",b+"</sheetData></worksheet>");
  }
 }
}

