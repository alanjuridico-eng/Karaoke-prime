package br.prime.karaoke;
import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.media.*;
import android.graphics.Color;
import android.view.View;
import android.widget.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainActivity extends Activity {
 final Handler ui=new Handler(Looper.getMainLooper());
 final AtomicBoolean running=new AtomicBoolean(false);
 TextView status,score; ProgressBar meter; EditText query; Button mic;
 volatile int generation=0; volatile AudioRecord recorder;
 int purple=Color.rgb(112,73,207);
 @Override public void onCreate(Bundle b){super.onCreate(b);ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(24,48,24,32);root.setBackgroundColor(Color.rgb(22,18,34));scroll.addView(root);setContentView(scroll);
 label(root,"KARAOKÊ PRIME",30);label(root,"Escolha uma música e solte a voz",17);
 query=new EditText(this);query.setSingleLine(true);query.setHint("Música ou artista");query.setTextColor(Color.WHITE);query.setHintTextColor(0xffbbbbbb);root.addView(query);
 button(root,"Buscar karaokê no YouTube",v->search(query.getText().toString()));
 label(root,"Estilos populares",20);
 for(String genre:new String[]{"Sertanejo","Pagode","MPB","Gospel","Forró","Rock nacional","Pop"})button(root,genre,v->search(genre));
 label(root,"Teste sua voz • funciona offline",20);score=label(root,"—",42);meter=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);meter.setMax(100);root.addView(meter);status=label(root,"Toque para testar o microfone",16);
 mic=button(root,"Iniciar teste vocal",v->{if(running.get())stop();else requestMic();});
 button(root,"Ouvir nota de referência (Lá)",v->reference());
 label(root,"A busca abre o YouTube oficial. O teste vocal mede estabilidade, não a afinação de músicas comerciais.",14);
 }
 TextView label(LinearLayout r,String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(size);t.setPadding(0,12,0,12);r.addView(t);return t;}
 Button button(LinearLayout r,String s,View.OnClickListener l){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(Color.WHITE);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(purple));b.setOnClickListener(l);r.addView(b,new LinearLayout.LayoutParams(-1,-2));return b;}
 void search(String q){if(q.trim().isEmpty()){query.setError("Digite uma música ou artista");return;}stop();try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.youtube.com/results?search_query="+Uri.encode(q+" karaokê com letra"))));}catch(Exception e){status.setText("Nenhum navegador ou YouTube disponível.");}}
 void requestMic(){if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},7);}else start();}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==7){if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)start();else status.setText("Permita o microfone nas configurações do Android.");}}
 void start(){if(!running.compareAndSet(false,true))return;final int token=++generation;mic.setText("Encerrar teste");status.setText("Cante uma nota contínua");score.setText("—");new Thread(()->capture(token),"vocal").start();}
 void capture(int token){AudioRecord ar=null;try{int sr=16000;int min=AudioRecord.getMinBufferSize(sr,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);if(min<=0)throw new IllegalStateException("Entrada indisponível");ar=new AudioRecord(MediaRecorder.AudioSource.MIC,sr,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min,4096));if(ar.getState()!=AudioRecord.STATE_INITIALIZED)throw new IllegalStateException("Microfone não inicializado");recorder=ar;ar.startRecording();short[] b=new short[1024];double prev=0,total=0;int frames=0;while(running.get()&&generation==token){int n=ar.read(b,0,b.length);if(n<0)throw new IllegalStateException("Falha de leitura");if(n<512)continue;double energy=0;for(int i=0;i<n;i++)energy+=(double)b[i]*b[i];double rms=Math.sqrt(energy/n)/32768;double hz=rms>.012?pitch(b,n,sr):0;int level=(int)Math.min(100,rms*500);if(hz>0){double v=prev>0?Math.max(0,100-Math.abs(1200*Math.log(hz/prev)/Math.log(2))/4):70;prev=hz;total+=v;frames++;}final int s=frames==0?0:(int)Math.round(total/frames);final boolean voiced=hz>0;ui.post(()->{if(generation==token&&running.get()){meter.setProgress(level);score.setText(voiced?String.valueOf(s):"—");status.setText(voiced?"Voz detectada • estabilidade":"Cante perto do microfone");}});}}catch(Exception e){ui.post(()->{if(generation==token){stop();status.setText("Microfone indisponível: "+e.getMessage());}});}finally{if(ar!=null){try{ar.stop();}catch(Exception ignored){}ar.release();}if(recorder==ar)recorder=null;}}
 static double pitch(short[] b,int n,int sr){double best=0,prev=0,prev2=0;int lagBest=0;for(int lag=18;lag<=213;lag++){double xy=0,xx=0,yy=0;for(int i=0;i<n-213;i++){double x=b[i],y=b[i+lag];xy+=x*y;xx+=x*x;yy+=y*y;}double c=xy/Math.sqrt(xx*yy+1);if(prev>prev2&&prev>c&&prev>.85)return (double)sr/(lag-1);if(c>best){best=c;lagBest=lag;}prev2=prev;prev=c;}return best>.75?(double)sr/lagBest:0;}
 void stop(){running.set(false);generation++;AudioRecord ar=recorder;if(ar!=null)try{ar.stop();}catch(Exception ignored){}if(mic!=null)mic.setText("Iniciar teste vocal");if(status!=null)status.setText("Teste encerrado");if(meter!=null)meter.setProgress(0);}
 void reference(){stop();new Thread(()->{AudioTrack track=null;try{int sr=16000;short[] data=new short[sr];for(int i=0;i<data.length;i++)data[i]=(short)(3000*Math.sin(2*Math.PI*440*i/sr)*Math.min(1,Math.min(i,data.length-i)/400.0));track=new AudioTrack(AudioManager.STREAM_MUSIC,sr,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT,data.length*2,AudioTrack.MODE_STATIC);track.write(data,0,data.length);track.play();Thread.sleep(1100);}catch(Exception e){ui.post(()->status.setText("Áudio indisponível"));}finally{if(track!=null)track.release();}}).start();}
 @Override protected void onPause(){stop();super.onPause();}
}
