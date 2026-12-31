package local.shopcheck;
import android.app.*;
import android.content.*;
import android.net.Uri;
import java.io.*;
import java.util.*;
import java.time.LocalDate;
import org.json.*;
final class Vault {
 static File dir(Main a){return new File(a.getFilesDir(),"daily");}
 static File[] files(Main a){
  File[] files=dir(a).listFiles((d,s)->s.endsWith(".zip"));if(files==null)return new File[0];
  Arrays.sort(files,Collections.reverseOrder());return files;
 }
 static synchronized void daily(Main a){
  File d=dir(a);d.mkdirs();File out=new File(d,LocalDate.now()+".zip");if(out.exists())return;
  try{File tmp=new File(d,"writing");Archive.write(new FileOutputStream(tmp),a.p.getAll());
   try(InputStream in=new FileInputStream(tmp)){Archive.load(in);}
   if(!tmp.renameTo(out))throw new IOException();File[] fs=files(a);for(int i=7;i<fs.length;i++)fs[i].delete();
  }catch(Exception e){a.runOnUiThread(()->a.msg("自动备份失败，请手动备份"));}
 }
 static void menu(Main a){
  a.mine.choose("本机自动保留近 7 份，卸载前请手动备份",new String[]{"手动备份到文件","从文件恢复","恢复每日备份"},i->{
   if(i==0)Flow.selectBackup(a,()->a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/zip").putExtra(Intent.EXTRA_TITLE,"门店备份-"+System.currentTimeMillis()+".zip"),31));
   else if(i==1)a.pick(32);
   else{File[] files=files(a);String[] names=new String[files.length];for(int j=0;j<files.length;j++)names[j]=files[j].getName();a.mine.choose("选择恢复日期",names,k->{try{restore(a,new FileInputStream(files[k]));}catch(Exception e){a.msg("备份不可用");}});}
  });
 }
 static void restore(Main a,InputStream in)throws Exception{
  Map<String,Object> data=Archive.load(in);
  if(data.containsKey("goods12")){JSONArray all=new JSONArray((String)data.get("goods12"));all.getJSONArray(0);all.getJSONArray(1);for(int i=2;i<all.length();i++)all.getJSONArray(i).getInt(0);}
  if(data.containsKey("stores"))for(String s:((String)data.get("stores")).split("\n"))if(!s.isEmpty()&&s.split("\ue001",-1).length<2)throw new IOException("店铺数据异常");
  new AlertDialog.Builder(a).setTitle("恢复并替换当前数据？").setMessage("仅覆盖备份所含类别，完整备份会替换所有数据。请确认来源可信。").setNegativeButton("取消",null).setPositiveButton("恢复",(d,i)->{
   int bits=(Integer)data.getOrDefault("_parts13",511);data.remove("_parts13");SharedPreferences.Editor e=a.p.edit();for(String k:a.p.getAll().keySet())if((bits&(1<<Flow.part(k)))!=0)e.remove(k);data.forEach((k,v)->{if(v instanceof String)e.putString(k,(String)v);else if(v instanceof Integer)e.putInt(k,(Integer)v);else if(v instanceof Boolean)e.putBoolean(k,(Boolean)v);else e.putLong(k,(Long)v);});
   if(!e.commit()){a.msg("恢复写入失败");return;}
   a.startActivity(new Intent(a,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
  }).show();
 }
}
