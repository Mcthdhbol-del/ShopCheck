package local.shopcheck;
import java.util.*;
import java.io.*;
import java.util.zip.*;
import javax.xml.parsers.*;
class Check142{
 public static void main(String[] args)throws Exception{
  assert Pulse.sold("已售300+  ¥98").equals("已售300+");
  assert Pulse.sold("100+人加购").isEmpty();
  assert Pulse.change("已售10","已售15").equals("+5");
  assert Pulse.change("已售15","已售10").equals("-5");
  assert Pulse.change("已售300+","已售400+").equals("档位上升");
  assert Pulse.change("已售300+","已售300+").equals("档位不变");
  assert Pulse.change("已售300+","已售310").equals("口径变化");
  assert Pulse.change("月售100","已售150").equals("不可比较");
  assert Pulse.value("已售1.2万+")==12000;
  assert Pulse.trigger(1000,1000,1000,100,50,2)==0;
  assert Pulse.trigger(1080,1000,1100,100,50,2)==2;
  assert Pulse.trigger(1080,1000,1100,100,50,0)==0;
  assert Pulse.trigger(1000,1000,950,100,50,2)==3;
  assert Pulse.trigger(1000,975,950,100,50,2)==1;
  assert Pulse.trigger(1000,975,900,100,0,2)==0;
  assert !Pulse.group("杜蕾斯001避孕套2只","A").equals(Pulse.group("杜蕾斯001避孕套3只","B"));
  assert !Pulse.group("润滑液60ml","A").equals(Pulse.group("润滑液60ml","B"));
  assert Pulse.group("大象幻久避孕套3只","A").equals(Pulse.group("大象幻久避孕套3只","B"));
  assert Flow.part("follow:门店\n商品")==7;
  Catalog c=new Catalog();c.add("甲","栏","商品","2.1");c.sales("甲","商品","2.1","已售300+");assert c.data.values().iterator().next().sales.equals("已售300+");
  List<String[]> test=Collections.singletonList(new String[]{"甲","栏目","商品 & A","2.10","日期","来源","已售300+"});
  for(int i=0;i<2;i++){
   ByteArrayOutputStream buf=new ByteArrayOutputStream();
   if(i==0)Catalog.excel(buf,test);else Catalog.excel(buf,test,"销量排行",new String[]{"店铺","栏目","商品","价格","日期","来源","销量"});
   boolean found=false;try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(buf.toByteArray()))){ZipEntry z;
    while((z=zip.getNextEntry())!=null){byte[] data=zip.readAllBytes();DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new ByteArrayInputStream(data));
     if(z.getName().endsWith("sheet1.xml")){String xml=new String(data,"UTF-8");assert xml.contains("已售300+")== (i==1);assert xml.contains(i==0?"A1:F2":"A1:G2");found=true;}
    }}assert found;
  }
  System.out.println("142 sales, alerts, groups, backup, legacy and extended XML exports OK");
 }
}