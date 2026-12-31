package local.shopcheck;
import java.util.*;
import java.util.zip.*;
import java.io.*;
import javax.xml.parsers.*;
class Check143 {
 public static void main(String[] args)throws Exception{
  Pricing a=new Pricing();a.cost=801;a.fee=1000;a.pack=50;a.other=30;a.minProfit=100;
  a.calculate(Arrays.asList(980L,1460L));assert a.protect==1090&&a.suggest==1090&&a.profit(1090)==100;
  Pricing b=new Pricing();b.cost=1001;b.calculate(Arrays.asList(999L));assert b.suggest==1010;
  Pricing c=new Pricing();c.ref=1;c.calculate(Arrays.asList(1000L,1009L));assert c.suggest==1000&&c.profit(1000)==Market.NONE;
  Pricing d=new Pricing();d.ref=2;d.offset=-100;d.calculate(Arrays.asList(999L,1290L,1670L,5000L));assert d.suggest==1380;
  Pricing z=new Pricing();z.floor=1044;z.calculate(Arrays.asList(1000L));assert z.suggest==1050;
  Pricing s=new Pricing();s.cost=100;s.calculate(Collections.emptyList());assert s.suggest==Market.NONE;
  for(int f:new int[]{0,1,1000,3333,9999})for(long cost=0;cost<2500;cost+=7){
    Pricing x=new Pricing();x.cost=cost;x.minProfit=100;x.fee=f;x.floor=199;x.calculate(Arrays.asList(1234L));
    assert x.suggest%10==0&&x.suggest>=x.floor&&x.profit(x.suggest)>=100;
  }
  Book bk=new Book();bk.row("成本模板","UPC","成本");bk.row("成本模板","001230","0.00");bk.row("多店对比","商品名称","差价");bk.row("多店对比","A & B","+2.90");
  ByteArrayOutputStream out=new ByteArrayOutputStream();bk.write(out);
  Goods g=Goods.read(new ByteArrayInputStream(out.toByteArray()),true);assert g.rows.get(0).v(Goods.UPC).equals("001230");assert Market.cents(g.rows.get(0).v("成本"))==0;
  int count=0;try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(out.toByteArray()))){ZipEntry e;while((e=zip.getNextEntry())!=null){byte[] xml=zip.readAllBytes();DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new ByteArrayInputStream(xml));if(e.getName().startsWith("xl/worksheets"))count++;}}assert count==2;
  assert Flow.part("cost143:one")==9&&Flow.part("undo143")==9;
  System.out.println("143 pricing, missing costs, floors, 1790 protection cases, cost template, XML and backup OK");
 }
}