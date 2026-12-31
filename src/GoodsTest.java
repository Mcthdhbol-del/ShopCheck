package local.shopcheck;
import java.io.*;
class GoodsTest{
 public static void main(String[] args)throws Exception{
 Goods g=new Goods(),in=Goods.read(new FileInputStream(args[0]));
 assert in.rows.size()==300;
 assert g.merge(in,1)==0;
 assert g.rows.stream().filter(r->r.brand().equals("未分组")).count()==4;
 assert g.rows.stream().filter(r->r.v(Goods.UPC).length()==14).count()==9;
 g.heads.put(Goods.PRICE,Goods.PRICE);
 Goods.Row r=g.rows.get(0);r.put(Goods.PRICE,"25.8");r.dirty.add(Goods.PRICE);
 g.excel(new FileOutputStream(args[1]),g.rows);
 Goods b=Goods.read(new FileInputStream(args[1]));
 assert b.rows.size()==300;
 for(int i=0;i<300;i++)for(String k:g.heads.keySet())assert b.rows.get(i).v(k).equals(g.rows.get(i).v(k)):k+i;
 b.rows.get(0).put(Goods.PRICE,"29");b.rows.get(0).put(Goods.INDEX,"3333");
 assert g.merge(b,2)==300&&!r.v(Goods.INDEX).equals("3333");
 assert g.merge(b,1)==300&&r.v(Goods.INDEX).equals("3333")&&r.v(Goods.PRICE).equals("25.8");
 assert g.merge(b,0)==300&&r.v(Goods.PRICE).equals("29");
 assert g.merge(in,0)==300&&r.v(Goods.PRICE).equals("29");
 System.out.println("OK "+g.rows.size()+" "+g.heads);
 }
}
