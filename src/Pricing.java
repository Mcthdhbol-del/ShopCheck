package local.shopcheck;
import java.util.*;
import java.math.*;
import static local.shopcheck.Market.*;
final class Pricing {
 long cost=NONE,fee,pack,other,minProfit,offset,floor;
 int ref;
 long competition=NONE,protect=NONE,suggest=NONE;
 String reason="缺少有效竞店价格";
 long profit(long price){if(price<0||cost<0)return NONE;return Math.round(price*(10000-fee)/10000.0)-cost-pack-other;}
 String margin(long p){return cost<0||p<=0?"—":BigDecimal.valueOf(p-cost).movePointRight(2).divide(BigDecimal.valueOf(p),1,RoundingMode.HALF_UP)+"%";}
 void calculate(List<Long> data){
  if(fee<0||fee>=10000)throw new IllegalArgumentException();
  if(cost>=0)protect=BigDecimal.valueOf(cost+pack+other+minProfit).multiply(BigDecimal.valueOf(10000)).divide(BigDecimal.valueOf(10000-fee),0,RoundingMode.CEILING).longValueExact();
  if(data.isEmpty())return;
  List<Long> sorted=new ArrayList<>(data);Collections.sort(sorted);int n=sorted.size();
  BigDecimal sum=BigDecimal.ZERO;for(long x:sorted)sum=sum.add(BigDecimal.valueOf(x));
  BigDecimal value=ref==0?BigDecimal.valueOf(sorted.get(0)):ref==1?sum.divide(BigDecimal.valueOf(n),10,RoundingMode.HALF_UP):BigDecimal.valueOf(sorted.get((n-1)/2)).add(BigDecimal.valueOf(sorted.get(n/2))).divide(BigDecimal.valueOf(2));
  value=value.add(BigDecimal.valueOf(offset)).max(BigDecimal.ZERO);
  competition=value.setScale(0,RoundingMode.HALF_UP).longValueExact();
  long low=Math.max(floor,protect);
  suggest=Math.max(value.setScale(-1,RoundingMode.HALF_UP).longValueExact(),((low+9)/10)*10);
  reason=value.compareTo(BigDecimal.valueOf(low))<0?(protect>=floor?"利润保护":"最低售价"):"竞店参考";
  if(cost<0)reason+=" · 成本未填，未计算利润保护";
  if(suggest<=0){suggest=NONE;reason="建议价为零，请调整策略";}
 }
}