package com.noapara.systemprint;

import android.Manifest;
import android.app.Activity;
import android.print.PrintManager;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.print.PrintAttributes;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.graphics.RectF;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.content.Intent;
import java.io.InputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import java.util.*;

public class SettingsActivity extends Activity {
    private final ArrayList<BluetoothDevice> devices = new ArrayList<>();
    private Spinner printerSpinner, paperSpinner;
    private TextView status;
    private static final int REQ_BT=91;
    private static final int REQ_IMAGE=92;
    private Uri selectedImage;
    private ImageView imagePreview;
    @Override public void onCreate(Bundle b){super.onCreate(b); build(); load();}
    private void build(){
        LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setPadding(32,32,32,32); root.setBackgroundColor(0xfff6f8f7);
        TextView title=new TextView(this); title.setText("NOAPARA SYSTEM PRINT"); title.setTextSize(23); title.setTextColor(0xff124b38); title.setTypeface(null,1); root.addView(title);
        TextView help=new TextView(this); help.setText("এটি Android-এর System Print Service। প্রথমে Bluetooth Settings থেকে Thermal Printer Pair করুন, তারপর এখানে নির্বাচন করে Save করুন।"); help.setTextSize(15); help.setPadding(0,16,0,20); root.addView(help);
        TextView p=new TextView(this);p.setText("Bluetooth Printer");p.setTextSize(17);root.addView(p);
        printerSpinner=new Spinner(this);root.addView(printerSpinner);
        Button refresh=new Button(this);refresh.setText("Paired Printer Refresh");root.addView(refresh);refresh.setOnClickListener(v->load());
        TextView paper=new TextView(this);paper.setText("Paper Size");paper.setTextSize(17);paper.setPadding(0,18,0,4);root.addView(paper);
        paperSpinner=new Spinner(this);paperSpinner.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"58mm","50mm","40mm"}));root.addView(paperSpinner);
        Button imagePick=new Button(this);imagePick.setText("GALLERY থেকে ছবি নির্বাচন করুন");root.addView(imagePick);imagePick.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,REQ_IMAGE);});
        imagePreview=new ImageView(this);imagePreview.setAdjustViewBounds(true);imagePreview.setMaxHeight(260);root.addView(imagePreview);
        Button imagePrint=new Button(this);imagePrint.setText("ছবি প্রিন্ট করুন");root.addView(imagePrint);imagePrint.setOnClickListener(v->printSelectedImage());
        Button save=new Button(this);save.setText("SAVE PRINTER SETTINGS");root.addView(save);save.setOnClickListener(v->save());
        Button enable=new Button(this);enable.setText("OPEN ANDROID PRINT SETTINGS");root.addView(enable);enable.setOnClickListener(v->{try{startActivity(new android.content.Intent("android.settings.ACTION_PRINT_SETTINGS"));}catch(Exception e){startActivity(new android.content.Intent(android.provider.Settings.ACTION_SETTINGS));}});
        status=new TextView(this);status.setTextSize(14);status.setPadding(0,18,0,0);root.addView(status);setContentView(root);
    }
    private boolean permission(){if(Build.VERSION.SDK_INT>=31&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},REQ_BT);return false;}return true;}
    private void load(){if(!permission())return;try{BluetoothAdapter a=BluetoothAdapter.getDefaultAdapter();devices.clear();ArrayList<String> labels=new ArrayList<>();if(a!=null)for(BluetoothDevice d:a.getBondedDevices()){devices.add(d);labels.add((d.getName()==null?"Thermal Printer":d.getName())+" ("+d.getAddress()+")");}if(labels.isEmpty())labels.add("কোনো Paired Printer নেই");printerSpinner.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,labels));String saved=getSharedPreferences("noapara_print",0).getString("mac","");for(int i=0;i<devices.size();i++)if(devices.get(i).getAddress().equals(saved))printerSpinner.setSelection(i);String paper=getSharedPreferences("noapara_print",0).getString("paper","58mm");paperSpinner.setSelection(paper.equals("50mm")?1:paper.equals("40mm")?2:0);status.setText("পাওয়া গেছে: "+devices.size()+"টি Paired Device");}catch(SecurityException e){status.setText("Bluetooth permission দিন");}}
    private void save(){if(devices.isEmpty()||printerSpinner.getSelectedItemPosition()<0||printerSpinner.getSelectedItemPosition()>=devices.size()){status.setText("আগে একটি Printer Pair ও নির্বাচন করুন");return;}String mac=devices.get(printerSpinner.getSelectedItemPosition()).getAddress();String paper=(String)paperSpinner.getSelectedItem();getSharedPreferences("noapara_print",0).edit().putString("mac",mac).putString("paper",paper).apply();status.setText("সেভ হয়েছে: "+mac+" / "+paper+"\nএখন Android Print Settings থেকে Noapara System Print চালু করুন।");}
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){super.onActivityResult(requestCode,resultCode,data);if(requestCode==REQ_IMAGE&&resultCode==RESULT_OK&&data!=null&&data.getData()!=null){selectedImage=data.getData();try{getContentResolver().takePersistableUriPermission(selectedImage,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}imagePreview.setImageURI(selectedImage);status.setText("ছবি নির্বাচন হয়েছে। এখন ছবি প্রিন্ট করুন চাপুন।");}}
    private void printSelectedImage(){
        if(selectedImage==null){status.setText("আগে Gallery থেকে একটি ছবি নির্বাচন করুন");return;}
        String paper=getSharedPreferences("noapara_print",0).getString("paper","58mm");
        int widthMils=paper.equals("40mm")?1575:paper.equals("50mm")?1969:2283;
        PrintAttributes.MediaSize media=new PrintAttributes.MediaSize("NOAPARA_"+paper,paper,widthMils,11000);
        PrintAttributes attrs=new PrintAttributes.Builder().setMediaSize(media).setResolution(new PrintAttributes.Resolution("203dpi","203 dpi",203,203)).setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME).build();
        PrintManager pm=(PrintManager)getSystemService(PRINT_SERVICE);
        pm.print("Noapara Image Print",new ImageAdapter(selectedImage),attrs);
    }
    private class ImageAdapter extends PrintDocumentAdapter {
        private final Uri uri; ImageAdapter(Uri u){uri=u;}
        @Override public void onLayout(PrintAttributes oldA,PrintAttributes newA,CancellationSignal cancel,LayoutResultCallback cb,android.os.Bundle extras){if(cancel.isCanceled()){cb.onLayoutCancelled();return;}PrintDocumentInfo info=new PrintDocumentInfo.Builder("Noapara-Image.pdf").setContentType(PrintDocumentInfo.CONTENT_TYPE_PHOTO).setPageCount(1).build();cb.onLayoutFinished(info,true);}
        @Override public void onWrite(PageRange[] pages,ParcelFileDescriptor dest,CancellationSignal cancel,WriteResultCallback cb){PdfDocument pdf=null;Bitmap bmp=null;try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("ছবি খোলা যায়নি");bmp=BitmapFactory.decodeStream(in);if(bmp==null)throw new IOException("ছবির ফরম্যাট সমর্থিত নয়");pdf=new PdfDocument();int w=412,h=792;PdfDocument.Page page=pdf.startPage(new PdfDocument.PageInfo.Builder(w,h,1).create());Canvas c=page.getCanvas();c.drawColor(Color.WHITE);Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);float scale=Math.min((w-20f)/bmp.getWidth(),(h-20f)/bmp.getHeight());float dw=bmp.getWidth()*scale,dh=bmp.getHeight()*scale;RectF dst=new RectF((w-dw)/2f,(h-dh)/2f,(w+dw)/2f,(h+dh)/2f);c.drawBitmap(bmp,null,dst,paint);pdf.finishPage(page);try(FileOutputStream out=new FileOutputStream(dest.getFileDescriptor())){pdf.writeTo(out);}cb.onWriteFinished(new PageRange[]{PageRange.ALL_PAGES});}catch(Exception e){cb.onWriteFailed(e.getMessage()==null?"ছবি প্রিন্টের PDF তৈরি হয়নি":e.getMessage());}finally{if(pdf!=null)pdf.close();if(bmp!=null)bmp.recycle();}}
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==REQ_BT)load();}
}
