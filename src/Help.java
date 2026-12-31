package local.shopcheck;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.text.*;
import android.text.method.LinkMovementMethod;
import android.text.style.*;
import android.view.*;
import android.widget.*;
import java.util.*;

final class Help{
 static final LinkedHashMap<String,String> MAP=new LinkedHashMap<>();
 static{
  MAP.put("差价阈值","判断价格持平的容差（元）：对方价减我的当前价，绝对值不超过阈值算持平，不算偏高或偏低。可全局默认，也可按分组单独设，分组优先。");
  MAP.put("包含已过期价格","打开后超过缓存有效期的旧价格也参与对比；默认关闭，只用未过期价格。");
  MAP.put("对比店铺","参与本次比价的店铺，只统计勾选店铺的报价。");
  MAP.put("涨跌基准","和哪一次历史价格比涨跌：上次成功查询 / 7 天前 / 30 天前 / 指定日期。");
  MAP.put("分析范围","本次价格分析使用的数据范围：指定批次 / 最近成功查询 / 日期区间。");
  MAP.put("平台扣点","平台按售价百分比抽取的佣金；填 5 表示 5%。参与预估利润与利润保护价计算。");
  MAP.put("包装费","每单固定成本（元），计入预估利润。");
  MAP.put("其他费用","每单其他固定成本（元），计入预估利润。");
  MAP.put("最低利润","每单要求的最低利润（元）；低于它时会提高建议售价保护利润。");
  MAP.put("参考价方式","竞店参考价怎么取：最低价 / 平均价 / 中位数；继承表示沿用上一级设置。");
  MAP.put("参考价加减金额","在竞店参考价基础上加或减的金额（元），正数加价、负数减价。");
  MAP.put("最低售价","你不愿低于的售价底线，建议价不会低于它。");
  MAP.put("竞店参考价","按参考价方式算出的竞店价格。");
  MAP.put("竞店调整后","竞店参考价套用“参考价加减金额”后的价格。");
  MAP.put("利润保护价","按成本、费用、平台扣点、最低利润倒推出的最低可卖价。");
  MAP.put("底价","最低售价与利润保护价等底线综合后不能低于的价格。");
  MAP.put("建议售价","取竞店调整后价、最低售价、利润保护价等中的最高值；仅改本机商品库，不改美团价。");
  MAP.put("预估利润","售价减成本、平台扣点（售价×扣点%）、包装费、其他费用后的利润。");
  MAP.put("毛利","售价减成本。");
  MAP.put("毛利率","毛利除以售价，显示为百分比。");
  MAP.put("历史利润使用最新成本","打开：历史每个时间点利润用当前最新成本重算；关闭：用当时记录的成本，缺当时成本不估算。");
  MAP.put("价格缓存有效期","历史价格在该时间内可当缓存使用，超期需重新查询。");
  MAP.put("栏目历史有效期","栏目查到过的类型/品牌标签多久内算新鲜，用于自动挑选相关栏目参考。");
  MAP.put("任务保留天数","查询任务记录自动清理的保留天数；永久保留★的不清。");
  MAP.put("价格明细保留天数","价格历史明细时间线的保留天数。");
  MAP.put("规则完整","商品满足当前匹配规则的必填条件。");
  MAP.put("规则待审核","商品不满足必填条件（可能缺 UPC 或条件不足），查询时可能跳过或转人工。");
  MAP.put("已记住的同款","人工确认过的“商品库商品 ↔ 美团标题”对应关系，再次遇到直接按它匹配。");
  MAP.put("竞争商品","来自栏目查询、实际读到、但没匹配到你商品库（标题归一化也不等于你商品名）的对方商品，按店铺保留价格销量。");
  MAP.put("同款复核","人工把同品类商品合并为同款或解除同款关系。");
  MAP.put("覆盖导入表包含的字段","导入遇到重复 UPC 时，用导入表的值覆盖已有商品对应字段。");
  MAP.put("保留手动修改的字段","导入遇到重复 UPC 时，你手动改过的字段保留，其余用导入值（默认推荐）。");
  MAP.put("跳过重复商品","重复 UPC 的整条不导入，只新增原来没有的。");
  MAP.put("实际查询","这次真的去美团读到的价格/销量。");
  MAP.put("使用缓存","沿用仍在有效期内的缓存数据。");
  MAP.put("历史缓存","很久以前读取并保留下来的历史记录。");
  MAP.put("历史店铺","历史记录里出现过、但已不在当前“我要查的店铺”配置里的旧店名（例如改名残留）。");
  MAP.put("月售","美团页面显示的月售原文；与已售口径可能不同，带 + 或万的仅按档位比较。");
  MAP.put("增量更新","本次以最新读取结果为准，只增改变化部分。");
  MAP.put("继承","某项留空即沿用上一级作用域的值：单品→分组→全局；全局留空按 0 计算。");
  MAP.put("组合筛选","按分组、品牌、品类、价格/差价/销量区间等条件同时筛选。");
  MAP.put("常用方案","保存当前筛选和排序为一套方案，下次一键应用。");
 }
 static final String[] KEYS=MAP.keySet().toArray(new String[0]);

 static void decorate(Activity a,View v){decorate(a,v,new HashSet<String>());}
 static void decorate(Activity a,View v,Set<String> seen){
  if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)decorate(a,g.getChildAt(i),seen);return;}
  if(!(v instanceof TextView))return;
  if(v instanceof EditText||v instanceof Button||v instanceof CheckBox||v instanceof RadioButton||v instanceof Switch||v instanceof ToggleButton)return;
  if(v.getTag() instanceof String&&((String)v.getTag()).startsWith("helped"))return;
  TextView tv=(TextView)v;CharSequence cs=tv.getText();if(cs==null||cs.length()==0||cs.toString().contains("ⓘ"))return;
  String text=cs.toString();String hit=null;
  for(String k:KEYS)if(text.contains(k)){hit=k;break;}
  if(hit==null)return;
  if(!seen.add(hit))return;
  final String term=hit;final Context ctx=a;
  SpannableStringBuilder sb=new SpannableStringBuilder(cs);
  sb.append(" ⓘ");int st=sb.length()-2,en=sb.length();
  sb.setSpan(new ForegroundColorSpan(0xff116455),st,en,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  sb.setSpan(new ClickableSpan(){public void onClick(View w){new AlertDialog.Builder(ctx).setTitle(term).setMessage(MAP.get(term)).setPositiveButton("知道了",null).show();}},st,en,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  tv.setText(sb);tv.setMovementMethod(LinkMovementMethod.getInstance());tv.setTag("helped:"+term);
 }
}
