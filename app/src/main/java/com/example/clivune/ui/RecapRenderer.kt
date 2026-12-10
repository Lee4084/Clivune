package com.example.clivune.ui

import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.clivune.core.Recap

object RecapRenderer {
    // Preview, SAF and Sharesheet all consume this exact bitmap. Only allowlisted fields enter it.
    fun render(recap:Recap,story:Boolean,titles:Boolean):Bitmap {
        val width=1080;val height=if(story)1920 else 1080
        val bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(bitmap);canvas.drawColor(Color.rgb(8,17,32))
        val p=Paint(Paint.ANTI_ALIAS_FLAG)
        p.color=Color.rgb(55,76,129);p.style=Paint.Style.STROKE;p.strokeWidth=3f
        canvas.drawCircle(1040f,420f,320f,p);canvas.drawCircle(1040f,420f,380f,p)
        p.style=Paint.Style.FILL;p.color=Color.rgb(107,220,255);canvas.drawCircle(774f,242f,15f,p)
        fun text(s:String,x:Float,y:Float,size:Float,color:Int=Color.rgb(244,247,255),bold:Boolean=false){p.color=color;p.textSize=size;p.typeface=Typeface.create("sans-serif",if(bold)Typeface.BOLD else Typeface.NORMAL);canvas.drawText(s,x,y,p)}
        text("Clivune",68f,110f,34f,Color.rgb(123,223,255),true)
        val month=monthLabel(recap.month).split(" ")
        text(month.first(),68f,260f,82f,bold=true);text(month.last(),68f,350f,82f,bold=true)
        val statsY=if(story)650f else 505f
        text(recap.films.toString(),68f,statsY,86f,bold=true);text(if(recap.films==1)"film"else "films",68f,statsY+55f,32f,Color.rgb(174,187,210))
        text(recap.events.size.toString(),410f,statsY,86f,bold=true);text(if(recap.events.size==1)"viewing"else "viewings",410f,statsY+55f,32f,Color.rgb(174,187,210))
        if(titles){
            var y=statsY+155f
            recap.top.forEach { card ->
                val tp=TextPaint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.rgb(220,231,249);textSize=34f;typeface=Typeface.create("sans-serif",Typeface.NORMAL)}
                val layout=StaticLayout.Builder.obtain("${card.film.title}  ·  ${card.latest.rating}/5",0,"${card.film.title}  ·  ${card.latest.rating}/5".length,tp,930).setMaxLines(2).setEllipsize(android.text.TextUtils.TruncateAt.END).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
                canvas.save();canvas.translate(68f,y);layout.draw(canvas);canvas.restore();y+=layout.height+24f
            }
        }
        text("Remembered with Clivune",68f,height-70f,28f,Color.rgb(174,187,210))
        return bitmap
    }
}
