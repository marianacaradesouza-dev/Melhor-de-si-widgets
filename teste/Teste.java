package br.ms.melhordesi.widgets;

import android.app.Activity;
import android.app.Instrumentation;
import android.graphics.*;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import org.json.*;
import java.io.*;

public class Teste extends Instrumentation {
    @Override public void onCreate(Bundle b) { super.onCreate(b); start(); }

    @Override public void onStart() {
        android.content.Context c = getTargetContext();
        Bundle out = new Bundle();
        try {
            foto(c, "semconexao", 170, 170);
            String[] nomes = {"Caridade e Doações", "Investimentos", "Transporte", "Compras e Lazer", "Viagem", "Assinaturas", "Saúde e Bem-Estar", "Outros", "Moradia"};
            String[] cores = {"#FF4D6D", "#A3A322", "#3A86FF", "#FF6FB5", "#2AB3A6", "#8F8A85", "#C1121F", "#D9C3A0", "#8B5E3C"};
            double[] val = {1155, 700, 385, 375, 223, 195, 160, 125.10, 115};
            JSONArray l = new JSONArray(), k = new JSONArray();
            for (int i = 0; i < val.length; i++) {
                l.put(new JSONObject().put("id", "l" + i).put("data", Dados.hoje()).put("tipo", "saida").put("valor", val[i]).put("categoria", nomes[i]));
                k.put(new JSONObject().put("nome", nomes[i]).put("cor", cores[i]));
            }
            Dados.salvarCache(c, new JSONObject().put("dados", new JSONObject().put("Fin_Lancamentos", l).put("Fin_Categorias", k)));
            foto(c, "quadrado", 170, 170);
            foto(c, "largo", 360, 170);
            Dados.salvarCache(c, new JSONObject().put("dados", new JSONObject()));
            Thread.sleep(50);
            foto(c, "vazio", 170, 170);
            out.putString("stream", "OK\n");
        } catch (Throwable t) { out.putString("stream", "FALHOU " + android.util.Log.getStackTraceString(t)); }
        finish(Activity.RESULT_OK, out);
    }

    void foto(android.content.Context c, String nome, int wdp, int hdp) throws Exception {
        float d = c.getResources().getDisplayMetrics().density;
        int w = (int) (wdp * d), h = (int) (hdp * d);
        Bitmap bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        final Throwable[] er = {null};
        runOnMainSync(() -> {
            try {
                View v = Render.montar(c, "gastos").apply(c, new FrameLayout(c));
                v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
                v.layout(0, 0, w, h);
                Canvas cv = new Canvas(bm);
                cv.drawColor(nome.equals("largo") ? 0xFFEDE7DB : 0xFF4A6FA5);
                v.draw(cv);
            } catch (Throwable e) { er[0] = e; }
        });
        if (er[0] != null) throw new Exception(er[0]);
        try (FileOutputStream o = new FileOutputStream(new File(c.getFilesDir(), nome + ".png"))) { bm.compress(Bitmap.CompressFormat.PNG, 100, o); }
    }
}
