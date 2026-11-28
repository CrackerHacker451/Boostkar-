package com.boostkar.app;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import java.io.InputStream;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

final class FileInspector {
    private static final long MAX_BYTES=100L*1024*1024;
    static String inspect(Context c,Uri uri) throws Exception {
        String name="Selected file";
        try(Cursor cursor=c.getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
            if(cursor!=null&&cursor.moveToFirst()&&!cursor.isNull(0))name=cursor.getString(0);
        }
        MessageDigest sha=MessageDigest.getInstance("SHA-256");
        byte[] buf=new byte[65536], prefix=new byte[68]; int prefixLen=0; long count=0;
        try(InputStream in=c.getContentResolver().openInputStream(uri)){
            if(in==null)throw new IllegalStateException("File provider did not return a stream");
            int n; while((n=in.read(buf))!=-1){if(Thread.currentThread().isInterrupted())throw new InterruptedException();count+=n;if(count>MAX_BYTES)return name+"\nNot scanned: exceeds the 100 MiB limit.";sha.update(buf,0,n);int copy=Math.min(n,prefix.length-prefixLen);if(copy>0){System.arraycopy(buf,0,prefix,prefixLen,copy);prefixLen+=copy;}}
        }
        StringBuilder hex=new StringBuilder();for(byte v:sha.digest())hex.append(String.format(Locale.US,"%02x",v&255));
        String lower=name.toLowerCase(Locale.ROOT);StringBuilder warnings=new StringBuilder();
        if(lower.matches(".*\\.(apk|apks|xapk|exe|dex|js|sh|bat|ps1)$"))warnings.append("• Executable or script extension. Only open trusted files.\n");
        if(prefixLen>=4&&prefix[0]==0x7f&&prefix[1]=='E'&&prefix[2]=='L'&&prefix[3]=='F')warnings.append("• Native executable header detected.\n");
        // EICAR is a harmless standard antivirus test file, not actual malware.
        if(count==68&&prefixLen==68&&new String(prefix,StandardCharsets.US_ASCII).equals("X5O!P%@AP[4\\PZX54(P^)7CC)7}$EICAR-STANDARD-ANTIVIRUS-TEST-FILE!$H+H*"))warnings.append("• EICAR antivirus test signature detected (harmless test file).\n");
        if(warnings.length()==0)warnings.append("No implemented warning matched. Safety is unknown.\n");
        return name+"\n"+count+" bytes\nSHA-256: "+hex+"\n\n"+warnings+"\nLimited offline inspection, not a malware verdict. No file uploaded.";
    }
}
