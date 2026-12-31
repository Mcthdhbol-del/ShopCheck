package local.shopcheck;
import java.util.*;
final class Shade {
 static boolean visible(int y,int top,int bottom,int width){
  return y>=top+width/10&&y<bottom-width*4/5;
 }
 interface Pixels { int get(int x,int y); }
 // Median of both margins. Ignore colored icons and require a unique brighter row.
 static int row(Pixels p,int left,int width,int y){
  int[] samples=new int[12];int n=0;
  for(int x:new int[]{4,8,92,96})for(int dy:new int[]{-5,0,5}){
   int c=p.get(left+width*x/100,y+width*dy/100);
   int r=c>>16&255,g=c>>8&255,b=c&255;
   if(Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b))<=3)samples[n++]=(r+g+b)/3;
  }
  if(n<8)return -1;
  Arrays.sort(samples,0,n);
  return samples[2]>=samples[n-3]-2?samples[n/2]:-1;
 }
 static boolean active(Pixels p,int left,int width,int[] centers,int target){
  if(target<0||centers.length<3||width<30)return false;
  int high=row(p,left,width,centers[target]),count=0;
  if(high<250)return false;
  for(int i=0;i<centers.length;i++)if(i!=target){
   int other=row(p,left,width,centers[i]);
   if(other<0)continue;
   if(other>high-3)return false;
   if(other>=high-20)count++;
  }
  return count>=2;
 }
}
