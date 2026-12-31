package local.shopcheck;
import java.io.*;
import java.util.*;
import javax.xml.parsers.*;
import org.w3c.dom.*;
class CatalogTest {
 static NodeList nodes(String file)throws Exception{
  DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
  return f.newDocumentBuilder().parse(new File(file+".xml")).getElementsByTagName("node");
 }
 static String field(Element e,String key){return e.getAttribute(key);}
 static int top(Element e){return Integer.parseInt(field(e,"bounds").split("[,\\]]")[1]);}
 static String group(Element e){return field(e,"resource-id").replace("com.sankuai.meituan:id/","");}
 public static void main(String[] args)throws Exception{
  Catalog c=new Catalog();String shop="A",col="杜蕾斯❤";
  c.add(shop,"福利区","商品1","￥12.90");c.add(shop,col,"商品1","12.9");c.add(shop,col,"商品1","12.90");
  c.add(shop,col,"商品1","13");c.add("B",col,"商品1","12.9");
  assert c.data.size()==3&&c.merges==1;
  assert String.join("、",c.data.values().iterator().next().groups).equals("福利区、杜蕾斯❤");
  assert Catalog.matches("冈本001","冈本")&&Catalog.matches("❤杜蕾斯","杜蕾斯");
  assert Catalog.select(Arrays.asList("冈本001","冈本002","杰士邦"),Arrays.asList("冈本","冈本001")).size()==2;
  assert Catalog.select(Arrays.asList("冈本001"),Collections.emptyList()).isEmpty();
  if(args.length==0)return;
  java.awt.image.BufferedImage image=javax.imageio.ImageIO.read(new File("category1.png"));
  List<Integer> y=new ArrayList<>();int active=-1;NodeList live=nodes("list11b");
  for(int i=0;i<live.getLength();i++){
   Element e=(Element)live.item(i);
   if(!group(e).equals("txt_category_name_1"))continue;
   if(field(e,"text").contains("杜蕾斯"))active=y.size();
   String b=field(e,"bounds");int mid=(top(e)+Integer.parseInt(b.substring(b.lastIndexOf(',')+1,b.length()-1)))/2;
   if(Shade.visible(mid,387,2400,240))y.add(mid);
  }
  int[] centers=y.stream().mapToInt(Integer::intValue).toArray();
  for(int i=0;i<centers.length;i++)System.out.print(Shade.row(image::getRGB,0,240,centers[i])+" ");
  assert active>=0;
  for(int i=0;i<centers.length;i++)assert Shade.active(image::getRGB,0,240,centers,i)==(i==active):i;
  assert !Shade.active((a,b)->0xffffff,0,240,centers,active);
  assert !Shade.active((a,b)->0xfafafa,0,240,centers,active);
  System.out.println("shade OK");
  Set<String> columns=new LinkedHashSet<>();
  for(String f:new String[]{"list11a","list11b","left111","left112","left113","left114"}){
   NodeList all=nodes(f);for(int i=0;i<all.getLength();i++){Element e=(Element)all.item(i);if(group(e).equals("txt_category_name_1"))columns.add(field(e,"text"));}
  }
  assert columns.contains("超值套餐")&&columns.contains("冈本☔")&&columns.contains(col);
  Catalog list=new Catalog();
  for(String f:new String[]{"list11b","right111","right112","right113","right114","right115"}){
   NodeList all=nodes(f);int end=Integer.MAX_VALUE;
   for(int i=0;i<all.getLength();i++){Element e=(Element)all.item(i);if(group(e).equals("txt_category_name")&&!field(e,"text").equals(col))end=Math.min(end,top(e));}
   for(int i=0;i<all.getLength();i++){
    Element e=(Element)all.item(i);if(!group(e).equals("ll_stickyfoodList_adapter_food_food")||top(e)>=end)continue;
    NodeList sub=e.getElementsByTagName("node");String title="",price="";
    for(int j=0;j<sub.getLength();j++){
     Element n=(Element)sub.item(j);
     if(group(n).equals("txt_stickyfoodList_adapter_food_name"))title=field(n,"text");
     if(group(n).equals("txt_unique_price"))price=field(n,"text");
    }
    list.add(shop,col,title,price);
   }
  }
  List<String[]> out=new ArrayList<>();
  for(Catalog.Item it:list.data.values()){
   assert !it.title.contains("杰士邦");out.add(new String[]{it.store,String.join("、",it.groups),it.title,it.price});
  }
  System.out.println(columns.size()+" categories, "+out.size()+" items");
  assert out.size()==18:out.size();
  Catalog.excel(new FileOutputStream("work/list-check.xlsx"),out);
 }
}
