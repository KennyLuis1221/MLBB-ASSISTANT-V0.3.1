package com.mlbb.assistant

import android.content.Context
import android.widget.*
import android.text.Editable
import android.text.TextWatcher

internal class Library21(private val ctx:Context,private val db:GameData13.Snapshot){
    fun mount(host:LinearLayout){
        val tabs=Spinner(ctx).apply{
            adapter=ArrayAdapter(ctx,android.R.layout.simple_spinner_dropdown_item,
                listOf("Heróis","Equipamentos","Combinações","Builds","Habilidades","Passivas de equipamentos","Counters","Sinergias"))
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
            val h=db.hero(n)
            val gear=tabs.selectedItemPosition in listOf(1,5)
            result.setCompoundDrawablesRelativeWithIntrinsicBounds(0,if(gear)R.drawable.bm_layers else R.drawable.bm_helm,0,0)
            fun partners(ally:Boolean)=db.heroes.keys.mapNotNull { other->
                val v=if(ally)db.teammate(n,other)else db.counter(other,n)
                v?.takeIf{it>0}?.let{other to it}
            }.sortedByDescending{it.second}.take(5).joinToString(" • "){it.first}.ifBlank{"Sem par medido"}
            val info=when(tabs.selectedItemPosition){
                0->h?.let{hero->listOf(hero.roles.joinToString()+" • "+hero.lanes.joinToString(),
                    hero.traits.joinToString(),"Atributos de referência",hero.stats.entries.joinToString("  "){it.key+" "+it.value},
                    "Habilidades • "+db.skills[n].orEmpty().joinToString{it.name},"Adversários • "+partners(false),"Aliados • "+partners(true)).joinToString("\n\n")}
                1,5->db.items[n]?.let{i->val rule=i.rule
                    listOfNotNull(i.price?.let{"Ouro de referência • $it"},"Receita • "+i.recipe.joinToString(" + ").ifBlank{"sem componentes registrados"},
                        i.bonus,rule?.event,rule?.formula,rule?.let{"Duração • ${it.duration} s   Recarga • ${it.cooldown} s"},
                        "Uso observado • "+db.builds.filterValues{bs->bs.any{n in it.items}}.keys.take(6).joinToString().ifBlank{"sem amostra"},
                        "Dados comunitários • ? indica valor desconhecido",i.passiveText,i.activeText,rule?.source).filter{it.isNotBlank()&&it!="?"}.distinct().joinToString("\n\n")}
                2->db.combos[n].orEmpty().joinToString("\n"){it.steps.joinToString(" → "){v->when(v){"@BASIC"->"Ataque básico";"@UNKNOWN"->"Etapa desconhecida";else->v}}}
                4->db.skills[n].orEmpty().joinToString("\n\n"){it.name+"\n"+it.description}
                6->"Confrontos desfavoráveis medidos • "+partners(false)
                7->"Aliados com sinergia medida • "+partners(true)
                else->db.builds[n].orEmpty().distinctBy{it.items}.take(3).joinToString("\n\n"){it.items.joinToString(" → ")}
            }
            result.text="$n  •  símbolo genérico\n\n"+info.orEmpty().ifBlank{"Sem registro confirmado."}
        }
        fun filter(){
            val list=(if(tabs.selectedItemPosition in listOf(1,5))db.items.keys else db.heroes.keys)
                .filter{it.contains(query.text.toString().trim(),true)}.sorted()
            names.adapter=ArrayAdapter(ctx,android.R.layout.simple_spinner_dropdown_item,list)
            if(list.isEmpty()){result.setCompoundDrawables(null,null,null,null);result.text="Nenhum resultado."} else show()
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
