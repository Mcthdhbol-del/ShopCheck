package local.shopcheck;
class Sample{
 static String[] make(){
 String title="[杜蕾斯]大胆爱吧润滑避孕套10只安全套套情趣成人计生用品byt";
 int s=Core.score(new String[]{"","","杜蕾斯 大胆爱吧","10只","3只|6只"},title);
 return new String[]{"历史演示","2026-12-20","考拉可可情趣成人用品（铜山店）","考拉可可情趣成人用品（铜山店.避孕套飞机杯跳蛋）","月售700+","6923146105016","杜蕾斯大胆爱吧装避孕套10只装",title,"10只，怡人香草味","¥28.8","¥68","已售300+",String.valueOf(s),Core.decide(s,0),"历史样例，非实时查询","30+人已加购 · 同款评价463条"};
 }
}
