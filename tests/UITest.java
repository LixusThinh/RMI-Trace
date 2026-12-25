package client;
import javafx.application.*;
import javafx.stage.*;
import javafx.animation.*;
import javafx.util.Duration;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
public class UITest extends Main{
 int t;
 void shot(String file){
 try{var im=stage.getScene().snapshot(null);int w=(int)im.getWidth(),h=(int)im.getHeight();
 var b=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
 for(int i=0;i<w;i++)for(int j=0;j<h;j++) b.setRGB(i,j,im.getPixelReader().getArgb(i,j));
 ImageIO.write(b,"png",new File("preview/"+(Boolean.getBoolean("bilingual")?"lang-":"")+file+".png"));}catch(Exception e){e.printStackTrace();}
 }
 public void start(Stage s)throws Exception{
 java.nio.file.Files.createDirectories(java.nio.file.Path.of("preview"));
 super.start(s);
 boolean bilingual = Boolean.getBoolean("bilingual");
 var toggle = (javafx.scene.control.Button)s.getScene().lookup("#language");
  if(Boolean.getBoolean("small")){s.setWidth(1100);s.setHeight(720);}
 Timeline test=new Timeline(new KeyFrame(Duration.millis(1250),e->{
 if((t==0||t>=8)&&busy)return; if(t>=1&&t<=6&&next.isDisabled())return;
 System.out.println(t+" "+status.getText()+" "+details.getText());
 switch(t++){
 case 0-> {shot("initial");mode.getSelectionModel().select(1);send.fire();}
 case 1->{shot("lookup");next.fire();} case 2,5,6,7->next.fire(); case 3->{if(bilingual) toggle.fire(); if(Boolean.getBoolean("projector")) stage.setFullScreen(true); next.fire();}
 case 4->{
 if(bilingual && (!details.getText().startsWith("On JDK") || mode.getSelectionModel().getSelectedIndex()!=1 || route.step!=2))throw new AssertionError();
 shot(stage.isFullScreen()?"fullscreen":"dispatch");stage.setFullScreen(false);next.fire();}
 case 8->{shot("done");logs.getChildren().get(3).getOnMouseClicked().handle(null);if(route.step!=2)throw new AssertionError();shot("replay");drop.fire();}
 case 9->{mode.getSelectionModel().select(2);send.fire();}
 case 10->{fresh.setSelected(true);send.fire();}
 case 11->{
 if(bilingual){
   if(!result.getText().equals("Error"))throw new AssertionError();
   toggle.fire();
 }
 if(!result.getText().equals("Lỗi"))throw new AssertionError();shot("fail");Platform.exit();}
 }}));test.setCycleCount(30);test.play();
 }
 public static void main(String[] args){Application.launch(UITest.class,args);}
}
