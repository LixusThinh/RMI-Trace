package api;
import java.rmi.*;
public interface Calculator extends Remote {
    double compute(String id, double a, String op, double b) throws RemoteException;
}
