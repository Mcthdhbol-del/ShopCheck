package local.shopcheck;
import java.util.*;
import java.io.*;
import java.util.zip.*;
class Book{
 static String[] colors=Compare.colors;
 final LinkedHashMap<String,List<String[]>> data=new LinkedHashMap<>();
 void row(String name,String... values){data.computeIfAbsent(name,k->new ArrayList<>()).add(values);}
 void write(OutputStream out)throws IOException{
  String rel="http://schemas.openxmlformats.org/officeDocument/2006/relationships";
  String ns="http://schemas.openxmlformats.org/spreadsheetml/2006/main";
  String links="<Relationships xmlns='http://schemas.openxmlformats.org/package/2006/relationships'>";
  String type="application/vnd.openxmlformats-officedocument.spreadsheetml.";
  try(ZipOutputStream z=new ZipOutputStream(out)){
   StringBuilder types=new StringBuilder("<Types xmlns='http://schemas.openxmlformats.org/package/2006/content-types'><Default Extension='rels' ContentType='application/vnd.openxmlformats-package.relationships+xml'/><Default Extension='xml' ContentType='application/xml'/><Override PartName='/xl/workbook.xml' ContentType='"+type+"sheet.main+xml'/><Override PartName='/xl/styles.xml' ContentType='"+type+"styles+xml'/>");
   StringBuilder book=new StringBuilder("<workbook xmlns='"+ns+"' xmlns:r='"+rel+"'><sheets>"),rels=new StringBuilder(links);
   int k=0;for(String name:data.keySet()){k++;types.append("<Override PartName='/xl/worksheets/sheet"+k+".xml' ContentType='"+type+"worksheet+xml'/>");book.append("<sheet name='"+name+"' sheetId='"+k+"' r:id='r"+k+"'/>");rels.append("<Relationship Id='r"+k+"' Type='"+rel+"/worksheet' Target='worksheets/sheet"+k+".xml'/>");}
   Core.put(z,"[Content_Types].xml",types+"</Types>");
   Core.put(z,"_rels/.rels",links+"<Relationship Id='r1' Type='"+rel+"/officeDocument' Target='xl/workbook.xml'/></Relationships>");
   Core.put(z,"xl/workbook.xml",book+"</sheets></workbook>");
   Core.put(z,"xl/_rels/workbook.xml.rels",rels+"<Relationship Id='style' Type='"+rel+"/styles' Target='styles.xml'/></Relationships>");
   StringBuilder style=new StringBuilder("<styleSheet xmlns='"+ns+"'><fonts count='2'><font><sz val='11'/></font><font><b/><color rgb='FFFFFFFF'/></font></fonts><fills count='7'><fill><patternFill patternType='none'/></fill><fill><patternFill patternType='gray125'/></fill>");
   for(int i=1;i<=5;i++)style.append("<fill><patternFill patternType='solid'><fgColor rgb='FF"+colors[i]+"'/><bgColor indexed='64'/></patternFill></fill>");
   style.append("</fills><borders count='1'><border/></borders><cellStyleXfs count='1'><xf numFmtId='0' fontId='0' fillId='0' borderId='0'/></cellStyleXfs><cellXfs count='6'>");
   for(int i=0;i<=5;i++)style.append("<xf xfId='0' borderId='0' numFmtId='0' fontId='"+(i==5?1:0)+"' fillId='"+(i==0?0:i+1)+"' applyFill='1' applyFont='1' applyAlignment='1'><alignment wrapText='1' vertical='center'/></xf>");
   Core.put(z,"xl/styles.xml",style+"</cellXfs><cellStyles count='1'><cellStyle name='Normal' xfId='0' builtinId='0'/></cellStyles></styleSheet>");
   k=0;for(List<String[]> table:data.values()){
    k++;String[] header=table.get(0);
    StringBuilder b=new StringBuilder("<worksheet xmlns='"+ns+"'><sheetViews><sheetView workbookViewId='0'><pane xSplit='1' ySplit='1' topLeftCell='B2' state='frozen'/></sheetView></sheetViews><cols><col min='1' max='1' width='42' customWidth='1'/><col min='2' max='"+header.length+"' width='24' customWidth='1'/></cols><sheetData>");
    int i=0;for(String[] row:table){
     b.append("<row>");
     for(int j=0;j<row.length;j++){
      String val=row[j],label=header[j];boolean number=i>0&&label.matches(".*(售价|价格|成本|利润|毛利|差价|现价|建议价|保护价|调价|变化|参考价)$")&&val.matches("[+-]?[0-9]+(\\.[0-9]+)?");
      int tint=i==0?5:number&&label.endsWith("差价")?Compare.color(val):0;
      b.append("<c s='"+tint+"'"+(number?"><v>"+val.replace("+","")+"</v>":" t='inlineStr'><is><t xml:space='preserve'>"+Core.xml(val)+"</t></is>")+"</c>");
     }i++;b.append("</row>");
    }
    Core.put(z,"xl/worksheets/sheet"+k+".xml",b+"</sheetData></worksheet>");
   }
  }
 }
}