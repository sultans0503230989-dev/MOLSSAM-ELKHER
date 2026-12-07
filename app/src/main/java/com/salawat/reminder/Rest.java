package com.salawat.reminder;
/** Rest period (from/to) logic, no Android dependencies. Minutes of day. */
public class Rest{
 public static boolean in(boolean on,int f,int t,int m){
  if(!on)return false;if(f==t)return false;
  return f<t?(m>=f&&m<t):(m>=f||m<t);}
}
