package br.com.marciano.galinha;
import android.app.Activity;import android.content.*;import android.graphics.*;import android.media.*;import android.net.Uri;import android.os.*;import android.speech.tts.TextToSpeech;import android.view.*;import android.widget.*;
import java.util.*;
// Pegue a Galinha - jogo acessível criado por Marciano dos Santos.
// Uma galinha doida por vez corre e cacareja em estéreo (esquerda, centro ou direita).
// Ouça o lado do cacarejo e aperte o botão Pegar daquele lado antes que ela fuja.
public class MainActivity extends Activity implements TextToSpeech.OnInitListener{
 TextToSpeech tts;Handler h=new Handler(Looper.getMainLooper());MediaPlayer efeito;
 SoundPool pool;int idCac1,idCac2,idCac3,idFuga,idPegar,idItem;int cacAtual=0;
 Random rnd=new Random();SharedPreferences prefs;Vibrator vibrador;
 boolean jogando=false,pausado=false,aguardando=false;
 int fase=1,pegas=0,meta=5,vidas=3,pontos=0,lado=1; // lado: 0 esquerda, 1 centro, 2 direita
 long tempoRestante=6000,fugaEm=1800,cacarejoEm=1000,anim=0;
 String[] nomeLado={"à esquerda","no centro","à direita"};
 TextView info,status;GalinhaView desenho;Button botaoPausa;
 public void onCreate(Bundle b){super.onCreate(b);
  prefs=getSharedPreferences("galinha",MODE_PRIVATE);
  vibrador=(Vibrator)getSystemService(VIBRATOR_SERVICE);
  pool=new SoundPool.Builder().setMaxStreams(6).setAudioAttributes(new AudioAttributes.Builder()
   .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
  idCac1=pool.load(this,R.raw.cacarejo1,1);idCac2=pool.load(this,R.raw.cacarejo2,1);
  idCac3=pool.load(this,R.raw.cacarejo3,1);idFuga=pool.load(this,R.raw.fuga,1);
  idPegar=pool.load(this,R.raw.pegar,1);idItem=pool.load(this,R.raw.item,1);
  tts=new TextToSpeech(this,this);menu();}
 public void onInit(int s){if(s==TextToSpeech.SUCCESS){tts.setLanguage(new Locale("pt","BR"));tts.setSpeechRate(1.15f);
  falar("Bem-vindo ao Pegue a Galinha! Ouça o cacarejo em estéreo e pegue a galinha do lado certo. Você está na fase "+faseSalva()+" de 10.");}}
 int faseSalva(){return Math.max(1,Math.min(10,prefs.getInt("desbloqueada",1)));}
 int recorde(){return prefs.getInt("recorde",0);}
 void falar(String t){if(tts!=null)tts.speak(t,TextToSpeech.QUEUE_FLUSH,null,"m");}
 void falarDepois(String t){if(tts!=null)tts.speak(t,TextToSpeech.QUEUE_ADD,null,"m");}
 void vibrar(long ms){try{if(vibrador!=null)vibrador.vibrate(VibrationEffect.createOneShot(ms,VibrationEffect.DEFAULT_AMPLITUDE));}catch(Exception e){}}
 // parâmetros de cada fase: meta de galinhas, tempo por tentativa e ritmo da fuga
 int metaDaFase(int f){return 4+f;}                              // 5 a 14 galinhas
 long tempoDaFase(int f){return Math.max(2400,6000-(f-1)*400);}  // 6,0 s até 2,4 s
 long fugaDaFase(int f){return Math.max(650,1900-(f-1)*140);}    // muda de lado a cada 1,9 s até 0,65 s
 String segundos(long ms){return String.format(Locale.US,"%.1f",ms/1000.0).replace(".",",");}
 String descricaoFase(int f){return "Fase "+f+": pegar "+metaDaFase(f)+" galinhas, "+segundos(tempoDaFase(f))+" segundos por tentativa"
  +(f>=8?", galinha bem rápida":f>=5?", galinha rápida":f>=3?", galinha esperta":"")+".";}
 LinearLayout tela(String titulo){ScrollView sv=new ScrollView(this);LinearLayout l=new LinearLayout(this);
  l.setOrientation(LinearLayout.VERTICAL);l.setPadding(30,30,30,30);l.setBackgroundColor(Color.rgb(24,40,16));
  TextView t=new TextView(this);t.setText(titulo);t.setTextSize(34);t.setTextColor(Color.YELLOW);
  t.setGravity(Gravity.CENTER);t.setContentDescription(titulo);l.addView(t);
  info=new TextView(this);info.setTextSize(22);info.setTextColor(Color.WHITE);info.setGravity(Gravity.CENTER);
  info.setPadding(0,20,0,20);l.addView(info);
  sv.addView(l);setContentView(sv);return l;}
 Button botao(LinearLayout l,String texto,View.OnClickListener c){Button b=new Button(this);b.setText(texto);
  b.setTextSize(26);b.setMinHeight(140);b.setContentDescription(texto);b.setOnClickListener(c);
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,12,0,12);b.setLayoutParams(p);l.addView(b);return b;}
 void menu(){pararJogo();LinearLayout l=tela("Pegue a Galinha");
  desenho=new GalinhaView(this);desenho.setContentDescription("Desenho grande de uma galinha branca no quintal.");
  float dens=getResources().getDisplayMetrics().density;
  l.addView(desenho,new LinearLayout.LayoutParams(-1,(int)(260*dens)));
  info.setText("Uma galinha doida corre e cacareja à esquerda, no centro ou à direita. Ouça o lado e pegue!\n"
   +"Você está na fase "+faseSalva()+" de 10. Recorde de pontos: "+recorde()+".");
  botao(l,"Jogar, fase "+faseSalva(),v->iniciarFase(faseSalva()));
  botao(l,"Fases",v->fases());
  botao(l,"Como jogar",v->comoJogar());
  botao(l,"Sobre o criador",v->sobre());}
 void fases(){pararJogo();LinearLayout l=tela("Fases");int liberada=faseSalva();
  info.setText("São 10 fases. Cada fase a galinha fica mais rápida e a meta de galinhas aumenta.");
  falar("Fases. Você liberou até a fase "+liberada+" de 10.");
  for(int f=1;f<=10;f++){final int ff=f;
   Button b=botao(l,descricaoFase(f)+(f>liberada?" Bloqueada.":""),v->iniciarFase(ff));
   if(f>liberada)b.setEnabled(false);}
  botao(l,"Voltar ao menu",v->menu());}
 void comoJogar(){pararJogo();LinearLayout l=tela("Como jogar");
  String texto="Pegue a Galinha. Use fones de ouvido para ouvir melhor. Uma galinha doida aparece correndo e cacarejando "
   +"à esquerda, no centro ou à direita, e o cacarejo sai daquele lado do som. Aperte o botão Pegar à esquerda, Pegar no centro "
   +"ou Pegar à direita, conforme o lado que você ouviu. Cuidado: a galinha foge e muda de lado sozinha, cacarejando do novo lado. "
   +"Cada tentativa tem tempo: se o tempo acabar, ela foge de vez e você perde uma vida. Errar o lado também perde uma vida. "
   +"Você tem 3 vidas em cada fase. Pegar vale 100 pontos, mais bônus pelo tempo que sobrou. "
   +"São 10 fases: a meta de galinhas aumenta, o tempo por tentativa diminui e a galinha muda de lado cada vez mais rápido. "
   +"Complete a meta para passar de fase. Boa caçada!";
  info.setText(texto);falar(texto);
  botao(l,"Jogar, fase "+faseSalva(),v->iniciarFase(faseSalva()));
  botao(l,"Voltar ao menu",v->menu());}
 void sobre(){pararJogo();LinearLayout l=tela("Sobre o criador");
  info.setText("Pegue a Galinha, criado por Marciano dos Santos, natural de Maceió, Alagoas. Professor, pessoa com deficiência visual, "
   +"pai de Evelyn, Lucas e Eloá. Formado em Análise de Sistemas e em Serviço Social, pós-graduado em Docência da Educação "
   +"e especialista em acessibilidade.");
  falar(info.getText().toString());
  botao(l,"Falar com Marciano no WhatsApp, (82) 99655-0478",
   v->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/5582996550478"))));
  botao(l,"Voltar",v->menu());}
 void iniciarFase(int f){pararJogo();fase=f;meta=metaDaFase(f);pegas=0;vidas=3;pontos=0;pausado=false;
  LinearLayout l=tela("Fase "+f+" de 10");
  desenho=new GalinhaView(this);desenho.setContentDescription("Desenho grande da galinha correndo no quintal, entre esquerda, centro e direita.");
  float dens=getResources().getDisplayMetrics().density;
  l.addView(desenho,new LinearLayout.LayoutParams(-1,(int)(300*dens)));
  status=new TextView(this);status.setTextSize(28);status.setTextColor(Color.YELLOW);status.setGravity(Gravity.CENTER);
  status.setPadding(0,10,0,10);l.addView(status);
  LinearLayout linha=new LinearLayout(this);linha.setOrientation(LinearLayout.HORIZONTAL);
  String[] rotulos={"Pegar\nà esquerda","Pegar\nno centro","Pegar\nà direita"};
  int[] cores={Color.rgb(20,90,200),Color.rgb(0,140,60),Color.rgb(200,90,0)};
  for(int i=0;i<3;i++){final int ladoBotao=i;Button b=new Button(this);b.setText(rotulos[i]);b.setTextSize(24);
   b.setTypeface(Typeface.DEFAULT_BOLD);b.setTextColor(Color.WHITE);b.setBackgroundColor(cores[i]);
   b.setMinHeight((int)(200*dens));b.setContentDescription("Pegar "+nomeLado[i]);
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(6,12,6,12);b.setLayoutParams(p);
   b.setOnClickListener(v->tentarPegar(ladoBotao));linha.addView(b);}
  l.addView(linha);
  botaoPausa=botao(l,"Pausar",v->pausarOuContinuar());
  botao(l,"Ouvir placar",v->falar(placarTexto()));
  botao(l,"Sair para o menu",v->menu());
  info.setText(descricaoFase(f)+" Você tem 3 vidas. Ouça o cacarejo e aperte o botão do lado certo!");
  atualizarStatus();
  falar("Fase "+f+" de 10. Pegue "+meta+" galinhas. Você tem 3 vidas e "+segundos(tempoDaFase(f))+" segundos por tentativa. Prepare-se!");
  jogando=true;aguardando=true;
  h.postDelayed(this::novaGalinha,2200);
  h.postDelayed(this::tique,100);}
 String placarTexto(){return "Fase "+fase+" de 10. Galinhas pegas: "+pegas+" de "+meta+". Vidas: "+vidas+". Pontos: "+pontos+".";}
 void atualizarStatus(){if(status!=null){status.setText("Pegas: "+pegas+"/"+meta+"   Vidas: "+vidas+"   Pontos: "+pontos);
  status.setContentDescription(placarTexto());}}
 void novaGalinha(){if(!jogando)return;if(pausado){h.postDelayed(this::novaGalinha,500);return;}aguardando=false;
  lado=rnd.nextInt(3);tempoRestante=tempoDaFase(fase);
  fugaEm=(long)(fugaDaFase(fase)*(0.8+rnd.nextDouble()*0.4));
  cacarejoEm=Math.max(600,1150-fase*55);
  vibrar(60);cacarejar();atualizarStatus();
  if(desenho!=null)desenho.invalidate();}
 void cacarejar(){int[] ids={idCac1,idCac2,idCac3};int id=ids[cacAtual%3];cacAtual++;
  tocarPan(id,lado,1.0f+fase*0.02f);}
 void tocarPan(int id,int ladoSom,float taxa){if(pool==null||id==0)return;
  float esq=ladoSom==0?1.0f:(ladoSom==1?0.85f:0.12f);
  float dir=ladoSom==2?1.0f:(ladoSom==1?0.85f:0.12f);
  pool.play(id,esq,dir,1,0,taxa);}
 void tique(){if(!jogando)return;
  if(!pausado&&!aguardando){anim+=100;
   tempoRestante-=100;fugaEm-=100;cacarejoEm-=100;
   if(tempoRestante<=0){tempoAcabou();}
   else{
    if(fugaEm<=0){ // a galinha foge e muda de lado sozinha
     int novo;do{novo=rnd.nextInt(3);}while(novo==lado);lado=novo;
     fugaEm=(long)(fugaDaFase(fase)*(0.8+rnd.nextDouble()*0.4));
     cacarejoEm=Math.max(600,1150-fase*55);
     tocarPan(idFuga,lado,1.05f+fase*0.02f);}
    else if(cacarejoEm<=0){cacarejoEm=Math.max(600,1150-fase*55);cacarejar();}
    if(desenho!=null)desenho.invalidate();}}
  h.postDelayed(this::tique,100);}
 void tentarPegar(int ladoBotao){if(!jogando||pausado||aguardando)return;
  if(ladoBotao==lado){aguardando=true;pegas++;
   int bonus=(int)(tempoRestante/100);pontos+=100+bonus;
   tocarPan(idPegar,1,1.0f);h.postDelayed(()->tocarPan(idItem,1,1.0f),350);
   vibrar(180);atualizarStatus();
   if(pegas>=meta){faseCompleta();return;}
   falar("Pegou! "+pegas+" de "+meta+". Pontos: "+pontos+".");
   h.postDelayed(this::novaGalinha,1300);}
  else{aguardando=true;vidas--;
   tocarPan(idFuga,lado,1.15f);vibrar(300);atualizarStatus();
   if(vidas<=0){fimDeJogo("Errou o lado! Ela estava "+nomeLado[lado]+".");return;}
   falar("Errou! Ela estava "+nomeLado[lado]+" e fugiu. Vidas restantes: "+vidas+".");
   h.postDelayed(this::novaGalinha,1600);}}
 void tempoAcabou(){aguardando=true;vidas--;
  tocarPan(idFuga,lado,1.1f);vibrar(300);atualizarStatus();
  if(vidas<=0){fimDeJogo("O tempo acabou e a galinha fugiu!");return;}
  falar("Ela fugiu! O tempo acabou. Vidas restantes: "+vidas+".");
  h.postDelayed(this::novaGalinha,1600);}
 void salvarRecorde(){if(pontos>recorde())prefs.edit().putInt("recorde",pontos).apply();}
 void faseCompleta(){jogando=false;h.removeCallbacksAndMessages(null);
  int bonusFase=250*fase;pontos+=bonusFase;salvarRecorde();
  if(fase<10&&faseSalva()<=fase)prefs.edit().putInt("desbloqueada",fase+1).apply();
  boolean campeao=fase==10;
  tocarLongo(campeao?R.raw.vitoria:R.raw.aplausos,1f);
  LinearLayout l=tela(campeao?"Você é o campeão!":"Fase "+fase+" completa!");
  String texto=(campeao?"Parabéns! Você pegou todas as galinhas da fase 10 e venceu o jogo! A plateia aplaude de pé!"
   :"Muito bem! Você pegou "+meta+" galinhas e completou a fase "+fase+"! Aplausos para você!")
   +" Bônus da fase: "+bonusFase+" pontos. Pontos: "+pontos+". Vidas restantes: "+vidas+". Recorde: "+recorde()+".";
  info.setText(texto);falar(texto);
  if(!campeao)botao(l,"Próxima fase, fase "+(fase+1),v->iniciarFase(fase+1));
  botao(l,"Jogar a fase "+fase+" de novo",v->iniciarFase(fase));
  botao(l,"Voltar ao menu",v->menu());}
 void fimDeJogo(String motivo){jogando=false;h.removeCallbacksAndMessages(null);salvarRecorde();
  tocarLongo(R.raw.derrota,1f);
  LinearLayout l=tela("Fim de jogo");
  String texto=motivo+" Acabaram as vidas na fase "+fase+". Você pegou "+pegas+" de "+meta+" galinhas. Pontos: "+pontos+". Recorde: "+recorde()+". Não desista, tente de novo!";
  info.setText(texto);falar(texto);
  botao(l,"Tentar a fase "+fase+" de novo",v->iniciarFase(fase));
  botao(l,"Voltar ao menu",v->menu());}
 void pausarOuContinuar(){if(!jogando)return;pausado=!pausado;
  if(botaoPausa!=null){botaoPausa.setText(pausado?"Continuar":"Pausar");botaoPausa.setContentDescription(pausado?"Continuar":"Pausar");}
  falar(pausado?"Pausado.":"Continuando! Ouça o cacarejo!");}
 void tocarLongo(int id,float vol){try{if(efeito!=null)efeito.release();efeito=MediaPlayer.create(this,id);
  if(efeito!=null){efeito.setVolume(vol,vol);efeito.start();}}catch(Exception e){}}
 void pararJogo(){jogando=false;pausado=false;aguardando=false;h.removeCallbacksAndMessages(null);
  try{if(efeito!=null){efeito.release();efeito=null;}}catch(Exception e){}}
 protected void onPause(){super.onPause();if(jogando&&!pausado)pausarOuContinuar();}
 protected void onDestroy(){pararJogo();if(pool!=null)pool.release();if(tts!=null)tts.shutdown();super.onDestroy();}
 class GalinhaView extends View{
  Paint tinta=new Paint(Paint.ANTI_ALIAS_FLAG);
  GalinhaView(Context c){super(c);setFocusable(true);}
  protected void onDraw(Canvas cv){super.onDraw(cv);int w=getWidth(),ht=getHeight();if(w==0||ht==0)return;
   float d=getResources().getDisplayMetrics().density;
   tinta.setStyle(Paint.Style.FILL);
   tinta.setColor(Color.rgb(120,200,240));cv.drawRect(0,0,w,ht*0.55f,tinta);        // céu
   tinta.setColor(Color.rgb(70,160,60));cv.drawRect(0,ht*0.55f,w,ht,tinta);          // grama
   tinta.setColor(Color.YELLOW);cv.drawCircle(w-52*d,48*d,30*d,tinta);               // sol
   // cercas e faixas dos três lados
   tinta.setColor(Color.rgb(150,100,50));
   for(float x=8*d;x<w;x+=34*d)cv.drawRect(x,ht*0.48f,x+10*d,ht*0.66f,tinta);
   cv.drawRect(0,ht*0.52f,w,ht*0.52f+7*d,tinta);
   tinta.setColor(Color.WHITE);tinta.setTextSize(20*d);tinta.setTypeface(Typeface.DEFAULT_BOLD);tinta.setTextAlign(Paint.Align.CENTER);
   cv.drawText("ESQUERDA",w/6f,30*d,tinta);cv.drawText("CENTRO",w/2f,30*d,tinta);cv.drawText("DIREITA",w*5f/6f,30*d,tinta);
   tinta.setColor(Color.argb(70,255,255,255));
   cv.drawRect(lado*w/3f,ht*0.55f,(lado+1)*w/3f,ht,tinta);                          // faixa do lado da galinha
   float cx=(lado+0.5f)*w/3f;
   float pulo=jogando&&!aguardando?(float)Math.abs(Math.sin(anim/130.0))*14*d:0;
   float cy=ht*0.74f-pulo;float s=Math.min(w/3f,ht)*0.42f;                            // tamanho grande
   // rabo
   tinta.setColor(Color.rgb(240,240,240));tinta.setStrokeWidth(9*d);tinta.setStyle(Paint.Style.STROKE);
   for(int i=-1;i<=1;i++)cv.drawLine(cx-s*0.75f,cy-s*0.25f,cx-s*1.25f,cy-s*(0.75f+i*0.22f),tinta);
   tinta.setStyle(Paint.Style.FILL);
   // pernas correndo
   tinta.setColor(Color.rgb(240,140,0));tinta.setStrokeWidth(7*d);tinta.setStyle(Paint.Style.STROKE);
   float passo=jogando&&!aguardando?(float)Math.sin(anim/110.0)*s*0.35f:0;
   cv.drawLine(cx-s*0.2f,cy+s*0.55f,cx-s*0.2f+passo,cy+s*1.05f,tinta);
   cv.drawLine(cx+s*0.25f,cy+s*0.55f,cx+s*0.25f-passo,cy+s*1.05f,tinta);
   tinta.setStyle(Paint.Style.FILL);
   // corpo e asa
   tinta.setColor(Color.WHITE);cv.drawOval(new RectF(cx-s,cy-s*0.65f,cx+s,cy+s*0.65f),tinta);
   tinta.setColor(Color.rgb(225,225,225));cv.drawOval(new RectF(cx-s*0.55f,cy-s*0.35f,cx+s*0.35f,cy+s*0.4f),tinta);
   // cabeça, crista, bico e olho
   float hx=cx+s*0.85f,hy=cy-s*0.85f;
   tinta.setColor(Color.WHITE);cv.drawCircle(hx,hy,s*0.42f,tinta);
   tinta.setColor(Color.RED);
   cv.drawCircle(hx-s*0.22f,hy-s*0.42f,s*0.18f,tinta);
   cv.drawCircle(hx+s*0.05f,hy-s*0.5f,s*0.2f,tinta);
   cv.drawCircle(hx+s*0.3f,hy-s*0.4f,s*0.16f,tinta);
   cv.drawCircle(hx+s*0.18f,hy+s*0.42f,s*0.15f,tinta);                              // papo
   tinta.setColor(Color.rgb(240,140,0));
   Path bico=new Path();bico.moveTo(hx+s*0.38f,hy-s*0.12f);bico.lineTo(hx+s*0.85f,hy+s*0.05f);bico.lineTo(hx+s*0.36f,hy+s*0.22f);bico.close();
   cv.drawPath(bico,tinta);
   tinta.setColor(Color.BLACK);cv.drawCircle(hx+s*0.12f,hy-s*0.1f,s*0.09f,tinta);
  }}
}
