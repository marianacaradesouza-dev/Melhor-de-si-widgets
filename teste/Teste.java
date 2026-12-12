package br.ms.melhordesi.widgets;

import android.app.Activity;
import android.app.Instrumentation;
import android.graphics.*;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.FrameLayout;
import org.json.*;
import java.io.*;
import java.net.*;

public class Teste extends Instrumentation {
    @Override public void onCreate(Bundle b) { super.onCreate(b); start(); }
    final StringBuilder out = new StringBuilder();

    static String imagem() {
        Bitmap b = Bitmap.createBitmap(600, 700, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        cv.drawColor(0xFF2A62A8);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFFE0BE96); cv.drawOval(new RectF(180, 80, 420, 390), p);
        p.setColor(0xFF70463A); cv.drawRoundRect(new RectF(90, 400, 510, 800), 120, 120, p);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        b.compress(Bitmap.CompressFormat.JPEG, 90, o);
        return "data:image/jpeg;base64," + Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP);
    }

    void servidor() throws Exception {
        ServerSocket ss = new ServerSocket(8765, 50, InetAddress.getByName("127.0.0.1"));
        byte[] r = new JSONObject().put("ok", true).put("data", imagem()).toString().getBytes("UTF-8");
        Thread t = new Thread(() -> {
            while (true) try (Socket s = ss.accept()) {
                BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
                for (String h = in.readLine(); h != null && !h.isEmpty(); h = in.readLine()) { }
                OutputStream o = s.getOutputStream();
                o.write(("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: " + r.length + "\r\nConnection: close\r\n\r\n").getBytes());
                o.write(r); o.flush();
            } catch (Exception e) { }
        });
        t.setDaemon(true); t.start();
    }

    @Override public void onStart() {
        android.content.Context c = getTargetContext();
        try {
            servidor();
            Dados.salvarConexao(c, "http://127.0.0.1:8765/exec", "teste");
            JSONObject dados = new JSONObject()
                .put("Frases", new JSONArray().put(new JSONObject().put("id", "f1").put("ativa", true).put("tema", "disciplina")
                    .put("texto", "Comece já a viver, e conte cada dia como uma vida à parte.").put("autor", "Sêneca · Cartas a Lucílio, 101")))
                .put("Config", new JSONArray().put(new JSONObject().put("chave", "cor_principal").put("valor", "#3A86FF"))
                    .put(new JSONObject().put("chave", "fundo|x1").put("valor", "foto")))
                .put("Perfil", new JSONArray().put(new JSONObject().put("campo", "autor_foto|Sêneca").put("valor", "drive:abc"))
                    .put(new JSONObject().put("campo", "fundo_foto|x1").put("valor", "drive:def")))
                .put("Fin_Caixinhas", new JSONArray().put(new JSONObject().put("id", "x1").put("nome", "Viagem para Dubai")
                    .put("meta_valor", 20000).put("guardado", 14200).put("cor", "#06D6A0").put("emoji", "✈️")));
            Dados.salvarCache(c, new JSONObject().put("dados", dados));
            Thread.sleep(50);
            foto(c, "frase", "semfoto", 360, 170);
            Fotos.baixar(c, Dados.cache(c));
            out.append("autor=" + (Fotos.autor(c, Dados.cache(c), "Sêneca · x") != null) + " fundo=" + Fotos.fundo(c, Dados.cache(c), "x1").startsWith("arquivo:") + "\n");
            foto(c, "frase", "largo", 360, 170);
            foto(c, "frase", "quadrado", 180, 190);
            foto(c, "sonho", "meta", 360, 170);
            try {
                HttpURLConnection con = (HttpURLConnection) new URL("https://pt.wikipedia.org/w/api.php?action=query&format=json&prop=pageimages&piprop=thumbnail&pithumbsize=600&redirects=1&titles=S%C3%AAneca").openConnection();
                con.setRequestProperty("User-Agent", "MelhorDeSiWidgets/1.0 (" + Dados.APP + ")");
                String r = new BufferedReader(new InputStreamReader(con.getInputStream())).readLine();
                out.append("wikipedia=" + con.getResponseCode() + " tem miniatura=" + r.contains("thumbnail") + "\n");
            } catch (Exception e) { out.append("wikipedia falhou " + e + "\n"); }
            out.append("OK\n");
        } catch (Throwable t) { out.append("FALHOU " + android.util.Log.getStackTraceString(t)); }
        Bundle b = new Bundle(); b.putString("stream", out.toString()); finish(Activity.RESULT_OK, b);
    }

    void foto(android.content.Context c, String tipo, String nome, int wdp, int hdp) throws Exception {
        float d = c.getResources().getDisplayMetrics().density;
        int w = (int) (wdp * d), h = (int) (hdp * d);
        Bitmap bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        final Throwable[] er = {null};
        runOnMainSync(() -> {
            try {
                JSONObject root = Dados.cache(c);
                android.widget.RemoteViews rv = tipo.equals("frase") ? Render.frase(c, root, new int[]{wdp, hdp}) : Render.sonho(c, root, new int[]{wdp, hdp});
                View v = rv.apply(c, new FrameLayout(c));
                v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
                v.layout(0, 0, w, h);
                v.draw(new Canvas(bm));
            } catch (Throwable e) { er[0] = e; }
        });
        if (er[0] != null) throw new Exception(er[0]);
        try (FileOutputStream o = new FileOutputStream(new File(c.getFilesDir(), nome + ".png"))) { bm.compress(Bitmap.CompressFormat.PNG, 100, o); }
    }
}
