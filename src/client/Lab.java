package client;
import api.Calculator;
import java.io.*;
import java.nio.file.*;
import java.net.*;
import java.rmi.registry.*;
import java.lang.reflect.Proxy;
import java.util.concurrent.*;

final class Lab implements AutoCloseable {
    interface Sink {void event(int stage,String text) throws Exception;}
    private volatile Process registry, server;
    private BufferedReader lines;
    private Calculator stub;
    volatile boolean closed;
    final Path bin=Path.of(System.getProperty("java.home"),"bin");
    final String cp=System.getProperty("java.class.path");
    final Registry reg;
    Lab() throws Exception { reg=LocateRegistry.getRegistry("127.0.0.1",1099); }
    boolean online(){return registry!=null&&registry.isAlive();}
    boolean serverMissing(){return server==null||!server.isAlive();}
    boolean cached(){return stub!=null;}
    String exe(String name){return bin.resolve(name+(File.separatorChar=='\\'?".exe":"")).toString();}
    void start() throws Exception {
        stop();
        try {
            startProcesses();
        } catch (Exception failure) {
            stop();
            throw failure;
        }
    }
    private void startProcesses() throws Exception {
        for (int port : new int[]{1099, 5000}) {
            // Windows may release the listener shortly after the child exits.
            for (int attempt = 0; ; attempt++) try (ServerSocket test = new ServerSocket(port)) {
                break;
            } catch (BindException occupied) {
                if (attempt < 20) { Thread.sleep(100); continue; }
                throw new IOException("Cổng " + port + " đang bận. Đóng bản demo khác rồi khởi động lại.", occupied);
            }
        }
        var p=new ProcessBuilder(exe("rmiregistry"),"1099");
        p.environment().put("CLASSPATH",cp);
        registry=p.redirectErrorStream(true).redirectOutput(new File("registry.log")).start();
        if(closed){stop();return;}
        for(int i=0;;i++){
            try{reg.list();break;}catch(Exception e){if(i>=80||!online()) throw e;Thread.sleep(75);}
        }
        server=new ProcessBuilder(exe("java"),"-Dfile.encoding=UTF-8","-Dstdout.encoding=UTF-8",
            "-Djava.rmi.server.hostname=127.0.0.1","-Djava.rmi.server.logCalls=true",
            "-cp",cp,"server.Server").redirectError(new File("server.log")).start();
        if(closed){stop();return;}
        lines=server.inputReader(java.nio.charset.StandardCharsets.UTF_8);
        var reader = lines;
        var ready = new FutureTask<String>(reader::readLine);
        Thread.startVirtualThread(ready);
        if(!"@READY|Calc".equals(ready.get(15, TimeUnit.SECONDS)))throw new IOException("Xem server.log");
    }
    double invoke(String id,double a,String op,double b,boolean fresh,Sink ui)throws Exception {
        if(fresh||stub==null){
            ui.event(-1,"Registry.lookup(\"Calc\")   •   127.0.0.1:1099");
            stub=(Calculator)reg.lookup("Calc");
        }
        var target=stub;
        ui.event(0,id+"    compute("+a+", "+op+", "+b+")");
        ui.event(1,target.getClass().getName()+"   /   "+Proxy.getInvocationHandler(target).getClass().getSimpleName());
        var job=new FutureTask<Double>(() -> target.compute(id,a,op,b));
        Thread.startVirtualThread(job);
        while(!job.isDone()){
            if(!server.isAlive())throw new IOException("Server đã dừng");
            if(!lines.ready()){Thread.sleep(3);continue;}
            String line=lines.readLine();
            if(line==null)throw new EOFException();
            int step=switch(line.charAt(1)){case 'D'->2;case 'S'->3;case 'R'->4;default->throw new IOException(line);};
            ui.event(step,line.substring(3));
            server.getOutputStream().write(10);server.getOutputStream().flush();
        }
        double result=job.get();
        ui.event(5,"Stub trả về "+result+"   •   "+id);
        return result;
    }
    void drop() {kill(registry);}
    private void kill(Process p){if(p!=null&&p.isAlive()){p.destroy();try{if(!p.waitFor(1,TimeUnit.SECONDS))p.destroyForcibly();}catch(Exception e){p.destroyForcibly();}}}
    void stop(){kill(server);kill(registry);stub=null;}
    public void close(){closed=true;stop();}
}
