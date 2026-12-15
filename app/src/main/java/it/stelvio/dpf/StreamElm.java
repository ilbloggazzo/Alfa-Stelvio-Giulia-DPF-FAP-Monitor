package it.stelvio.dpf;
import android.bluetooth.*;
import android.content.Context;
import android.net.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.concurrent.*;

/** ELM serial prompt transport for paired SPP or explicit local Wi-Fi TCP endpoint. */
final class StreamElm implements ElmTransport {
    private final BluetoothDevice device; private final Context context; private final String endpoint; private final Consumer<String> trace;
    private static final UUID SPP=UUID.fromString("00001101-0000-1000-8000-00805f9b34fb");
    private volatile BluetoothSocket bt; private volatile Socket tcp; private volatile boolean closed;
    private InputStream in; private OutputStream out;
    private final ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor();
    StreamElm(BluetoothDevice d,Consumer<String> log){device=d;context=null;endpoint=null;trace=log;}
    StreamElm(Context c,String e){device=null;context=c;endpoint=e;trace=null;}
    private void log(String message){if(trace!=null)trace.accept(message);}
    private void connectClassic() throws Exception {
        if(device.getBondState()!=BluetoothDevice.BOND_BONDED)throw new IOException("SPP: associare il lettore nelle impostazioni Bluetooth");
        IOException first=null;
        for(int attempt=0;attempt<2;attempt++){
            if(closed)throw new IOException("Trasporto chiuso");
            String mode=attempt==0?"RFCOMM standard":"RFCOMM compatibilità (non autenticato)";
            log("SPP: tentativo "+mode);
            BluetoothSocket b=null; ScheduledFuture<?> deadline=null; boolean success=false;
            try{
                b=attempt==0?device.createRfcommSocketToServiceRecord(SPP):device.createInsecureRfcommSocketToServiceRecord(SPP);
                bt=b;if(closed)throw new IOException("Trasporto chiuso");
                final BluetoothSocket candidate=b;
                deadline=timer.schedule(()->{try{candidate.close();}catch(IOException ignored){}},12,TimeUnit.SECONDS);
                b.connect();
                if(!deadline.cancel(false))throw new IOException("Timeout RFCOMM");
                if(closed)throw new IOException("Trasporto chiuso");
                in=b.getInputStream();out=b.getOutputStream();success=true;log("SPP: collegato con "+mode);return;
            }catch(IOException e){
                log("SPP: "+mode+" fallito: "+error(e));
                if(attempt==0)first=e;else {IOException failure=new IOException("SPP non collegato: "+error(e));if(first!=null)failure.addSuppressed(first);throw failure;}
            }finally{if(deadline!=null)deadline.cancel(false);if(!success&&b!=null){try{b.close();}catch(IOException ignored){}if(bt==b)bt=null;}}
        }
    }
    private static String error(Exception e){return e.getMessage()==null?e.getClass().getSimpleName():e.getMessage();}
    public void connect() throws Exception {
        if(device!=null){connectClassic();return;}
        ScheduledFuture<?> deadline=timer.schedule(this::close,15,TimeUnit.SECONDS);
        try {
            if(closed)throw new IOException("Trasporto chiuso");
            {
                String[] parts=endpoint.split(":"); if(parts.length!=2||!AdapterConfig.localIp(parts[0]))throw new IOException("Indirizzo Wi-Fi non valido");
                int port=Integer.parseInt(parts[1]);if(port<1||port>65535)throw new IOException("Porta non valida");
                ConnectivityManager cm=context.getSystemService(ConnectivityManager.class);Network wifi=null;
                for(Network n:cm.getAllNetworks()){NetworkCapabilities cap=cm.getNetworkCapabilities(n);if(cap!=null&&cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)){wifi=n;break;}}
                if(wifi==null)throw new IOException("Collega il telefono alla rete Wi-Fi OBD");
                Socket s=wifi.getSocketFactory().createSocket();tcp=s;if(closed){s.close();throw new IOException("Trasporto chiuso");}s.connect(new InetSocketAddress(parts[0],port),8000);s.setSoTimeout(5000);in=s.getInputStream();out=s.getOutputStream();
            }
        }finally{deadline.cancel(false);}
    }
    public synchronized String command(String command)throws Exception{
        if(closed||out==null||in==null)throw new IOException("ELM non collegato");
        ScheduledFuture<?> deadline=timer.schedule(this::close,6,TimeUnit.SECONDS);
        try{out.write((command+"\r").getBytes(StandardCharsets.US_ASCII));out.flush();StringBuilder b=new StringBuilder();while(!closed){int x=in.read();if(x<0)throw new EOFException("ELM disconnesso");if(x=='>')return b.toString();b.append((char)x);if(b.length()>8192)throw new IOException("Risposta troppo lunga");}throw new IOException("Timeout ELM");}finally{deadline.cancel(false);}
    }
    @Override public synchronized String listenOilCan()throws Exception{
        if(closed||out==null||in==null)throw new IOException("ELM non collegato");
        ScheduledFuture<?> deadline=timer.schedule(this::close,6,TimeUnit.SECONDS);
        try{
            out.write("ATMA\r".getBytes(StandardCharsets.US_ASCII));out.flush();
            long until=System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(700);
            boolean stopped=false;StringBuilder data=new StringBuilder();
            while(!closed){
                long left=until-System.nanoTime();
                if(left<=0){
                    if(stopped)throw new IOException("Prompt CAN non ricevuto");
                    out.write(32);out.flush();stopped=true;until=System.nanoTime()+TimeUnit.SECONDS.toNanos(3);continue;
                }
                if(in.available()==0){Thread.sleep(10);continue;}
                int x=in.read();if(x<0)throw new EOFException("ELM disconnesso");
                if(x=='>')return data.toString();
                if(data.length()<8192)data.append((char)x);
            }
            throw new IOException("Monitor CAN interrotto");
        }finally{deadline.cancel(false);}
    }
    public void close(){closed=true;try{if(bt!=null)bt.close();}catch(IOException ignored){}try{if(tcp!=null)tcp.close();}catch(IOException ignored){}timer.shutdownNow();}
}
