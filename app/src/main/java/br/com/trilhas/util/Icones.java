package br.com.trilhas.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;

import androidx.appcompat.content.res.AppCompatResources;

import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;

/** O mapa só aceita Bitmap como ícone, então convertemos o desenho vetorial. */
public final class Icones {

    private Icones() { }

    /** Só pode ser chamado depois que o mapa estiver pronto. */
    public static BitmapDescriptor deVetor(Context c, int idDrawable) {
        Drawable d = AppCompatResources.getDrawable(c, idDrawable);
        int largura = d.getIntrinsicWidth();
        int altura = d.getIntrinsicHeight();
        Bitmap bitmap = Bitmap.createBitmap(largura, altura, Bitmap.Config.ARGB_8888);
        d.setBounds(0, 0, largura, altura);
        d.draw(new Canvas(bitmap));
        return BitmapDescriptorFactory.fromBitmap(bitmap);
    }
}
