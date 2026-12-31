package local.shopcheck;
import java.io.*;
import java.util.*;
class RuleTest {
 public static void main(String[] args)throws Exception{
 Goods g=Goods.read(new FileInputStream(args[0]));
 int skip=0,ok=0,review=0;Map<String,String[]> samples=new HashMap<>();
 for(Goods.Row r:g.rows){
  String[] v=Spec.auto(r);
  int mask=Spec.defaults(Arrays.asList(Spec.types).indexOf(v[7]));
  if(!Spec.missing(v,mask).isEmpty()){skip++;continue;}
  String[] rule=Spec.rule(r,v,mask);samples.put(rule[0],rule);
  int s=Batch.match(rule,r.v(Goods.NAME));
  if(s==96)ok++;else if(s==60)review++;else System.out.println("X "+r.v(Goods.NAME)+Arrays.toString(v));
  if(samples.size()<10)System.out.println(rule[0]+" "+Arrays.toString(v)+" "+s);
 }
 System.out.println("skip="+skip+" self="+ok+" review="+review+" mismatch="+(300-skip-ok-review));
 assert 300-skip-ok-review==0;
 assert Batch.match(samples.get("6923146105016"),"[杜蕾斯]大胆爱吧润滑避孕套10个")==96;
 assert Batch.match(samples.get("6923146100370"),"[杜蕾斯]润薄玻尿酸避孕套12只")==0;
 assert Batch.match(samples.get("6936406103271"),"[大象]幻久外用延迟湿巾3片")==0;
 assert Batch.match(samples.get("6936406105114"),"[大象]哎呦果冻润滑避孕套1只003果冻套")==96;
 assert Batch.match(samples.get("6927099412108"),"[杰士邦]零感玻尿酸避孕套1只")==96;
 assert Batch.match(samples.get("6974214220575"),"[杜蕾斯]001润滑避孕套2只")==60;
 assert Batch.match(samples.get("6974214220575"),"[杜蕾斯]001润滑避孕套12只")==0;
 assert Spec.type("延时湿巾")==Spec.type("延迟湿巾");
 }
}
