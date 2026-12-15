package it.stelvio.dpf;

import android.bluetooth.*;
import android.content.Context;
import android.os.Build;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.*;

/** Serial ELM transport over known BLE GATT UART profiles. One command in flight. */
final class BleElm implements ElmTransport {
    private static UUID shortId(String s){return UUID.fromString("0000"+s+"-0000-1000-8000-00805f9b34fb");}
    private static final UUID CCC=shortId("2902");
    private static final UUID[][] PROFILES={
        {shortId("18f0"),shortId("2af0"),shortId("2af1")},
        {shortId("fff0"),shortId("fff1"),shortId("fff2")},
        {shortId("ffe0"),shortId("ffe1"),shortId("ffe1")},
        {UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9e"),UUID.fromString("6e400003-b5a3-f393-e0a9-e50e24dcca9e"),UUID.fromString("6e400002-b5a3-f393-e0a9-e50e24dcca9e")}
    };
    private final Context context; private final BluetoothDevice device;
    private volatile BluetoothGatt gatt; private volatile boolean closed=false;
    private volatile BluetoothGattCharacteristic rx,tx;
    private final CompletableFuture<Void> ready=new CompletableFuture<>();
    private volatile CompletableFuture<Void> written;
    private final BlockingQueue<Integer> bytes=new LinkedBlockingQueue<>();
    BleElm(Context c,BluetoothDevice d){context=c;device=d;}
    private void fail(String msg){IOException e=new IOException(msg);ready.completeExceptionally(e);CompletableFuture<Void> w=written;if(w!=null)w.completeExceptionally(e);bytes.offer(-1);}
    private final BluetoothGattCallback callback=new BluetoothGattCallback(){
        @Override public void onConnectionStateChange(BluetoothGatt g,int status,int state){
            if(closed)return;
            if(status!=BluetoothGatt.GATT_SUCCESS||state==BluetoothProfile.STATE_DISCONNECTED){fail("BLE disconnesso: "+status);return;}
            if(state==BluetoothProfile.STATE_CONNECTED&&!g.discoverServices())fail("Impossibile rilevare servizi GATT");
        }
        @Override public void onServicesDiscovered(BluetoothGatt g,int status){
            if(closed)return;
            if(status!=BluetoothGatt.GATT_SUCCESS){fail("Ricerca servizi BLE fallita");return;}
            for(UUID[] p:PROFILES){BluetoothGattService svc=g.getService(p[0]);if(svc!=null&&select(svc.getCharacteristic(p[1]),svc.getCharacteristic(p[2])))break;}
            // Vgate firmware alternatives: only accept a unique UART pair inside a known vendor service.
            if(rx==null){BluetoothGattService svc=g.getService(UUID.fromString("e7810a71-73ae-499d-8c15-faa9aef0c3f2"));if(svc!=null){BluetoothGattCharacteristic r=null,t=null;int nr=0,nt=0;for(BluetoothGattCharacteristic c:svc.getCharacteristics()){if(canNotify(c)){r=c;nr++;}if(canWrite(c)){t=c;nt++;}}if(nr==1&&nt==1)select(r,t);}}
            if(rx==null){fail("Profilo UART BLE non riconosciuto");return;}
            BluetoothGattDescriptor desc=rx.getDescriptor(CCC);
            if(desc==null||!g.setCharacteristicNotification(rx,true)){fail("Notifiche GATT non disponibili");return;}
            byte[] value=(rx.getProperties()&BluetoothGattCharacteristic.PROPERTY_NOTIFY)!=0?BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE:BluetoothGattDescriptor.ENABLE_INDICATION_VALUE;
            boolean ok;if(Build.VERSION.SDK_INT>=33)ok=g.writeDescriptor(desc,value)==BluetoothStatusCodes.SUCCESS;else{desc.setValue(value);ok=g.writeDescriptor(desc);}if(!ok)fail("Attivazione notifiche BLE fallita");
        }
        @Override public void onDescriptorWrite(BluetoothGatt g,BluetoothGattDescriptor d,int status){if(!closed&&CCC.equals(d.getUuid())){if(status==BluetoothGatt.GATT_SUCCESS)ready.complete(null);else fail("Errore descrittore GATT: "+status);}}
        @Override public void onCharacteristicWrite(BluetoothGatt g,BluetoothGattCharacteristic c,int status){CompletableFuture<Void> w=written;if(w!=null&&tx!=null&&c.getUuid().equals(tx.getUuid())){if(status==BluetoothGatt.GATT_SUCCESS)w.complete(null);else w.completeExceptionally(new IOException("Errore scrittura BLE: "+status));}}
        @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] v){receive(c,v);}
        @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c){receive(c,c.getValue());}
    };
    private static boolean canNotify(BluetoothGattCharacteristic c){return c!=null&&(c.getProperties()&(BluetoothGattCharacteristic.PROPERTY_NOTIFY|BluetoothGattCharacteristic.PROPERTY_INDICATE))!=0;}
    private static boolean canWrite(BluetoothGattCharacteristic c){return c!=null&&(c.getProperties()&(BluetoothGattCharacteristic.PROPERTY_WRITE|BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE))!=0;}
    private boolean select(BluetoothGattCharacteristic r,BluetoothGattCharacteristic t){if(!canNotify(r)||!canWrite(t))return false;rx=r;tx=t;return true;}
    private void receive(BluetoothGattCharacteristic c,byte[] v){if(!closed&&rx!=null&&rx.getUuid().equals(c.getUuid())&&v!=null)for(byte b:v)bytes.offer(b&255);}
    public void connect()throws Exception{if(closed)throw new IOException("BLE chiuso");BluetoothGatt newGatt=device.connectGatt(context,false,callback,BluetoothDevice.TRANSPORT_LE);if(newGatt==null)throw new IOException("GATT non disponibile");gatt=newGatt;if(closed){newGatt.close();throw new IOException("BLE chiuso");}ready.get(15,TimeUnit.SECONDS);}
    public synchronized String command(String cmd)throws Exception{
        BluetoothGatt g=gatt;BluetoothGattCharacteristic c=tx;if(closed||g==null||c==null)throw new IOException("BLE non connesso");
        if(bytes.contains(-1))throw new IOException("BLE disconnesso");bytes.clear();
        byte[] data=(cmd+"\r").getBytes(StandardCharsets.US_ASCII);int type=(c.getProperties()&BluetoothGattCharacteristic.PROPERTY_WRITE)!=0?BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT:BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE;
        CompletableFuture<Void> w=new CompletableFuture<>();written=w;
        boolean ok;if(Build.VERSION.SDK_INT>=33)ok=g.writeCharacteristic(c,data,type)==BluetoothStatusCodes.SUCCESS;else{c.setWriteType(type);c.setValue(data);ok=g.writeCharacteristic(c);}if(!ok)throw new IOException("Invio BLE fallito");
        w.get(4,TimeUnit.SECONDS);written=null;
        long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);StringBuilder out=new StringBuilder();
        while(!closed){long remaining=end-System.nanoTime();if(remaining<=0)break;Integer b=bytes.poll(remaining,TimeUnit.NANOSECONDS);if(b==null)break;if(b<0)throw new IOException("BLE disconnesso");if(b=='>')return out.toString();out.append((char)b.intValue());if(out.length()>8192)throw new IOException("Risposta troppo lunga");}throw new IOException("Timeout risposta ELM327");
    }
    // Bounded passive monitor: one serialized UART exchange; do not send a new command before prompt.
    private void writeMonitorBytes(byte[] data)throws Exception{
        BluetoothGatt g=gatt;BluetoothGattCharacteristic c=tx;
        if(closed||g==null||c==null)throw new IOException("BLE non connesso");
        int type=(c.getProperties()&BluetoothGattCharacteristic.PROPERTY_WRITE)!=0?BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT:BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE;
        CompletableFuture<Void> w=new CompletableFuture<>();written=w;
        try{
            boolean ok;if(Build.VERSION.SDK_INT>=33)ok=g.writeCharacteristic(c,data,type)==BluetoothStatusCodes.SUCCESS;else{c.setWriteType(type);c.setValue(data);ok=g.writeCharacteristic(c);}
            if(!ok)throw new IOException("Invio BLE fallito");
            w.get(4,TimeUnit.SECONDS);
        }finally{written=null;}
    }
    @Override public synchronized String listenOilCan()throws Exception{
        if(closed||bytes.contains(-1))throw new IOException("BLE disconnesso");
        bytes.clear();writeMonitorBytes("ATMA\r".getBytes(StandardCharsets.US_ASCII));
        long until=System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(700);
        boolean stopped=false;StringBuilder out=new StringBuilder();
        while(!closed){
            long left=until-System.nanoTime();
            if(left<=0){
                if(stopped)throw new IOException("Prompt CAN non ricevuto");
                writeMonitorBytes(new byte[]{32});stopped=true;until=System.nanoTime()+TimeUnit.SECONDS.toNanos(3);continue;
            }
            Integer b=bytes.poll(Math.min(left,TimeUnit.MILLISECONDS.toNanos(50)),TimeUnit.NANOSECONDS);
            if(b==null)continue;if(b<0)throw new IOException("BLE disconnesso");
            if(b=='>')return out.toString();
            if(out.length()<8192)out.append((char)b.intValue());
        }
        throw new IOException("Monitor CAN interrotto");
    }
    @Override public void close(){closed=true;fail("BLE chiuso");BluetoothGatt g=gatt;gatt=null;if(g!=null){try{g.disconnect();}catch(Exception ignored){}try{g.close();}catch(Exception ignored){}}}
}
