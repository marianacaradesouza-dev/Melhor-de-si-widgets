package br.ms.melhordesi.widgets;

import android.app.Activity;
import android.app.Instrumentation;
import android.appwidget.*;
import android.content.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;

public class Teste extends Instrumentation {
    final StringBuilder out = new StringBuilder();
    volatile String modo = "ok";
    volatile int posts = 0;
    volatile double aguaLa = 0;
    final List<String> ops = Collections.synchronizedList(new ArrayList<>());

    @Override public void onCreate(Bundle b) { super.onCreate(b); start(); }

    void log(String s) { out.append(s).append('\n'); Bundle b = new Bundle(); b.putString("stream", s + "\n"); sendStatus(0, b); }
    interface Passo { void run() throws Throwable; }
    void passo(String nome, Passo p) { try { p.run(); } catch (Throwable t) { log("FALHOU " + nome + ": " + t); } }
    void dorme(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { } }

    static String textos(View v) {
        if (v.getVisibility() != View.VISIBLE) return "";
        if (v instanceof TextView) return ((TextView) v).getText() + " | ";
        StringBuilder s = new StringBuilder();
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) s.append(textos(((ViewGroup) v).getChildAt(i)));
        return s.toString();
    }

    void desenhar(Context c, String fase) {
        for (Object[] t : Render.TIPOS) passo(fase + " " + t[0], () -> {
            final String[] r = {null}; final Throwable[] er = {null};
            runOnMainSync(() -> { try { r[0] = textos(Render.montar(c, (String) t[0]).apply(c, new FrameLayout(c))); } catch (Throwable e) { er[0] = e; } });
            if (er[0] != null) throw er[0];
            log(fase + " " + t[0] + ": " + r[0].replace('\n', ' '));
        });
    }

    @Override public void onStart() {
        Context c = getTargetContext();
        passo("servidor", this::servidor);
        passo("abrir tela", () -> {
            Activity a = startActivitySync(new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            dorme(1500); log("tela abriu"); runOnMainSync(a::finish);
        });
        desenhar(c, "sem-conexao");
        passo("sincronizar", () -> {
            Dados.salvarConexao(c, "http://127.0.0.1:8765/exec", "teste");
            log("sincronizou=" + Sync.rodar(c) + " erro=" + Dados.erro(c));
        });
        desenhar(c, "com-dados");

        passo("widgets na tela", () -> {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            AppWidgetHost host = new AppWidgetHost(c, 7);
            runOnMainSync(host::startListening);
            List<AppWidgetHostView> vs = new ArrayList<>();
            for (Object[] t : Render.TIPOS) {
                int id = host.allocateAppWidgetId();
                boolean ok = m.bindAppWidgetIdIfAllowed(id, new ComponentName(c, (Class<?>) t[1]));
                log("colocar " + t[0] + "=" + ok);
                if (ok) runOnMainSync(() -> vs.add(host.createView(c, id, m.getAppWidgetInfo(id))));
            }
            dorme(6000);
            runOnMainSync(() -> { for (View v : vs) log("na-tela: " + textos(v).replace('\n', ' ')); });
            log("app vivo depois dos widgets");
            int antes = ops.size();
            runOnMainSync(() -> { for (View v : vs) { View h = v.findViewById(R.id.h0); if (h != null) { log("toque no habito=" + h.performClick()); break; } } });
            dorme(8000);
            log("marcacoes recebidas=" + (ops.size() - antes) + " " + ops + " fila=" + Dados.fila(c).length());
            aguaLa = 1.0;
            int a2 = ops.size();
            runOnMainSync(() -> { for (View v : vs) { View b = v.findViewById(R.id.copo); if (b != null) log("toque no copo=" + b.performClick()); } });
            dorme(9000);
            runOnMainSync(() -> { for (View v : vs) { View b = v.findViewById(R.id.itens); if (b != null) log("toque no check do projeto=" + v.findViewById(R.id.ck).performClick()); } });
            dorme(9000);
            log("agua/projeto enviados: " + ops.subList(a2, ops.size()) + " fila=" + Dados.fila(c).length());
        });

        passo("de 3 em 3", () -> {
            android.app.job.JobScheduler js = c.getSystemService(android.app.job.JobScheduler.class);
            js.cancelAll();
            Sync.tique(c);
            log("alarme exato liberado=" + (android.os.Build.VERSION.SDK_INT < 31 || c.getSystemService(android.app.AlarmManager.class).canScheduleExactAlarms()));
            int antes = posts;
            dorme(100000);
            js.cancelAll();
            log("buscas em 100s=" + (posts - antes));
            dorme(95000);
            log("buscas em 195s=" + (posts - antes));
        });

        passo("meta", () -> {
            float d = c.getResources().getDisplayMetrics().density;
            int w = (int) (360 * d), h = (int) (170 * d);
            JSONObject root = Dados.cache(c);
            JSONObject dd = root.getJSONObject("dados");
            JSONObject p = dd.getJSONArray("Projetos").getJSONObject(0);
            p.put("modelo", "branco").put("cor", "#3A86FF").put("nome", "Meta teste").put("status", "ativo");
            dd.put("Projetos_Itens", new JSONArray().put(new JSONObject().put("projeto_id", "p1").put("titulo", "A").put("tipo", "meta").put("feito", true))
                    .put(new JSONObject().put("projeto_id", "p1").put("titulo", "B").put("tipo", "meta")).put(new JSONObject().put("projeto_id", "p1").put("titulo", "C").put("tipo", "meta")));
            for (String tema : new String[]{"", "viagem"}) {
                dd.getJSONArray("Config").put(new JSONObject().put("chave", "fundo|p1").put("valor", tema));
                android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
                runOnMainSync(() -> {
                    View v = Render.montar(c, "projeto").apply(c, new FrameLayout(c));
                    v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
                    v.layout(0, 0, w, h); v.draw(new android.graphics.Canvas(bm));
                });
                try (FileOutputStream o = new FileOutputStream(new File(c.getFilesDir(), "img_meta" + tema + ".png"))) { bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o); }
                for (int i = dd.getJSONArray("Config").length() - 1; i >= 0; i--) if (dd.getJSONArray("Config").getJSONObject(i).optString("chave").startsWith("fundo|")) dd.getJSONArray("Config").remove(i);
            }
            log("meta ok");
        });

        passo("fotos", () -> {
            float d = c.getResources().getDisplayMetrics().density;
            String[][] f = {{"conta","170","170"},{"agua","170","170"},{"agua","150","150"},{"projeto","360","170"}};
            for (String[] x : f) {
                int w = (int) (Integer.parseInt(x[1]) * d), h = (int) (Integer.parseInt(x[2]) * d);
                android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
                runOnMainSync(() -> {
                    View v = Render.montar(c, x[0]).apply(c, new FrameLayout(c));
                    v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
                    v.layout(0, 0, w, h); v.draw(new android.graphics.Canvas(bm));
                });
                try (FileOutputStream o = new FileOutputStream(new File(c.getFilesDir(), "img_" + x[0] + x[1] + ".png"))) { bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o); }
            }
            log("fotos ok");
        });

        passo("sonho", () -> {
            float d = c.getResources().getDisplayMetrics().density;
            int w = (int) (360 * d), h = (int) (170 * d);
            for (String tema : new String[]{"", "viagem", "dinheiro", "namorada", "casamento", "carro", "casa", "estudo"}) {
                JSONObject root = Dados.cache(c);
                JSONArray cfg = root.getJSONObject("dados").getJSONArray("Config");
                for (int i = cfg.length() - 1; i >= 0; i--) if (cfg.getJSONObject(i).optString("chave").startsWith("fundo|")) cfg.remove(i);
                cfg.put(new JSONObject().put("chave", "fundo|x1").put("valor", tema));
                JSONObject cx = root.getJSONObject("dados").getJSONArray("Fin_Caixinhas").getJSONObject(0);
                cx.put("cor", "#FFB703").put("guardado", 600).put("meta_valor", 2000).put("nome", "Teste");
                android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
                runOnMainSync(() -> {
                    View v = Render.montar(c, "sonho").apply(c, new FrameLayout(c));
                    v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
                    v.layout(0, 0, w, h); v.draw(new android.graphics.Canvas(bm));
                });
                try (FileOutputStream o = new FileOutputStream(new File(c.getFilesDir(), "img_sonho" + tema + ".png"))) { bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o); }
            }
            log("fundos ok");
            Render.atualizarTodos(c);
            log("todos redesenhados");
        });
        passo("atualizar sozinho", () -> {
            android.app.job.JobScheduler js = c.getSystemService(android.app.job.JobScheduler.class);
            for (android.app.job.JobInfo j : js.getAllPendingJobs()) if (j.getId() >= 11) js.cancel(j.getId());
            c.startActivity(new Intent(c, Abrir.class).setData(android.net.Uri.parse("semapp://x")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            dorme(3000);
            StringBuilder s = new StringBuilder();
            for (android.app.job.JobInfo j : js.getAllPendingJobs()) s.append(j.getId()).append(j.isPeriodic() ? "(cada " + j.getIntervalMillis() / 60000 + " min) " : "(em " + j.getMinLatencyMillis() / 60000 + " min) ");
            log("buscas marcadas: " + s);
        });

        passo("chave errada", () -> {
            modo = "chave";
            new File(c.getFilesDir(), "dados.json").delete();
            int antes = posts;
            Sync.agora(c);
            dorme(20000);
            log("chave errada: pedidos em 20s=" + (posts - antes) + " erro=" + Dados.erro(c));
        });
        desenhar(c, "chave-errada");

        Bundle b = new Bundle(); b.putString("stream", "FIM\n"); finish(Activity.RESULT_OK, b);
    }

    void servidor() throws Exception {
        ServerSocket ss = new ServerSocket(8765, 50, InetAddress.getByName("127.0.0.1"));
        Thread t = new Thread(() -> {
            while (true) try (Socket s = ss.accept()) {
                InputStream in = s.getInputStream();
                String req = linha(in); int n = 0;
                for (String h = linha(in); !h.isEmpty(); h = linha(in)) if (h.toLowerCase().startsWith("content-length:")) n = Integer.parseInt(h.substring(15).trim());
                byte[] corpo = new byte[n]; new DataInputStream(in).readFully(corpo);
                OutputStream o = s.getOutputStream();
                if (req.startsWith("POST")) {
                    posts++;
                    JSONArray a = new JSONObject(new String(corpo, "UTF-8")).optJSONArray("ops");
                    for (int i = 0; a != null && i < a.length(); i++) ops.add(a.getJSONObject(i).toString());
                    o.write("HTTP/1.1 302 Found\r\nLocation: /eco\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".getBytes());
                } else {
                    byte[] r = (modo.equals("ok") ? dados().replace("\"Refeicoes_Registro\":[", "\"Refeicoes_Registro\":[" + (aguaLa > 0 ? "{\"data\":\"" + Dados.hoje() + "\",\"refeicao_id\":\"agua\",\"quantidade_l\":" + aguaLa + "}" : "")) : "{\"ok\":false,\"erro\":\"chave\"}").getBytes("UTF-8");
                    o.write(("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: " + r.length + "\r\nConnection: close\r\n\r\n").getBytes());
                    o.write(r);
                }
                o.flush();
            } catch (Exception e) { log("servidor: " + e); }
        });
        t.setDaemon(true); t.start();
    }

    static String linha(InputStream in) throws IOException {
        StringBuilder s = new StringBuilder();
        for (int ch = in.read(); ch >= 0 && ch != '\n'; ch = in.read()) if (ch != '\r') s.append((char) ch);
        return s.toString();
    }

    static String dados() {
        String hoje = Dados.hoje(), dow = Dados.dow(hoje);
        return ("{'ok':true,'agenda':[],'dados':{"
            + "'Habitos':[{'id':'h1','nome':'Agua','emoji':'💧','ativo':true,'ordem':1},{'id':'h2','nome':'Ler','ativo':'','ordem':2}],"
             + "'Habitos_Registro':[],'Refeicoes_Registro':[],"
            + "'Refeicoes_Plano':[{'id':'a','ativo':true},{'id':'b','ativo':true}],"
            + "'Fin_Recorrentes':[{'id':'r1','descricao':'Internet','valor':99.9,'ativo':true,'inicio':'" + Dados.somaDias(hoje, 3) + "'}],"
            + "'Projetos':[{'id':'p1','nome':'Modo Caveira','emoji':'💀','modelo':'desafio'}],"
            + "'Projetos_Itens':[{'projeto_id':'p1','titulo':'J','tipo':'meta'}],'Projetos_Checks':[],"
            + "'Frases':[{'id':'f1','texto':'Frase de teste','autor':'Alguem','tema':'disciplina','ativa':true}],"
            + "'Config':[{'chave':'contagens','valor':'[{\\'id\\':\\'c1\\',\\'nome\\':\\'Evento\\',\\'data\\':\\'2027-01-10\\',\\'criado\\':\\'2026-12-01\\'}]'}],"
            + "'Fin_Lancamentos':[{'data':'" + hoje + "','tipo':'saida','valor':12.5,'categoria':'Mercado'}],"
            + "'Fin_Caixinhas':[{'id':'x1','nome':'Viagem','meta_valor':1000,'guardado':100}],"
            + "'Treinos':[{'id':'t1','nome':'Perna','dia_semana':'" + dow + "','duracao_min':40}]"
            + "}}").replace("\\'", "\u0001").replace('\'', '"').replace("\u0001", "\\\"");
    }
}
