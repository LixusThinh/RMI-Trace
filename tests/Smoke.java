package client;
public class Smoke{
 public static void main(String[] args)throws Exception{
 try(var l=new Lab()){
 l.start();
 Lab.Sink s=(i,t)->System.out.println(i+" "+t);
 if(l.invoke("A",7,"+",5,true,s)!=12) throw new Error();
 l.drop();
 if(l.invoke("B",3,"*",5,false,s)!=15)throw new Error();
 try{l.invoke("C",1,"+",1,true,s);throw new Error();}catch(java.rmi.ConnectException ok){System.out.println("Expected lookup error");}
 try{l.invoke("D",1,"/",0,false,s);throw new Error();}catch(java.util.concurrent.ExecutionException ok){System.out.println(ok);}
 l.start();if(l.invoke("E",2,"-",5,true,s)!=-3)throw new Error();
 }}
}
