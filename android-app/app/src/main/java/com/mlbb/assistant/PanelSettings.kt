package com.mlbb.assistant

import android.content.Context
import android.content.SharedPreferences
import android.widget.*

internal class PanelSettings(private val ctx:Context,private val prefs:SharedPreferences){
    fun mount(ui:LinearLayout){
        fun slider(key:String,caption:String,units:String,low:Int,high:Int,initial:Int){
            val value=TextView(ctx).apply{setTextColor(0xFFFFD781.toInt());textSize=15f}
            val control=SeekBar(ctx).apply{
                min=low
                max=high
                progress=prefs.getInt(key,initial)
                contentDescription=caption
                minimumHeight=(48*resources.displayMetrics.density).toInt()
                fun update(n:Int){value.text="$caption  •  $n$units"}
                update(progress)
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onProgressChanged(bar:SeekBar,n:Int,user:Boolean){
                        update(n)
                        if(user)prefs.edit().putInt(key,n).apply()
                    }
                    override fun onStartTrackingTouch(bar:SeekBar){}
                    override fun onStopTrackingTouch(bar:SeekBar){}
                })
            }
            ui.addView(value)
            ui.addView(control)
        }
        ui.addView(CheckBox(ctx).apply{
            text="Abrir minimizado"
            isChecked=prefs.getBoolean("panel_mini",false)
            setOnCheckedChangeListener{_,yes->prefs.edit().putBoolean("panel_mini",yes).apply()}
        })
        slider("panel_dp","Largura compacta"," dp",180,270,202)
        slider("panel_opacity","Opacidade","%",55,100,95)
        ui.addView(CheckBox(ctx).apply{
            text="Iniciar à esquerda"
            isChecked=prefs.getBoolean("panel_left",false)
            setOnCheckedChangeListener{_,yes->prefs.edit().putBoolean("panel_left",yes).apply()}
        })
        ui.addView(TextView(ctx).apply{text="As alterações valem na próxima abertura do painel."})
    }
}
