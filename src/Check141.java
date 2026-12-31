package local.shopcheck;
import static local.shopcheck.Market.*;
class Check141 {
 public static void main(String[] args){
  Series a=new Series();a.add(100,1500,"","");a.add(200,1600,"已售300+","");a.add(300,1600,"已售300+","");
  Quote q=new Quote("甲",a,0,500,0,350,100,false,false,0,0);
  assert q.change==0&&q.valid&&q.sold==300;
  Quote old=new Quote("乙",a,0,500,200,350,100,false,false,0,0);
  assert old.expired&&!old.valid&&old.change==100;
  Item one=new Item("x","01",2000,100);one.quotes.add(q);one.quotes.add(old);one.finish();assert one.count==1&&one.kind==1;
  Item tie=new Item("x","02",1700,100);tie.quotes.add(q);tie.finish();assert tie.kind==4;
  Item low=new Item("x","03",1200,100);low.quotes.add(q);low.finish();assert low.kind==2;
  Item mixed=new Item("x","04",1550,0);mixed.quotes.add(q);mixed.quotes.add(new Quote("乙",a,0,150,0,350,100,true,false,0,0));mixed.finish();assert mixed.kind==3;
  assert new Quote("甲",a,301,500,0,350,100,true,false,0,0).point==null;
  assert !new Quote("甲",a,0,500,0,350,100,true,true,0,0).valid;
  assert cents("¥12.90")==1290&&signed(-110).equals("-1.10")&&cents("")==NONE;
  assert baseline(300,0,0)==299;
  assert baseline(300,3,150)==150;
  assert new Quote("甲",a,0,500,0,350,100,false,false,3,150).change==100;
  assert new Quote("甲",a,0,500,0,350,100,false,false,3,400).change==NONE;
  Item absent=new Item("x","05",NONE,0);absent.quotes.add(q);absent.finish();assert absent.kind==5;
  System.out.println("v0.14.1 comparison, expiry, coverage, thresholds, ranges, unchanged price, sales OK");
 }
}
