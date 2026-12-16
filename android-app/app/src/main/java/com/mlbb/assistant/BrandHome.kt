package com.mlbb.assistant

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.view.Gravity
import android.widget.*

internal class BrandHome(private val ctx:Context) {
    private fun dp(n:Int)=(ctx.resources.displayMetrics.density*n).toInt()
    private val cfg=ctx.resources.configuration
    private val icons=intArrayOf(R.drawable.bm_helm,R.drawable.bm_damage,R.drawable.bm_layers,
        R.drawable.bm_book,R.drawable.bm_chart,R.drawable.bm_settings)
    private fun buttonSkin(primary:Boolean)=RippleDrawable(ColorStateList.valueOf(0x405BCDFF),GradientDrawable(
        GradientDrawable.Orientation.TL_BR,if(primary) intArrayOf(0xFF99611C.toInt(),0xFF382003.toInt(),0xFF734109.toInt())
        else intArrayOf(0xFF102742.toInt(),0xFF050E1D.toInt())).apply {
        cornerRadius=dp(if(primary)30 else 16).toFloat()
        setStroke(dp(1),if(primary)0xFFFFD173.toInt() else 0xFF285580.toInt())
    },null)

    fun mount(host:LinearLayout,start:()->Unit,open:(Int)->Unit){
        host.setPadding(0,0,0,dp(14))
        val width=cfg.screenWidthDp.coerceAtMost(600)
        host.gravity=Gravity.CENTER_HORIZONTAL
        val banner=LinearLayout(ctx).apply{
            orientation=LinearLayout.VERTICAL
            gravity=Gravity.CENTER_HORIZONTAL
            background=ctx.getDrawable(R.drawable.skyline)
            setPadding(0,dp(width/7),dp(width*3/10),0)
        }
        fun title(id:Int,size:Int,spacing:Float,color:Int,serif:Boolean=false)=TextView(ctx).apply {
            setText(id)
            textSize=size.toFloat()
            gravity=Gravity.CENTER
            letterSpacing=spacing
            includeFontPadding=false
            setTextColor(color)
            if(serif)typeface=Typeface.create("serif",Typeface.BOLD)
            setShadowLayer(8f,0f,2f,0xFF000814.toInt())
        }
        banner.addView(title(R.string.brand,(width/14/cfg.fontScale).toInt().coerceIn(16,38),.012f,0xFFFFF2D8.toInt(),true))
        banner.addView(title(R.string.mobile,14,.36f,0xFFADF2FF.toInt()))
        host.addView(banner,dp(width),dp(width/2))
        host.addView(title(R.string.subtitle,13,0f,0xFFC7D9EA.toInt()))
        val space=dp(if(width<360)12 else 18)
        val inner=dp(width)-2*space
        host.addView(Button(ctx).apply{
            setText(R.string.start_panel)
            textSize=14f
            setTextColor(0xFFFFF5DA.toInt())
            background=buttonSkin(true)
            setPadding(dp(10),dp(12),dp(10),dp(12))
            setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_assistant,0,0,0)
            minimumHeight=dp(60)
            setOnClickListener{start()}
        },LinearLayout.LayoutParams(inner,-2).apply{topMargin=dp(18);bottomMargin=dp(14)})
        val cols=when { cfg.fontScale>1.4f || width<300 -> 1
            width<390 || cfg.fontScale>1.08f -> 2
            else -> 3 }
        val labels=ctx.resources.getStringArray(R.array.modules)
        for(group in labels.indices.chunked(cols)){
            val row=LinearLayout(ctx)
            for(idx in group)row.addView(Button(ctx).apply {
                text=labels[idx]
                textSize=13f
                isAllCaps=false
                setTextColor(0xFFEAF5FF.toInt())
                gravity=Gravity.CENTER
                minWidth=0
                minimumHeight=dp(if(cols==3)108 else 90)
                background=buttonSkin(false)
                setCompoundDrawablesRelativeWithIntrinsicBounds(0,icons[idx],0,0)
                compoundDrawablePadding=dp(9)
                setPadding(dp(4),dp(13),dp(4),dp(13))
                setOnClickListener{open(idx)}
            },LinearLayout.LayoutParams(0,-1,1f).apply{setMargins(dp(4),dp(5),dp(4),dp(5))})
            host.addView(row,inner+dp(8),-2)
        }
        host.addView(TextView(ctx).apply{
            gravity=Gravity.CENTER
            text="──────   ✦   ──────"
            importantForAccessibility=android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO
            setPadding(0,dp(16),0,0)
            setTextColor(0xFF477EA5.toInt())
        })
    }
}
