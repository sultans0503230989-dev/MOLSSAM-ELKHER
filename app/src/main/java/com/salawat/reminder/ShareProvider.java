package com.salawat.reminder;
import android.content.*;import android.database.*;import android.net.Uri;import android.os.ParcelFileDescriptor;import android.provider.OpenableColumns;import java.io.*;
public class ShareProvider extends ContentProvider{
 public boolean onCreate(){return true;}
 public ParcelFileDescriptor openFile(Uri u,String m)throws FileNotFoundException{File f=new File(getContext().getCacheDir(),"share/"+new File(u.getLastPathSegment()).getName());return ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY);}
 public String getType(Uri u){return "image/png";}
 public Cursor query(Uri u,String[] p,String s,String[] a,String o){MatrixCursor c=new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE});c.addRow(new Object[]{u.getLastPathSegment(),null});return c;}
 public Uri insert(Uri u,ContentValues v){return null;}public int delete(Uri u,String s,String[] a){return 0;}public int update(Uri u,ContentValues v,String s,String[] a){return 0;}
}
