package local.shopcheck;
import java.util.*;
import java.util.zip.*;
import java.io.*;
final class Archive {
 static void text(DataOutputStream d,String s)throws IOException{byte[] b=s.getBytes("UTF-8");d.writeInt(b.length);d.write(b);}
 static String read(DataInputStream d)throws IOException{int n=d.readInt();if(n<0||n>d.available())throw new IOException("数据损坏");byte[] b=new byte[n];d.readFully(b);return new String(b,"UTF-8");}
 static void write(OutputStream out,Map<String,?> data)throws IOException{
  try(ZipOutputStream z=new ZipOutputStream(out)){
   z.putNextEntry(new ZipEntry("shopcheck-v1.bin"));DataOutputStream d=new DataOutputStream(z);d.writeInt(data.size());
   for(Map.Entry<String,?> e:data.entrySet()){
    text(d,e.getKey());Object v=e.getValue();d.writeByte(v instanceof String?0:v instanceof Integer?1:v instanceof Boolean?2:3);text(d,v.toString());
   }
   d.flush();z.closeEntry();
  }
 }
 static Map<String,Object> load(InputStream in)throws IOException{
  ByteArrayOutputStream b=new ByteArrayOutputStream();
  try(ZipInputStream z=new ZipInputStream(in)){
   ZipEntry e=z.getNextEntry();if(e==null||!e.getName().equals("shopcheck-v1.bin"))throw new IOException("不是门店核对备份");
   byte[] buf=new byte[8192];int n;while((n=z.read(buf))!=-1){if(b.size()+n>64000000)throw new IOException("备份过大");b.write(buf,0,n);}
  }
  DataInputStream d=new DataInputStream(new ByteArrayInputStream(b.toByteArray()));int n=d.readInt();Map<String,Object> data=new HashMap<>();
  if(n<0||n>500000)throw new IOException("条目异常");
  for(int i=0;i<n;i++){String k=read(d);int t=d.readUnsignedByte();String s=read(d);
   switch(t){case 0:data.put(k,s);break;case 1:data.put(k,Integer.valueOf(s));break;case 2:data.put(k,Boolean.valueOf(s));break;case 3:data.put(k,Long.valueOf(s));break;default:throw new IOException("类型异常");}
  }
  if(d.available()!=0||data.size()!=n)throw new IOException("条目不完整");return data;
 }
}
