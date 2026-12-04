package com.noapara.systemprint;

import android.print.*;
import android.printservice.*;
import android.bluetooth.*;
import android.content.Context;
import android.graphics.*;
import android.graphics.pdf.PdfRenderer;
import android.os.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class NoaparaPrintService extends PrintService {
    private static final UUID SPP=UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    @Override protected PrinterDiscoverySession onCreatePrinterDiscoverySession(){return new Discovery();}
    @Override protected void onPrintJobQueued(PrintJob job){worker.execute(()->printJob(job));}
    @Override protected void onRequestCancelPrintJob(PrintJob job){job.cancel();}
    private class Discovery extends PrinterDiscoverySession {
        private final Map<PrinterId,PrinterInfo> known=new HashMap<>();
        @Override public void onStartPrinterDiscovery(List<PrinterId> priority){discover();}
        @Override public void onStopPrinterDiscovery(){}
        @Override public void onValidatePrinters(List<PrinterId> ids){discover();}
        @Override public void onStartPrinterStateTracking(PrinterId id){discover();}
        @Override public void onStopPrinterStateTracking(PrinterId id){}
        @Override public void onDestroy(){}
        private void discover(){
            ArrayList<PrinterInfo> found=new ArrayList<>();
            BluetoothAdapter a=BluetoothAdapter.getDefaultAdapter(); if(a!=null){
                try{if(Build.VERSION.SDK_INT<31||checkSelfPermission("android.permission.BLUETOOTH_CONNECT")==android.content.pm.PackageManager.PERMISSION_GRANTED){
                    String saved=getSharedPreferences("noapara_print",0).getString("mac","");
                    for(BluetoothDevice d:a.getBondedDevices())if(saved.isEmpty()||saved.equals(d.getAddress())){
                        PrinterId id=generatePrinterId(d.getAddress());
                        PrinterCapabilitiesInfo caps=new PrinterCapabilitiesInfo.Builder(id)
                            .addMediaSize(new PrintAttributes.MediaSize("58mm","58 mm",2283,4000),true)
                            .addMediaSize(new PrintAttributes.MediaSize("50mm","50 mm",1969,4000),false)
                            .addMediaSize(new PrintAttributes.MediaSize("40mm","40 mm",1575,4000),false)
                            .addResolution(new PrintAttributes.Resolution("203dpi","203 dpi",203,203),true)
                            .setColorModes(PrintAttributes.COLOR_MODE_MONOCHROME,PrintAttributes.COLOR_MODE_MONOCHROME).build();
                        PrinterInfo info=new PrinterInfo.Builder(id,d.getName()==null?"Noapara Thermal Printer":d.getName(),PrinterInfo.STATUS_IDLE).setDescription("Bluetooth Thermal Printer · "+d.getAddress()).setCapabilities(caps).build();found.add(info);known.put(id,info);
                    }
                }}catch(SecurityException ignored){}
            }
            if(!found.isEmpty())addPrinters(found);else if(!known.isEmpty())removePrinters(new ArrayList<>(known.keySet()));
        }
    }
    private void printJob(PrintJob job){
        String mac=getSharedPreferences("noapara_print",0).getString("mac","");
        if(mac.isEmpty()){job.fail("Noapara Printer অ্যাপে Bluetooth Printer নির্বাচন করে Save করুন");return;}
        BluetoothSocket socket=null; PdfRenderer renderer=null;
        try{
            if(Build.VERSION.SDK_INT>=31&&checkSelfPermission("android.permission.BLUETOOTH_CONNECT")!=android.content.pm.PackageManager.PERMISSION_GRANTED)throw new SecurityException("Bluetooth permission not granted");
            BluetoothDevice device=BluetoothAdapter.getDefaultAdapter().getRemoteDevice(mac);
            socket=device.createRfcommSocketToServiceRecord(SPP);socket.connect();OutputStream out=socket.getOutputStream();
            android.os.ParcelFileDescriptor pfd=job.getDocument().getData(); if(pfd==null)throw new IOException("Print document missing");
            renderer=new PdfRenderer(pfd); int width=paperDots();
            for(int i=0;i<renderer.getPageCount();i++){
                PdfRenderer.Page page=renderer.openPage(i);
                float scale=(width-16)/(float)page.getWidth();int h=Math.max(1,Math.round(page.getHeight()*scale));
                Bitmap bitmap=Bitmap.createBitmap(width,h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(bitmap);c.drawColor(Color.WHITE);
                page.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_PRINT);page.close();
                sendRaster(out,bitmap);bitmap.recycle();out.write(new byte[]{0x0a,0x0a});out.flush();
            }
            out.write(new byte[]{0x1d,0x56,0x00});out.flush();job.complete();
        }catch(Exception e){job.fail("প্রিন্ট করা যায়নি: "+(e.getMessage()==null?"Bluetooth/PDF error":e.getMessage()));}
        finally{try{if(renderer!=null)renderer.close();}catch(Exception ignored){}try{if(socket!=null)socket.close();}catch(Exception ignored){}}
    }
    private int paperDots(){String p=getSharedPreferences("noapara_print",0).getString("paper","58mm");return p.equals("40mm")?256:p.equals("50mm")?320:384;}
    private void sendRaster(OutputStream out,Bitmap b)throws IOException{
        int w=b.getWidth(),h=b.getHeight(),bytes=(w+7)/8;out.write(new byte[]{0x1d,0x76,0x30,0,(byte)(bytes&255),(byte)((bytes>>8)&255),(byte)(h&255),(byte)((h>>8)&255)});
        byte[] row=new byte[bytes];for(int y=0;y<h;y++){Arrays.fill(row,(byte)0);for(int x=0;x<w;x++){int color=b.getPixel(x,y);int gray=(Color.red(color)*299+Color.green(color)*587+Color.blue(color)*114)/1000;if(gray<170)row[x/8]|=(byte)(0x80>>(x%8));}out.write(row);}
    }
}
