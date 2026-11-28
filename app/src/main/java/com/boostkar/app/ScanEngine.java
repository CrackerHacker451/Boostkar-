package com.boostkar.app;

import android.app.KeyguardManager;
import android.content.*;
import android.content.pm.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Bounded, read-only scan of visible apps and an explicitly chosen document folder. */
final class ScanEngine {
    static final int MAX_FILES = 16;
    static final long MAX_FILE = 8L * 1024 * 1024, MAX_TOTAL = 32L * 1024 * 1024;
    private static final String EICAR_SHA256 = "275a021bbfb6489e54d471899f7dbd1663fc695ec2fe2a2c4538aabf651fd0f93";

    static final class Report {
        final String text;
        final boolean alert;
        Report(String text, boolean alert) { this.text = text; this.alert = alert; }
    }

    static void checkCancelled() throws InterruptedException {
        if (Thread.currentThread().isInterrupted() || GamingOverlayService.active)
            throw new InterruptedException("Scan paused for gaming or cancellation");
    }

    static Report run(Context c) throws InterruptedException {
        checkCancelled();
        DeviceStats s = new DeviceStats(c, 0);
        StringBuilder b = new StringBuilder("Device diagnostics\n").append(s.advice()).append("\n\n");
        boolean alert = s.thermal >= 3 || s.lowMemory || (!Float.isNaN(s.temperature) && s.temperature >= 42);
        KeyguardManager km = c.getSystemService(KeyguardManager.class);
        if (km != null && !km.isDeviceSecure()) {
            b.append("Review: no secure screen lock reported.\n"); alert = true;
        }
        b.append("Security patch: ").append(Build.VERSION.SECURITY_PATCH).append("\n");
        try {
            if (ChronoUnit.DAYS.between(LocalDate.parse(Build.VERSION.SECURITY_PATCH), LocalDate.now()) > 180) {
                b.append("Review: security patch is over 180 days old. Check manufacturer updates.\n"); alert = true;
            }
        } catch (Exception ignored) { b.append("Patch age unavailable.\n"); }
        PackageManager pm = c.getPackageManager();
        Intent launch = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        Set<String> seen = new HashSet<>();
        int reviewed = 0, sensitive = 0, unavailable = 0;
        for (ResolveInfo r : pm.queryIntentActivities(launch, 0)) {
            checkCancelled();
            if (r.activityInfo == null || !seen.add(r.activityInfo.packageName)) continue;
            try {
                PackageInfo pi = pm.getPackageInfo(r.activityInfo.packageName, PackageManager.GET_PERMISSIONS);
                reviewed++;
                if (pi.requestedPermissions == null || pi.requestedPermissionsFlags == null) continue;
                boolean camera = false, mic = false, location = false;
                for (int i=0; i<Math.min(pi.requestedPermissions.length, pi.requestedPermissionsFlags.length); i++) {
                    if ((pi.requestedPermissionsFlags[i] & PackageInfo.REQUESTED_PERMISSION_GRANTED) == 0) continue;
                    String perm = pi.requestedPermissions[i];
                    camera |= android.Manifest.permission.CAMERA.equals(perm);
                    mic |= android.Manifest.permission.RECORD_AUDIO.equals(perm);
                    location |= android.Manifest.permission.ACCESS_FINE_LOCATION.equals(perm) || android.Manifest.permission.ACCESS_COARSE_LOCATION.equals(perm);
                }
                if (camera || mic || location) sensitive++;
            } catch (PackageManager.NameNotFoundException | SecurityException e) { unavailable++; }
        }
        b.append("\nPermission review: ").append(reviewed).append(" visible launchable apps; ")
                .append(sensitive).append(" have reported camera, microphone or location grants; ")
                .append(unavailable).append(" unavailable. Grants are not evidence of malware.\n\n");
        String folder = SmartAdvisor.prefs(c).getString("scan_folder", "");
        if (folder.isEmpty()) {
            b.append("Folder: not selected. No files scanned automatically.\n");
        } else {
            FolderResult f = folder(c, Uri.parse(folder));
            b.append(f.text);
            alert |= f.testMatches > 0;
        }
        checkCancelled();
        b.append("\n\nAdaptive advisor\n").append(SmartAdvisor.explain(c,s));
        SmartAdvisor.learn(c,s);
        return new Report(b.toString(), alert);
    }

    private static final class FolderResult {
        final String text; final int testMatches;
        FolderResult(String text,int matches){this.text=text;testMatches=matches;}
    }

    private static FolderResult folder(Context c, Uri tree) throws InterruptedException {
        int inspected=0, skipped=0, matches=0, executable=0, entries=0;
        long bytes=0;
        boolean truncated=false;
        String issue="";
        try {
            Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
            String[] columns={DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,DocumentsContract.Document.COLUMN_SIZE};
            try(Cursor cursor=c.getContentResolver().query(children,columns,null,null,null)){
                if(cursor==null) throw new IllegalStateException("Folder unavailable");
                while(cursor.moveToNext()){
                    checkCancelled();
                    if(++entries>128 || inspected>=MAX_FILES || bytes>=MAX_TOTAL){truncated=true;break;}
                    if(DocumentsContract.Document.MIME_TYPE_DIR.equals(cursor.getString(2))){skipped++;continue;}
                    if(!cursor.isNull(3) && (cursor.getLong(3)>MAX_FILE || cursor.getLong(3)>MAX_TOTAL-bytes)){skipped++;continue;}
                    Uri file=DocumentsContract.buildDocumentUriUsingTree(tree,cursor.getString(0));
                    String name=cursor.isNull(1)?"":cursor.getString(1).toLowerCase(Locale.ROOT);
                    long count=0; boolean complete=true;
                    MessageDigest digest=MessageDigest.getInstance("SHA-256");
                    try(InputStream in=c.getContentResolver().openInputStream(file)){
                        if(in==null){skipped++;continue;}
                        byte[] buf=new byte[32768];
                        while(true){
                            checkCancelled();
                            long remaining=Math.min(MAX_FILE-count,MAX_TOTAL-bytes);
                            if(remaining<=0){complete=false;break;}
                            int n=in.read(buf,0,(int)Math.min(buf.length,remaining));
                            if(n<0)break;
                            if(n==0){complete=false;break;}
                            count+=n;bytes+=n;digest.update(buf,0,n);
                        }
                    } catch(InterruptedException e){throw e;}
                    catch(Exception e){skipped++;continue;}
                    if(!complete){skipped++;truncated=true;continue;}
                    inspected++;
                    StringBuilder hex=new StringBuilder();
                    for(byte v:digest.digest())hex.append(String.format(Locale.US,"%02x",v&255));
                    if(EICAR_SHA256.equals(hex.toString()))matches++;
                    if(name.matches(".*\\.(apk|apks|xapk|exe|dex|js|sh|bat|ps1)$"))executable++;
                }
            }
        } catch(InterruptedException e){throw e;}
        catch(Exception e){issue="\nFolder access incomplete or revoked. Reselect a folder if needed.";}
        String text="Selected folder (direct files only): "+inspected+" inspected; "+skipped+" skipped; "
                +executable+" executable/script names; "+matches+" harmless EICAR test matches."
                +(truncated?"\nScan limits reached; results are incomplete.":"")+issue
                +"\nLimits: 16 files, 8 MiB per file, 32 MiB total, 128 entries. Subfolders excluded. No actual malware database; safety remains unknown.";
        return new FolderResult(text,matches);
    }
}
