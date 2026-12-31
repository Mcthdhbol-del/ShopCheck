package local.shopcheck;
import java.util.*;
import java.io.*;
import java.math.BigDecimal;
import java.util.zip.*;
import static local.shopcheck.Goods.*;
class Compare {
 static String[] colors={"FFFFFF","D4F4DD","FFD9D6","FFF0B8","E5E7EB","14594F"};
 List<String[]> wide=new ArrayList<>(),detail=new ArrayList<>();
 List<int[]> shades=new ArrayList<>(),tones=new ArrayList<>();
 static String amount(String s){return Catalog.price(s.replace(",",""));}
 static String diff(String value,String base){if(value.isEmpty()||base.isEmpty())return "";return new BigDecimal(value).subtract(new BigDecimal(base)).stripTrailingZeros().toPlainString();}
 static int color(String d){if(d.isEmpty())return 0;int n=new BigDecimal(d).signum();return n==1?1:n<0?2:4;}
 static int overall(int... states){int c=0;for(int n:states){if(n==0)return 0;c=c==0||c==n?n:3;}return c;}
 static int[] heading(int n){int[] a=new int[n];Arrays.fill(a,5);return a;}
 Compare(Goods g,Collection<String> stores,List<String[]> rows){
  Map<String,Row> data=new HashMap<>();for(Row r:g.rows){data.put(r.uid,r);if(!r.v(UPC).isEmpty())data.put(r.v(UPC),r);}
  Set<String> names=new LinkedHashSet<>(stores);Map<String,Map<String,String[]>> by=new LinkedHashMap<>();
  for(String[] r:rows){names.add(r[2]);String id=r[17].isEmpty()?r[5].isEmpty()?r[6]:r[5]:r[17];by.computeIfAbsent(id,k->new LinkedHashMap<>()).put(r[2],r);}
  List<String> h=new ArrayList<>(Arrays.asList(NAME,UPC,"本店价格"));
  for(String s:names)for(String f:new String[]{"价格","销量","差价"})h.add(s+" · "+f);
  wide.add(h.toArray(new String[0]));shades.add(heading(h.size()));
  List<String> hd=new ArrayList<>(g.heads.values());Collections.addAll(hd,"查询门店","实际商品","当前价格","销量","差价","状态","原因","查询时间","数据来源");
  detail.add(hd.toArray(new String[0]));tones.add(heading(hd.size()));
  for(Map.Entry<String,Map<String,String[]>> entry:by.entrySet()){
   Map<String,String[]> group=entry.getValue();String[] first=group.values().iterator().next();
   Row own=data.get(entry.getKey());if(own==null&&!first[5].isEmpty())own=data.get(first[5]);
   if(own==null){own=new Row();own.put(NAME,first[6]);own.put(UPC,first[5]);}
   String base=amount(own.v(PRICE));String[] w=new String[h.size()];Arrays.fill(w,"");w[0]=first[6];w[1]=first[5];w[2]=base;
   int[] styles=new int[w.length],flags=new int[names.size()];int i=0;
   for(String shop:names){
    int j=3+3*i;String[] r=group.get(shop);i++;if(r==null)continue;
    String value=amount(r[9]),delta=Batch.kind(r)==1?diff(value,base):"";
    w[j]=Batch.kind(r)==1?value:Batch.state(r);w[j+1]=Batch.kind(r)==1?r[11]:"";w[j+2]=delta;styles[j]=flags[i-1]=color(delta);
    List<String> d=new ArrayList<>();for(String k:g.heads.keySet())d.add(own.v(k));
    Collections.addAll(d,shop,r[7],value,r[11],delta,Batch.state(r),Batch.reason(r),r[1],r[14].startsWith("历史缓存")?"历史缓存":"本次查询");
    int[] ds=new int[d.size()];ds[g.heads.size()+2]=color(delta);tones.add(ds);detail.add(d.toArray(new String[0]));
   }
   styles[0]=overall(flags);wide.add(w);shades.add(styles);
  }
 }
 void excel(OutputStream out)throws IOException{
  String rel="http://schemas.openxmlformats.org/officeDocument/2006/relationships";
  String ns="http://schemas.openxmlformats.org/spreadsheetml/2006/main";
  String links="<Relationships xmlns='http://schemas.openxmlformats.org/package/2006/relationships'>";
  String type="application/vnd.openxmlformats-officedocument.spreadsheetml.";
  try(ZipOutputStream z=new ZipOutputStream(out)){
   Core.put(z,"[Content_Types].xml","<Types xmlns='http://schemas.openxmlformats.org/package/2006/content-types'><Default Extension='rels' ContentType='application/vnd.openxmlformats-package.relationships+xml'/><Default Extension='xml' ContentType='application/xml'/><Override PartName='/xl/workbook.xml' ContentType='"+type+"sheet.main+xml'/><Override PartName='/xl/worksheets/sheet1.xml' ContentType='"+type+"worksheet+xml'/><Override PartName='/xl/worksheets/sheet2.xml' ContentType='"+type+"worksheet+xml'/><Override PartName='/xl/styles.xml' ContentType='"+type+"styles+xml'/></Types>");
   Core.put(z,"_rels/.rels",links+"<Relationship Id='r1' Type='"+rel+"/officeDocument' Target='xl/workbook.xml'/></Relationships>");
   Core.put(z,"xl/workbook.xml","<workbook xmlns='"+ns+"' xmlns:r='"+rel+"'><sheets><sheet name='横向比价' sheetId='1' r:id='r1'/><sheet name='详细查询记录' sheetId='2' r:id='r2'/></sheets></workbook>");
   Core.put(z,"xl/_rels/workbook.xml.rels",links+"<Relationship Id='r1' Type='"+rel+"/worksheet' Target='worksheets/sheet1.xml'/><Relationship Id='r2' Type='"+rel+"/worksheet' Target='worksheets/sheet2.xml'/><Relationship Id='rId3' Type='"+rel+"/styles' Target='styles.xml'/></Relationships>");
   StringBuilder style=new StringBuilder("<styleSheet xmlns='"+ns+"'><fonts count='2'><font><sz val='11'/></font><font><b/><color rgb='FFFFFFFF'/></font></fonts><fills count='7'><fill><patternFill patternType='none'/></fill><fill><patternFill patternType='gray125'/></fill>");
   for(int i=1;i<=5;i++)style.append("<fill><patternFill patternType='solid'><fgColor rgb='FF"+colors[i]+"'/><bgColor indexed='64'/></patternFill></fill>");
   style.append("</fills><borders count='1'><border/></borders><cellStyleXfs count='1'><xf numFmtId='0' fontId='0' fillId='0' borderId='0'/></cellStyleXfs><cellXfs count='6'>");
   for(int i=0;i<=5;i++)style.append("<xf xfId='0' borderId='0' numFmtId='0' fontId='"+(i==5?1:0)+"' fillId='"+(i==0?0:i+1)+"' applyFill='1' applyFont='1' applyAlignment='1'><alignment wrapText='1' vertical='center'/></xf>");
   Core.put(z,"xl/styles.xml",style+"</cellXfs><cellStyles count='1'><cellStyle name='Normal' xfId='0' builtinId='0'/></cellStyles></styleSheet>");
   for(int k=1;k<=2;k++){
    List<String[]> table=k==1?wide:detail;List<int[]> styles=k==1?shades:tones;
    StringBuilder b=new StringBuilder("<worksheet xmlns='"+ns+"'><sheetViews><sheetView workbookViewId='0'><pane xSplit='1' ySplit='1' topLeftCell='B2' state='frozen'/></sheetView></sheetViews><cols><col min='1' max='1' width='42' customWidth='1'/><col min='2' max='"+table.get(0).length+"' width='24' customWidth='1'/></cols><sheetData>");
    for(int i=0;i<table.size();i++){
     b.append("<row ht='"+(i==0?62:45)+"' customHeight='1'>");
     for(int j=0;j<table.get(i).length;j++){
      String val=table.get(i)[j];int n=table.get(i).length;
      boolean number=i>0&&(k==1?j>=2&&(j==2||j%3!=1):j==n-6||j==n-4)&&val.matches("-?[0-9]+(\\.[0-9]+)?");
      b.append("<c s='"+styles.get(i)[j]+"'"+(number?"><v>"+val+"</v>":" t='inlineStr'><is><t xml:space='preserve'>"+Core.xml(val)+"</t></is>")+"</c>");
     }
     b.append("</row>");
    }
    Core.put(z,"xl/worksheets/sheet"+k+".xml",b+"</sheetData></worksheet>");
   }
  }
 }
}
