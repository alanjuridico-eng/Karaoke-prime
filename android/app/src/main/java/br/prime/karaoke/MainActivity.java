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
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 android.graphics.drawable.GradientDrawable bg(int color,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 LinearLayout root; android.webkit.WebView player;
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(0xff100c19);getWindow().setNavigationBarColor(0xff100c19);ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(20),dp(48),dp(20),dp(32));root.setBackgroundColor(0xff100c19);scroll.addView(root);setContentView(scroll);
 label(root,"KARAOKÊ PRIME",26);TextView sub=label(root,"Seu palco. Sua voz.",16);sub.setTextColor(0xffd1b5ff);
 LinearLayout hero=panel(root,0xff35204e);label(hero,"A estrela é você.",28);label(hero,"Encontre sua próxima música e solte a voz.",15);
 query=new EditText(this);query.setSingleLine(true);query.setHint("Música ou artista");query.setTextColor(Color.WHITE);query.setHintTextColor(0xffc6b8d6);query.setPadding(dp(14),dp(12),dp(14),dp(12));query.setBackground(bg(0xff241c32,14));root.addView(query,new LinearLayout.LayoutParams(-1,dp(56)));query.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);query.setOnEditorActionListener((v,a,e)->{if(a==android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH){search(query.getText().toString());return true;}return false;});
 button(root,"Buscar no YouTube",v->search(query.getText().toString()));
 button(root,"Reproduzir link do YouTube",v->playLink(query.getText().toString()));
 player=new android.webkit.WebView(this);player.getSettings().setJavaScriptEnabled(true);player.getSettings().setDomStorageEnabled(true);player.getSettings().setMediaPlaybackRequiresUserGesture(true);android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(player,true);player.setWebChromeClient(new android.webkit.WebChromeClient());player.getSettings().setAllowFileAccess(false);player.getSettings().setAllowContentAccess(false);player.setVisibility(View.GONE);root.addView(player,new LinearLayout.LayoutParams(-1,dp(260)));
 label(root,"Estilos populares",20);
 String[] genres={"Sertanejo","Pagode","MPB","Gospel","Forró","Rock nacional","Pop","Anos 80"};int[] colors={0xff70452d,0xff453477,0xff245b58,0xff354b79,0xff773c56,0xff623650,0xff713d80,0xff51435c};
 for(int i=0;i<genres.length;i+=2){LinearLayout row=new LinearLayout(this);row.setOrientation(0);root.addView(row);for(int k=i;k<i+2;k++){final String genre=genres[k];Button tile=makeButton(genre,colors[k],v->search(genre));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(64),1);lp.setMargins(dp(3),dp(4),dp(3),dp(4));row.addView(tile,lp);}}
 label(root,"Minhas buscas",20);LinearLayout history=panel(root,0xff241c32);String recent=getPreferences(0).getString("recent","");if(recent.isEmpty())label(history,"Suas últimas buscas aparecem aqui.",14);else for(String s:recent.split("\\n"))if(!s.isEmpty())button(history,s,v->search(s));button(history,"Limpar histórico",v->{getPreferences(0).edit().remove("recent").apply();history.removeAllViews();label(history,"Histórico limpo.",14);});
 label(root,"Pontuação vocal durante a música",20);LinearLayout studio=panel(root,0xff241c32);score=label(studio,"—",44);meter=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);meter.setMax(100);meter.setProgressTintList(android.content.res.ColorStateList.valueOf(0xffb78aff));studio.addView(meter);status=label(studio,"Toque para testar o microfone",16);
 mic=button(studio,"Iniciar pontuação",v->{if(running.get())stop();else requestMic();});button(studio,"Ouvir nota de referência (Lá)",v->reference());
 label(root,"Beta: nota de estabilidade, sem referência melódica. Use fones para reduzir interferência da música.",13);
 }
 LinearLayout panel(LinearLayout r,int color){LinearLayout p=new LinearLayout(this);p.setOrientation(1);p.setPadding(dp(16),dp(12),dp(16),dp(12));p.setBackground(bg(color,20));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(8),0,dp(12));r.addView(p,lp);return p;}
 TextView label(LinearLayout r,String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(size);if(size>=20)t.setTypeface(null,android.graphics.Typeface.BOLD);t.setPadding(0,dp(8),0,dp(8));r.addView(t);return t;}
 Button makeButton(String s,int color,View.OnClickListener l){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(Color.WHITE);b.setTextSize(16);b.setBackground(bg(color,14));b.setOnClickListener(l);return b;}
 Button button(LinearLayout r,String s,View.OnClickListener l){Button b=makeButton(s,0xff7049cf,l);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(52));lp.setMargins(0,dp(5),0,dp(5));r.addView(b,lp);return b;}
 void search(String q){if(q.trim().isEmpty()){query.setError("Digite uma música ou artista");return;}java.util.LinkedHashSet<String> recent=new java.util.LinkedHashSet<>();recent.add(q.trim().replace("\n"," "));for(String s:getPreferences(0).getString("recent","").split("\\n"))if(!s.isEmpty()&&recent.size()<5)recent.add(s);getPreferences(0).edit().putString("recent",android.text.TextUtils.join("\n",recent)).apply();stop();try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.youtube.com/results?search_query="+Uri.encode(q+" karaokê com letra"))));}catch(Exception e){status.setText("Nenhum navegador ou YouTube disponível.");}}
 void playLink(String raw){
 String id=null;try{Uri u=Uri.parse(raw.trim());String h=u.getHost();if("youtu.be".equals(h))id=u.getLastPathSegment();else if("www.youtube.com".equals(h)||"youtube.com".equals(h)||"m.youtube.com".equals(h))id=u.getQueryParameter("v");}catch(Exception ignored){}
 if(id==null||!id.matches("[A-Za-z0-9_-]{11}")){query.setError("Cole um link de vídeo do YouTube");return;}
 stop();player.setVisibility(View.VISIBLE);player.setWebViewClient(new android.webkit.WebViewClient(){@Override public boolean shouldOverrideUrlLoading(android.webkit.WebView v,android.webkit.WebResourceRequest r){return r.isForMainFrame();}});
 player.loadDataWithBaseURL("https://br.prime.karaoke/", "<html><meta name='viewport' content='width=device-width,initial-scale=1'><body style='margin:0;background:black'><iframe width='100%' height='240' src='https://www.youtube.com/embed/"+id+"?playsinline=1' referrerpolicy='strict-origin-when-cross-origin' allow='encrypted-media; fullscreen' allowfullscreen></iframe></body></html>","text/html","UTF-8",null);
 status.setText("Inicie o vídeo e toque em Iniciar pontuação.");
 }
 void requestMic(){if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},7);}else start();}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==7){if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)start();else status.setText("Permita o microfone nas configurações do Android.");}}
 void start(){if(!running.compareAndSet(false,true))return;final int token=++generation;mic.setText("Finalizar e ver nota");status.setText("Cante junto com a música");score.setText("—");new Thread(()->capture(token),"vocal").start();}
 void capture(int token){AudioRecord ar=null;try{int sr=16000;int min=AudioRecord.getMinBufferSize(sr,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);if(min<=0)throw new IllegalStateException("Entrada indisponível");ar=new AudioRecord(MediaRecorder.AudioSource.MIC,sr,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min,4096));if(ar.getState()!=AudioRecord.STATE_INITIALIZED)throw new IllegalStateException("Microfone não inicializado");recorder=ar;ar.startRecording();short[] b=new short[1024];double prev=0,total=0;int frames=0;while(running.get()&&generation==token){int n=ar.read(b,0,b.length);if(n<0)throw new IllegalStateException("Falha de leitura");if(n<512)continue;double energy=0;for(int i=0;i<n;i++)energy+=(double)b[i]*b[i];double rms=Math.sqrt(energy/n)/32768;double hz=rms>.012?pitch(b,n,sr):0;int level=(int)Math.min(100,rms*500);if(hz>0){double v=prev>0?Math.max(0,100-Math.abs(1200*Math.log(hz/prev)/Math.log(2))/4):70;prev=hz;total+=v;frames++;}final int s=frames==0?0:(int)Math.round(total/frames);final boolean voiced=hz>0;ui.post(()->{if(generation==token&&running.get()){meter.setProgress(level);score.setText(voiced?String.valueOf(s):"—");status.setText(voiced?"Voz detectada • estabilidade":"Cante perto do microfone");}});}}catch(Exception e){ui.post(()->{if(generation==token){stop();status.setText("Microfone indisponível: "+e.getMessage());}});}finally{if(ar!=null){try{ar.stop();}catch(Exception ignored){}ar.release();}if(recorder==ar)recorder=null;}}
 static double pitch(short[] b,int n,int sr){double best=0,prev=0,prev2=0;int lagBest=0;for(int lag=18;lag<=213;lag++){double xy=0,xx=0,yy=0;for(int i=0;i<n-213;i++){double x=b[i],y=b[i+lag];xy+=x*y;xx+=x*x;yy+=y*y;}double c=xy/Math.sqrt(xx*yy+1);if(prev>prev2&&prev>c&&prev>.85)return (double)sr/(lag-1);if(c>best){best=c;lagBest=lag;}prev2=prev;prev=c;}return best>.75?(double)sr/lagBest:0;}
 void stop(){running.set(false);generation++;AudioRecord ar=recorder;if(ar!=null)try{ar.stop();}catch(Exception ignored){}if(mic!=null)mic.setText("Iniciar teste vocal");if(status!=null)status.setText("Sessão encerrada • nota de estabilidade acima");if(meter!=null)meter.setProgress(0);}
 void reference(){stop();new Thread(()->{AudioTrack track=null;try{int sr=16000;short[] data=new short[sr];for(int i=0;i<data.length;i++)data[i]=(short)(3000*Math.sin(2*Math.PI*440*i/sr)*Math.min(1,Math.min(i,data.length-i)/400.0));track=new AudioTrack(AudioManager.STREAM_MUSIC,sr,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT,data.length*2,AudioTrack.MODE_STATIC);track.write(data,0,data.length);track.play();Thread.sleep(1100);}catch(Exception e){ui.post(()->status.setText("Áudio indisponível"));}finally{if(track!=null)track.release();}}).start();}
 @Override protected void onResume(){super.onResume();if(player!=null)player.onResume();}
 @Override protected void onDestroy(){if(player!=null){player.destroy();player=null;}super.onDestroy();}
 @Override protected void onPause(){stop();if(player!=null)player.onPause();super.onPause();}
}
