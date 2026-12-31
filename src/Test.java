package local.shopcheck;
import java.io.*;
import java.nio.file.*;
class Test {
 public static void main(String[] args)throws Exception{
 java.util.List<String[]> rules=Batch.parse(new String(Files.readAllBytes(Paths.get("assets/rules.csv")),"UTF-8"));
 assert rules.size()==9;
 for(String suffix:new String[]{"（铜山店","（铜山店）","(铜山店)","(铜山店","（铜山店)"}){
  String input="考拉可可情趣成人用品"+suffix;
  assert Core.query(input,null).equals("考拉可可情趣成人用品");
  assert Core.checkWord(input).equals("铜山店");
  assert Core.verifiedName(input,"品牌·铜山店");
  assert !Core.verifiedName(input,"考拉可可情趣成人用品（徐州店）");
 }
 assert Core.checkWord("夜小二").equals("夜小二");
 assert Core.card(true,true,470,1080,650,1080,2400);
 assert !Core.card(true,false,470,1080,650,1080,2400);
 assert !Core.card(true,true,694,244,386,1080,2400);
 int[] spot=Core.freeSpot(1080,2320,684,102,30,0,226,1080,387);
 assert spot!=null&&spot[1]>387;
 assert Core.freeSpot(1080,2200,680,800,30,0,0,1080,2200)==null;
 assert Core.verifiedName("考拉可可情趣成人用品","品牌·考拉可可情趣成人用品（24小时营业）");
 assert !Core.verifiedName("考拉可可情趣成人用品","考拉情趣成人用品");
 assert !Core.verifiedName("","任何商店");
 assert !Core.headerArea("下拉播放商家视频",372,201,306,48,1080,2400);
 assert Core.headerArea("夜小二情趣成人用品(N01徐州店)",246,303,834,79,1080,2400);
 assert Core.headerArea("考拉可可情趣成人用品（铜山店.避孕套飞机杯跳蛋）",246,303,726,79,1080,2400);
 for(int i=0;i<3;i++)assert Core.candidateIndex(i,0,4)==i;
 assert Core.candidateIndex(3,0,4)==-1;
 assert Core.candidateIndex(2,1,2)==1;
 assert Core.candidateIndex(1,0,1)==-1;
 assert Core.verifiedName("考拉可可情趣成人用品（铜山店）","考拉可可情趣成人用品（铜山店.避孕套飞机杯跳蛋）");
 assert !Core.verifiedName("考拉可可情趣成人用品（铜山店）","考拉可可情趣成人用品（徐州店）");
 assert !Core.verifiedName("夜小二情趣成人用品(N01徐州店)","夜小二情趣成人用品(N03徐州店)");
 assert Core.verifiedName("夜小二成人(M99店.避孕套.飞机杯）","夜小二成人（M99店.避孕套.飞机杯.情趣内衣）");
 assert Batch.price("商品26.9元\n￥\n23.9\n已优惠¥25.1").equals("¥23.9");
 assert Batch.price("¥32.8已优惠¥16.2").equals("¥32.8");
 assert Core.cardTitle("考拉可可情趣成人用品（铜山店）",String.join("","考拉","可可\u200b情趣","成人用品","（铜山店·避孕套")).contains("铜山店");
 String shopTest="考拉可可情趣成人用品（铜山店）",baseTest=Core.base(shopTest);
 assert Core.cardTitle(shopTest,baseTest+" (铜山店·避孕套) 月售700+"+new String(new char[180]).replace((char)0,'品')).contains("铜山店");
 assert Core.cardTitle(shopTest,baseTest+" 徐州店 月售2000+").isEmpty();
 assert Core.cardTitle(shopTest,baseTest+" 徐州店 "+baseTest+" 铜山店").isEmpty();
 assert Core.cardTitle(shopTest,baseTest+" 铜山店").contains("铜山店");
 assert Core.cardTitle(baseTest,baseTest+" 铜山店").isEmpty();
 assert Batch.home("外卖 团购 酒店/旅行 闪购")&&!Batch.home("外卖 首页 自取 神券 订单");
 assert Batch.entryX(355,292)==146&&Batch.entryX(1080,900)==450&&Batch.entryX(350,150)<0;
 assert Batch.cleared(true,"深夜")&&Batch.cleared(false,"")&&!Batch.cleared(false,"旧店名");
 assert Core.store("乙门店","乙门店")&&!Core.store("乙门店","乙门店（南店）");
 java.util.List<String[]> multi=new java.util.ArrayList<>();
 for(String shop:new String[]{"铜山店","乙门店","丙门店"})for(String[] rule:rules){
  String[] rec=Sample.make();rec[2]=shop;rec[5]=rule[0];rec[13]="未执行";multi.add(rec);
 }
 for(int i=0;i<27;i++){assert Core.remaining(multi)==i;multi.get(i)[13]="需人工复核";}
 assert Core.remaining(multi)==-1;
 multi.get(12)[13]="未执行";assert Core.remaining(multi)==12;
 multi.get(13)[13]="门店不符";
 assert Batch.sheet(multi).length==26;
 assert Batch.sheet(multi)[0].length==9;
 assert Batch.miss(rules.get(2),"杜蕾斯大胆爱吧避孕套3只")==3;
 assert Batch.miss(rules.get(3),"大象幻久延时巾3片")==2;
 assert !Batch.visible(multi.get(12))&&!Batch.visible(multi.get(13));
 assert Batch.cardEvidence("大象幻久3只 ¥32.8");
 Core.exportAll(new FileOutputStream("../multi.xlsx"),multi);
 String card="[大象]哎呦果冻润滑避孕套1只003果冻套玻尿酸安全套byt\n超60人加购\n¥08.8\n已优惠¥29.2\n已售52";
 String page="大象\n搜索\n历史搜索\n大象幻久\n热门搜索\n综合排序\n销量优先\n"+card;
 assert Batch.searchState(page,"大象",Batch.cardEvidence(card))==1;
 assert Batch.searchState(page,"大象",false)==0;
 assert Batch.searchState(page+"\n安全验证","大象",true)==0;
 {String[] p=new String[Core.head.length];assert p.length==18;
 Batch.listPrice(p,card);assert p[9].equals("¥8.8")&&p[10].equals("¥38")&&p[16].startsWith("推算")&&p[17].equals("¥29.2");
 Batch.listPrice(p,"¥25.8 已优惠¥22.2");assert p[10].equals("¥48");
 Batch.listPrice(p,"¥28.8 原价¥68 已优惠¥29.2");assert p[10].equals("¥68")&&p[16].startsWith("列表");
 Batch.listPrice(p,"￥0.1 已优惠0.2元");assert p[10].equals("¥0.3");
 for(String item:new String[]{"¥28.8","¥28.8 最高报销4.32元","¥66.8 ¥61.8会员价","¥28.8 满49减6","¥28.8 已优惠¥4 已优惠¥6","¥28.8 已优惠30%" }){
  Batch.listPrice(p,item);assert p[10].isEmpty()&&p[16].equals("未获取"):item;
 }
 assert Batch.submitButton("搜索",1986,366,1642,366,184,2160);
 assert Batch.submitButton("搜 索",480,85,425,84,48,900);
 assert !Batch.submitButton("搜索",993,2150,821,183,92,1080);
 assert !Batch.submitButton("大象",993,183,821,183,92,1080);
 assert !Batch.submitButton("搜索",800,183,821,183,92,1080);
 } assert Batch.submitButton("搜索",993,183,821,183,92,1080);
 assert Batch.submitButton("搜索",319,31,159,31,30,344);
 assert !Batch.submitButton("搜索",319,121,159,31,30,344);
 assert !Batch.submitButton("清除",278,31,159,31,30,344);
 assert !Batch.submitButton("搜索",31,31,159,31,30,344);
 java.util.Map<String,Integer> menu=new java.util.HashMap<>();
 menu.put("杜蕾斯",1);menu.put("杰士邦",2);menu.put("冈本",3);
 assert Batch.nextSection("杜蕾斯","杰士邦",menu);
 assert !Batch.nextSection("杜蕾斯","杜蕾斯",menu);
 assert !Batch.nextSection("杰士邦","杜蕾斯",menu);
 assert !Batch.nextSection("杜蕾斯","杰士邦零感1只",menu);
 assert Batch.match(rules.get(3),"大象幻久延迟湿巾3片")==0;
 assert Batch.match(rules.get(3),"大象幻久延时湿巾3片")==0;
 assert Batch.searchState("大象\n历史搜索\n热门搜索","大象",false)==0;
 assert Batch.searchState("大象\n搜索\n综合排序\n加载中","大象",false)==0;
 assert Batch.searchState("大象\n综合排序\n已售52\n¥8.8","大象",true)==1;
 assert Batch.searchState("大象\n暂无相关商品","大象",false)==-1;
 assert Batch.searchState("杰士邦\n综合排序\n已售52\n¥8.8","大象",true)==0;
 for(String unit:new String[]{"只","个","枚","片","支",""})assert Batch.score(rules,rules.get(2),"杜蕾斯大胆爱吧10"+unit)==96:unit;
 assert Batch.score(rules,rules.get(2),"杜蕾斯大胆爱吧超薄10个")==60;
 assert Batch.match(rules.get(2),"杜蕾斯大胆爱吧110个")==0;
 assert Batch.match(rules.get(2),"杜蕾斯大胆爱吧10个3片")==60;
 assert Batch.numbers("001润滑2个003 ¥66.8 已售52").toString().equals("[2]");
 assert Batch.brand("大象","大象🐘");
 assert Batch.brand("杰士邦","杰士邦 JISSBON");
 assert Batch.price("¥22.8已优惠¥36.2 已售12").equals("¥22.8");
 assert Batch.price("¥\n8.8\n已优惠\n¥29.2 已售52").equals("¥8.8");
 assert Batch.price("￥3.2已优惠￥15.8 已售49").equals("¥3.2");
 assert Batch.price("¥66.8 ¥61.8会员价 已售2").equals("¥66.8");
 assert Batch.price("¥28.8 最高报销4.32元").equals("¥28.8");
 assert Batch.score(rules,rules.get(3),"[大象]幻久外用延时巾3片/盒男用便携式温和不刺激持久湿巾")==0;
 assert Batch.score(rules,rules.get(4),"[大象]哎呦果冻润滑避孕套1只003果冻套玻尿酸安全套byt")==96;
 assert Batch.score(rules,rules.get(5),"[杰士邦]零感玻尿酸避孕套1只零感超薄安全套套成人用品")==96;
 for(int k=7;k<9;k++)assert Batch.score(rules,rules.get(k),"[杜蕾斯]001润滑避孕套2只阻隔hpv超薄裸感水润安全套套")==60;
 String[] demos={"杜蕾斯润薄玻尿酸3只","杜蕾斯润薄玻尿酸12只","杜蕾斯大胆爱吧10只","拍一发5只大象幻久3只","大象哎呦果冻1只","杰士邦零感1只","其他品牌兔女郎均码","杜蕾斯001避孕套2只","杜蕾斯001避孕套2只"};
 int[] expected={96,96,96,60,96,96,0,60,60};
 java.util.List<String[]> rows=new java.util.ArrayList<>();
 for(int i=0;i<9;i++){
  String[] q=rules.get(i);
  int score=Batch.score(rules,q,demos[i]);
  assert score==expected[i]:q[0]+" score="+score;
  String[] row=new String[Core.head.length];java.util.Arrays.fill(row,"");
  row[0]="模拟测试";row[2]="铜山店";row[5]=q[0];row[6]=q[1];row[13]=Core.decide(score,0);rows.add(row);
 }
 assert Batch.match(rules.get(0),demos[1])==0;
 assert Batch.match(rules.get(1),demos[0])==0;
 assert Batch.match(rules.get(3),"大象幻久3只")==96;
 assert Batch.match(rules.get(3),"拍一发五只大象幻久3只")==60;
 assert Batch.match(rules.get(2),"杜蕾斯大胆爱吧")==60;
 assert Batch.match(rules.get(4),"大象哎呦果冻11只")==0;
 assert Batch.match(rules.get(5),"大象零感1只")==0;
 assert Batch.match(rules.get(6),"霏慕圣诞兔耳奶盖兔女郎均码")==96;
 for(int i=7;i<9;i++)rules.get(i)[8]="verified";
 assert Batch.score(rules,rules.get(7),demos[7])==60;
 assert Batch.score(rules,rules.get(8),demos[8])==60;
 Core.exportAll(new FileOutputStream("../batchcheck.xlsx"),rows);
 assert Core.shopSearch("搜索店内商品，约1000件");
 assert Core.shopSearch("搜索店内商品，约 ２０ 件");
 assert Core.shopSearch("搜索店内商品");
 assert !Core.shopSearch("所搜商品");
 assert !Core.shopSearch("搜索商家或商品");
 String shop="考拉可可情趣成人用品（铜山店）";
 assert Core.shopHeader(shop,shop,"考拉可可情趣成人用品（铜");
 assert !Core.shopHeader(shop,shop,"考拉可可情趣成人用品（徐州店）");
 assert !Core.shopHeader(shop,"","考拉可可情趣成人用品（铜");
 String[] r=Files.readAllLines(Paths.get("商品.csv")).get(1).split(",");
 String target="考拉可可情趣成人用品（铜山店）"; assert Core.query(target,"可可考拉情趣成人用品").equals("考拉可可情趣成人用品");assert Core.store(target,"可可考拉情趣成人用品 铜山店");assert !Core.store(target,"可可考拉情趣成人用品");assert !Core.store(target,"可可考拉情趣成人用品（徐州店）");   String title="[杜蕾斯]大胆爱吧润滑避孕套10只安全套套情趣成人计生用品byt";
 assert Core.titleOnly(r,title);assert !Core.titleOnly(r,title+"28.8元");assert !Core.titleOnly(r,title+"\n加购");assert !Core.titleOnly(r,title.replace("10只","3只"));
assert Core.original("折后 ￥28.8 ¥68","¥\n28.8").equals("¥68");
 assert Core.original("折后\n¥\n28.80\n原价\n68","¥28.8").equals("¥68");
 for(String p:new String[]{"折后¥28.8","折后¥28.8满49减6","折后¥28.8¥4.32","折后¥29¥68","折后¥28.8¥68¥70","折后¥28.8会员¥68","折后¥28.8已售300+"})assert Core.original(p,"¥28.8").isEmpty():p;
assert Core.category("杜蕾斯❤");assert Core.category("Durex");assert !Core.category("杜蕾斯大胆爱吧");
 assert Core.strict(r,"【杜蕾斯】大胆爱吧润滑避孕套10只安全套")>=85;
 for(String x:new String[]{"杜蕾斯大胆爱吧3只装","杜蕾斯大胆爱吧110只","大胆爱吧10只","杜蕾斯大胆爱10只","杜蕾斯大胆爱吧10只+3只","杜蕾斯超薄大胆爱吧10只","杜蕾斯大胆爱吧10只×2"})assert Core.strict(r,x)==0:x;
assert Core.valid(r[0]);assert !Core.valid("6923146105017");
 assert Core.score(r,"杜蕾斯大胆爱吧3只装")==0;
 assert Core.score(r,"杜蕾斯大胆爱吧10只装")==96;
 assert !Core.store("考拉可可情趣成人用品（铜山店）","考拉可可情趣成人用品（徐州店）");
 assert Core.decide(85,75).startsWith("标题");
 assert Core.decide(85,76).startsWith("需");
 String[] a=Sample.make();assert Core.store(a[2],a[3]);
 assert a[11].equals("已售300+");assert Core.score(r,a[7])==96;
 Core.export(new FileOutputStream("../demo.xlsx"),a);
 System.out.println("tests OK");
 }
}
























