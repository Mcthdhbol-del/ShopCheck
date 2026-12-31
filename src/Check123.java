package local.shopcheck;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import javax.xml.parsers.*;
class Check123 {
 public static void main(String[] args)throws Exception{
  Map<String,Object> obj=new HashMap<>();obj.put("goods12",String.join("",Collections.nCopies(50000,"测试")));obj.put("scope",3);obj.put("flag",true);obj.put("id",9876543210123L);
  ByteArrayOutputStream b=new ByteArrayOutputStream();Archive.write(b,obj);
  assert obj.equals(Archive.load(new ByteArrayInputStream(b.toByteArray())));
  byte[] bytes=b.toByteArray();bytes[bytes.length/3]^=1;
  try{Archive.load(new ByteArrayInputStream(bytes));throw new AssertionError();}catch(IOException ok){}
  Goods g=new Goods();g.defaults();Goods.Row own=new Goods.Row();g.rows.add(own);own.put("商品名称","[谜姬]润滑液60ml");own.put("价格","30");own.put("商品类目","润滑液");
  String[] v=Spec.auto(own);assert Spec.missing(v,5).isEmpty();
  String[] rule=Spec.rule(own,v,5);assert Spec.match(rule,"[谜姬]人体润滑液60ml")==96;assert Spec.match(rule,"[谜姬]润滑液100ml")==0;assert Spec.match(rule,"[谜姬]延时喷剂60ml")==0;
  assert Compare.overall(1,1)==1&&Compare.overall(2,2)==2&&Compare.overall(4,4)==4&&Compare.overall(4,1)==3&&Compare.overall(2,1)==3&&Compare.overall(2,0)==0;
  List<String[]> rows=new ArrayList<>();
  for(String shop:new String[]{"甲店","乙店"}){
   String[] r=new String[18];Arrays.fill(r,"");r[2]=shop;r[6]=own.v("商品名称");r[17]=own.uid;r[13]="人工确认";r[9]=rows.isEmpty()?"¥35.8":"¥25";r[11]="已售300+";rows.add(r);
  }
  Compare c=new Compare(g,Arrays.asList("甲店","乙店"),rows);assert c.shades.get(1)[0]==3;assert c.wide.get(1)[5].equals("5.8")&&c.wide.get(1)[8].equals("-5");
  c.excel(new FileOutputStream("../check123.xlsx"));
  try(ZipFile z=new ZipFile("../check123.xlsx")){
   for(ZipEntry e:Collections.list(z.entries()))DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(z.getInputStream(e));
  }
  System.out.println("archive, rules, prices, workbook OK");
 }
}
