package server;
import api.Calculator;
import java.rmi.registry.*;
import java.rmi.server.*;
import java.util.concurrent.*;
import java.util.logging.*;
import java.io.*;

public final class Server implements Calculator {
    static final Server service = new Server();
    static final Semaphore resume = new Semaphore(0);
    static final ThreadLocal<Boolean> observed = new ThreadLocal<>();
    static final Logger calls=Logger.getLogger("sun.rmi.server.call");
    static void emit(String kind, String detail) {
        System.out.println("@"+kind+"|"+detail);
        System.out.flush();
        try { if(!resume.tryAcquire(180,TimeUnit.SECONDS)) throw new IllegalStateException("Timeout"); }
        catch (InterruptedException e) { throw new IllegalStateException(e); }
    }
    // Inspect the runtime stack while the RMI logger reports the incoming call.
    static String frame(){
        return StackWalker.getInstance().walk(s->s.filter(f->f.getMethodName().equals("dispatch")
            && f.getClassName().startsWith("sun.rmi.")).map(f->f.getClassName()+".dispatch")
            .findFirst().orElse(""));
    }
    static void observe(){
        calls.setUseParentHandlers(false);
        calls.setLevel(Level.FINER);
        calls.addHandler(new Handler(){
            public void flush(){} public void close(){}
            public void publish(LogRecord r){
                if(!r.getMessage().contains("api.Calculator.compute") || observed.get()!=null)return;
                String f=frame();
                if(!f.isEmpty()){ observed.set(true); emit("D",f+" • RMI call log"); }
            }
        });
    }
    public double compute(String id,double a,String op,double b){
        if(observed.get()==null){
            String f=frame();
            emit("D", f.isEmpty()?"Không thấy dispatch trong stack":f+" • tại đầu compute");
        }
        observed.remove();
        emit("S","Calculator.compute  •  "+id+"  •  "+Thread.currentThread().getName());
        double v=switch(op){
            case "+" -> a+b; case "-" -> a-b; case "*" -> a*b;
            case "/" -> {if(b==0)throw new ArithmeticException("Không thể chia cho 0");yield a/b;}
            default -> throw new IllegalArgumentException(op);
        };
        if(!Double.isFinite(v))throw new ArithmeticException("Tràn số");
        emit("R","return "+v);
        return v;
    }
    public static void main(String[] args)throws Exception{
        var stub=UnicastRemoteObject.exportObject(service,5000);
        try{
            Registry reg=LocateRegistry.getRegistry("127.0.0.1",1099);
            reg.rebind("Calc",stub);
            observe();
            System.out.println("@READY|Calc");
            BufferedReader in=new BufferedReader(new InputStreamReader(System.in));
            while(in.readLine()!=null) resume.release();
        } finally { UnicastRemoteObject.unexportObject(service,true); }
    }
}
