package client;
import java.net.ServerSocket;
import java.io.IOException;
import java.util.*;

public class TraceTest {
    public static void main(String[] args) throws Exception {
        try (var lab = new Lab()) {
            try (var occupied = new ServerSocket(5000)) {
                try {
                    lab.start();
                    throw new AssertionError("Port conflict undetected");
                } catch (IOException expected) {
                    if (!expected.getMessage().contains("5000") || lab.online()) throw expected;
                }
            }
            lab.start();
            List<Integer> trace = new ArrayList<>();
            Lab.Sink sink = (stage, text) -> {
                trace.add(stage);
                if (stage == 2 && !text.contains(".dispatch")) throw new AssertionError(text);
            };
            if (lab.invoke("first",7,"+",5,true,sink)!=12 ||
                !trace.equals(List.of(-1,0,1,2,3,4,5))) throw new AssertionError(trace);
            lab.drop();
            trace.clear();
            if (lab.invoke("cached",9,"/",2,false,sink)!=4.5 ||
                !trace.equals(List.of(0,1,2,3,4,5))) throw new AssertionError(trace);
            trace.clear();
            try {
                lab.invoke("bad",1,"/",0,false,sink);
                throw new AssertionError("Division by zero succeeded");
            } catch (java.util.concurrent.ExecutionException expected) {
                if (!(expected.getCause() instanceof ArithmeticException) ||
                    !trace.equals(List.of(0,1,2,3))) throw new AssertionError(trace.toString(),expected);
            }
            System.out.println("PASS port conflict, dispatch, cached stub, division exception");
        }
    }
}

