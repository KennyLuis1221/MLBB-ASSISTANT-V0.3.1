package com.mlbb.assistant

import android.content.Context
import android.widget.*
import android.text.Editable
import android.text.TextWatcher

internal class Library21(private val ctx:Context,private val db:GameData13.Snapshot){
    fun mount(host:LinearLayout){
        val tabs=Spinner(ctx).apply{
            adapter=ArrayAdapter(ctx,android.R.layout.simple_spinner_dropdown_item,
                listOf("Heróis e habilidades","Equipamentos","Combinações","Builds"))
            contentDescription="Seção da biblioteca"
        }
        val query=EditText(ctx).apply{hint="Buscar por nome";setSingleLine(true)}
        val names=Spinner(ctx).apply{contentDescription="Resultado da busca"}
        val result=TextView(ctx).apply{
            textSize=14f
            setTextColor(0xFFDFECFF.toInt())
            setLineSpacing(4f,1.08f)
            setPadding(8,16,8,32)
            setTextIsSelectable(true)
        }
        fun show(){
            val n=names.selectedItem?.toString()?:return
            result.text=when(tabs.selectedItemPosition){
                0->db.skills[n].orEmpty().joinToString("\n\n"){it.name+"\n"+it.description}
                1->db.items[n]?.let{listOf(it.bonus,it.passiveText,it.activeText,it.rule?.event.orEmpty()).filter(String::isNotBlank).joinToString("\n")}
                2->db.combos[n].orEmpty().joinToString("\n"){it.steps.joinToString(" → "){v->when(v){"@BASIC"->"Ataque básico";"@UNKNOWN"->"Etapa desconhecida";else->v}}}
                else->db.builds[n].orEmpty().distinctBy{it.items}.take(3).joinToString("\n\n"){it.items.joinToString(" → ")}
            }.orEmpty().ifBlank{"Sem registro confirmado."}
        }
        fun filter(){
            val list=(if(tabs.selectedItemPosition==1)db.items.keys else db.heroes.keys)
                .filter{it.contains(query.text.toString().trim(),true)}.sorted()
            names.adapter=ArrayAdapter(ctx,android.R.layout.simple_spinner_dropdown_item,list)
            if(list.isEmpty())result.text="Nenhum resultado." else show()
        }
        fun listen(action:()->Unit)=object:AdapterView.OnItemSelectedListener{
            override fun onNothingSelected(parent:AdapterView<*>){}
            override fun onItemSelected(parent:AdapterView<*>,view:android.view.View?,position:Int,id:Long)=action()
        }
        names.onItemSelectedListener=listen(::show)
        tabs.onItemSelectedListener=listen(::filter)
        query.addTextChangedListener(object:TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
            override fun onTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
            override fun afterTextChanged(s:Editable?)=filter()
        })
        host.addView(tabs);host.addView(query);host.addView(names);host.addView(result)
        filter()
    }
}
