package br.com.controlefinanceiro

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import android.text.InputType
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

data class Lancamento(
    val id: Long, val tipo: String, val categoria: String, val descricao: String,
    val valor: Double, val data: String
)

class BancoDados(ctx: android.content.Context) :
    android.database.sqlite.SQLiteOpenHelper(ctx, "financeiro.db", null, 1) {
    override fun onCreate(db: android.database.sqlite.SQLiteDatabase) {
        db.execSQL("""CREATE TABLE lancamentos(
            id INTEGER PRIMARY KEY AUTOINCREMENT, tipo TEXT NOT NULL, categoria TEXT NOT NULL,
            descricao TEXT, valor REAL NOT NULL, data TEXT NOT NULL)""")
        db.execSQL("""CREATE TABLE orcamentos(
            mes TEXT PRIMARY KEY, valor REAL NOT NULL)""")
        db.execSQL("""CREATE TABLE metas(
            id INTEGER PRIMARY KEY AUTOINCREMENT, nome TEXT NOT NULL,
            objetivo REAL NOT NULL, acumulado REAL NOT NULL DEFAULT 0)""")
    }
    override fun onUpgrade(db: android.database.sqlite.SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    fun inserir(tipo:String, categoria:String, descricao:String, valor:Double, data:String) {
        val cv = android.content.ContentValues().apply {
            put("tipo", tipo); put("categoria", categoria); put("descricao", descricao)
            put("valor", valor); put("data", data)
        }
        writableDatabase.insert("lancamentos", null, cv)
    }
    fun lancamentos(mes:String): List<Lancamento> {
        val lista = mutableListOf<Lancamento>()
        readableDatabase.rawQuery(
            "SELECT id,tipo,categoria,descricao,valor,data FROM lancamentos WHERE substr(data,1,7)=? ORDER BY data DESC,id DESC",
            arrayOf(mes)
        ).use { c ->
            while(c.moveToNext()) lista.add(Lancamento(c.getLong(0),c.getString(1),c.getString(2),c.getString(3),c.getDouble(4),c.getString(5)))
        }
        return lista
    }
    fun totais(mes:String, tipo:String):Double {
        readableDatabase.rawQuery("SELECT COALESCE(SUM(valor),0) FROM lancamentos WHERE substr(data,1,7)=? AND tipo=?", arrayOf(mes,tipo)).use {
            return if(it.moveToFirst()) it.getDouble(0) else 0.0
        }
    }
    fun salvarOrcamento(mes:String, valor:Double) {
        val cv=android.content.ContentValues().apply { put("mes",mes); put("valor",valor) }
        writableDatabase.insertWithOnConflict("orcamentos",null,cv,android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE)
    }
    fun orcamento(mes:String):Double {
        readableDatabase.rawQuery("SELECT valor FROM orcamentos WHERE mes=?",arrayOf(mes)).use {
            return if(it.moveToFirst()) it.getDouble(0) else 0.0
        }
    }
    fun metas():List<Array<String>> {
        val out= mutableListOf<Array<String>>()
        readableDatabase.rawQuery("SELECT id,nome,objetivo,acumulado FROM metas ORDER BY id DESC",null).use { c ->
            while(c.moveToNext()) out.add(arrayOf(c.getString(0),c.getString(1),c.getString(2),c.getString(3)))
        }
        return out
    }
    fun adicionarMeta(nome:String, objetivo:Double) {
        val cv=android.content.ContentValues().apply { put("nome",nome); put("objetivo",objetivo); put("acumulado",0.0) }
        writableDatabase.insert("metas",null,cv)
    }
    fun atualizarMeta(id:Long, acumulado:Double) {
        val cv=android.content.ContentValues().apply { put("acumulado",acumulado) }
        writableDatabase.update("metas",cv,"id=?", arrayOf(id.toString()))
    }
}

class MainActivity : Activity() {
    private lateinit var db: BancoDados
    private lateinit var corpo: LinearLayout
    private val verde = Color.rgb(24,92,58)
    private val verde2 = Color.rgb(46,139,87)
    private val claro = Color.rgb(239,247,242)
    private val moeda = NumberFormat.getCurrencyInstance(Locale("pt","BR"))
    private val mesAtual get() = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
    private var mesSelecionado = mesAtual

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = BancoDados(this)
        montarTela()
    }

    private fun montarTela() {
        val raiz = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setBackgroundColor(Color.WHITE) }
        val topo = TextView(this).apply {
            text="MEU FINANCEIRO"; textSize=21f; setTextColor(Color.WHITE); setPadding(20,22,16,22)
            setBackgroundColor(verde); setTypeface(null, android.graphics.Typeface.BOLD)
        }
        raiz.addView(topo)
        val abas = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; setPadding(6,4,6,4) }
        listOf("Resumo","Lançamentos","Metas").forEach { nome ->
            val b=Button(this).apply { text=nome; isAllCaps=false; textSize=12f }
            b.setOnClickListener { when(nome) {
                "Resumo" -> mostrarResumo()
                "Lançamentos" -> mostrarLancamentos()
                else -> mostrarMetas()
            } }
            abas.addView(b,LinearLayout.LayoutParams(0,-2,1f))
        }
        raiz.addView(abas)
        val scroll=ScrollView(this)
        corpo=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(16,8,16,24) }
        scroll.addView(corpo)
        raiz.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        setContentView(raiz)
        mostrarResumo()
    }

    private fun limpar(titulo:String) {
        corpo.removeAllViews()
        corpo.addView(TextView(this).apply {
            text=titulo; textSize=19f; setTextColor(verde); setTypeface(null,android.graphics.Typeface.BOLD)
            setPadding(0,10,0,12)
        })
    }
    private fun texto(s:String, size:Float=15f, bold:Boolean=false) {
        corpo.addView(TextView(this).apply {
            text=s; textSize=size; setTextColor(Color.rgb(45,55,48))
            if(bold) setTypeface(null,android.graphics.Typeface.BOLD)
            setPadding(4,7,4,7)
        })
    }
    private fun botao(s:String, acao:()->Unit) {
        corpo.addView(Button(this).apply { text=s; isAllCaps=false; setOnClickListener { acao() } })
    }
    private fun cartao(titulo:String, valor:String) {
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(14,10,14,10); setBackgroundColor(claro) }
        box.addView(TextView(this).apply { text=titulo; textSize=13f; setTextColor(verde) })
        box.addView(TextView(this).apply { text=valor; textSize=21f; setTextColor(verde); setTypeface(null,android.graphics.Typeface.BOLD) })
        val lp=LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,5,0,7); corpo.addView(box,lp)
    }
    private fun seletorMes() {
        val cal=Calendar.getInstance()
        val op=(0..11).map {
            val c=Calendar.getInstance().apply { add(Calendar.MONTH,-it) }
            SimpleDateFormat("MMMM yyyy",Locale("pt","BR")).format(c.time)
        }
        val meses=(0..11).map {
            val c=Calendar.getInstance().apply { add(Calendar.MONTH,-it) }
            SimpleDateFormat("yyyy-MM",Locale.US).format(c.time)
        }
        val sp=Spinner(this)
        sp.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,op)
        val idx=meses.indexOf(mesSelecionado).let { if(it<0) 0 else it }
        sp.setSelection(idx)
        sp.onItemSelectedListener=object:AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent:AdapterView<*>?) {}
            override fun onItemSelected(parent:AdapterView<*>?,view:View?,position:Int,id:Long) {
                if(mesSelecionado!=meses[position]) { mesSelecionado=meses[position]; mostrarResumo() }
            }
        }
        corpo.addView(sp)
    }

    private fun mostrarResumo() {
        limpar("Resumo do mês")
        seletorMes()
        val receitas=db.totais(mesSelecionado,"RECEITA")
        val despesas=db.totais(mesSelecionado,"DESPESA")
        val invest=db.totais(mesSelecionado,"INVESTIMENTO")
        val orc=db.orcamento(mesSelecionado)
        val saldo=receitas-despesas-invest
        cartao("Renda total",moeda.format(receitas))
        cartao("Gastos totais",moeda.format(despesas))
        cartao("Saldo disponível",moeda.format(saldo))
        cartao("Investido",moeda.format(invest))
        cartao("Orçamento de despesas",if(orc>0) "${moeda.format(despesas)} de ${moeda.format(orc)} — restante ${moeda.format(orc-despesas)}" else "Não definido")
        if(receitas>0) texto("Percentual da renda gasto: ${"%.1f".format(despesas/receitas*100)}%")
        if(receitas>0) texto("Percentual investido: ${"%.1f".format(invest/receitas*100)}%")
        botao("Definir orçamento do mês") { dialogOrcamento() }
        botao("Adicionar lançamento") { dialogLancamento() }
        texto("Gastos por categoria",17f,true)
        corpo.addView(GraficoCategorias(this,db.lancamentos(mesSelecionado).filter { it.tipo=="DESPESA" }))
        texto("Planejado x realizado",17f,true)
        texto("Despesas planejadas: ${moeda.format(orc)}")
        texto("Despesas realizadas: ${moeda.format(despesas)}")
    }

    private fun mostrarLancamentos() {
        limpar("Lançamentos do mês")
        botao("Adicionar receita ou despesa") { dialogLancamento() }
        val lista=db.lancamentos(mesSelecionado)
        if(lista.isEmpty()) texto("Nenhum lançamento neste mês.")
        lista.forEach {
            val sinal=if(it.tipo=="RECEITA") "+" else "-"
            texto("$sinal ${moeda.format(it.valor)}  •  ${it.categoria}\n${it.descricao}  •  ${it.data}")
        }
    }

    private fun mostrarMetas() {
        limpar("Minhas metas")
        botao("Adicionar meta") { dialogMeta() }
        val metas=db.metas()
        if(metas.isEmpty()) texto("Nenhuma meta cadastrada.")
        metas.forEach { m ->
            val obj=m[2].toDoubleOrNull()?:0.0
            val acum=m[3].toDoubleOrNull()?:0.0
            val pct=if(obj>0) (acum/obj*100).toInt() else 0
            texto("${m[1]}  •  ${moeda.format(acum)} / ${moeda.format(obj)}  •  $pct%")
            val pb=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply {
                max=100; progress=pct.coerceIn(0,100); progressTintList=android.content.res.ColorStateList.valueOf(verde2)
            }
            corpo.addView(pb,LinearLayout.LayoutParams(-1,24))
            botao("Atualizar valor acumulado") {
                campoNumero("Quanto já acumulou?") { v -> db.atualizarMeta(m[0].toLong(),v); mostrarMetas() }
            }
        }
    }

    private fun dialogLancamento() {
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(20,8,20,0) }
        val tipo=Spinner(this)
        tipo.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,listOf("Despesa","Receita","Investimento"))
        val cats=mapOf(
            "Despesa" to listOf("Alimentação","Supermercado","Combustível","Moradia","Condomínio","Energia elétrica","Água","Internet","Telefone","Saúde","Farmácia","Transporte","Veículo","Educação","Lazer","Restaurantes","Compras pessoais","Impostos","Empréstimo","Cartão de crédito","Outras despesas"),
            "Receita" to listOf("Salário","Vale","Aluguel recebido","Renda extra","Décimo terceiro","Outros recebimentos"),
            "Investimento" to listOf("Reserva de emergência","Renda fixa","Renda variável","Previdência","Outros investimentos")
        )
        val categoria=Spinner(this)
        fun atualizarCats() {
            categoria.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,cats[tipo.selectedItem.toString()]?: emptyList())
        }
        tipo.onItemSelectedListener=object:AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent:AdapterView<*>?) {}
            override fun onItemSelected(parent:AdapterView<*>?,view:View?,position:Int,id:Long) { atualizarCats() }
        }
        val descricao=EditText(this).apply { hint="Descrição"; setSingleLine() }
        val valor=EditText(this).apply { hint="Valor (ex.: 125,50)"; inputType=InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL }
        val data=EditText(this).apply { hint="Data (AAAA-MM-DD)"; setText(SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date())) }
        box.addView(tipo); box.addView(categoria); box.addView(descricao); box.addView(valor); box.addView(data)
        AlertDialog.Builder(this).setTitle("Novo lançamento").setView(box)
            .setNegativeButton("Cancelar",null).setPositiveButton("Salvar") { _,_ ->
                val v=valor.text.toString().replace(",",".").toDoubleOrNull()
                val dt=data.text.toString().trim()
                if(v==null || v<=0 || !dt.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                    Toast.makeText(this,"Confira valor e data. Use AAAA-MM-DD.",Toast.LENGTH_LONG).show()
                } else {
                    val t=when(tipo.selectedItem.toString()) { "Receita"->"RECEITA"; "Investimento"->"INVESTIMENTO"; else->"DESPESA" }
                    db.inserir(t,categoria.selectedItem.toString(),descricao.text.toString(),v,dt)
                    mostrarResumo()
                }
            }.show()
    }

    private fun dialogOrcamento() {
        campoNumero("Orçamento mensal para despesas") { db.salvarOrcamento(mesSelecionado,it); mostrarResumo() }
    }
    private fun dialogMeta() {
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(20,8,20,0) }
        val nome=EditText(this).apply { hint="Nome da meta" }
        val valor=EditText(this).apply { hint="Valor desejado"; inputType=InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL }
        box.addView(nome); box.addView(valor)
        AlertDialog.Builder(this).setTitle("Nova meta").setView(box)
            .setNegativeButton("Cancelar",null).setPositiveButton("Salvar") { _,_ ->
                val v=valor.text.toString().replace(",",".").toDoubleOrNull()
                if(nome.text.isNotBlank() && v!=null && v>0) { db.adicionarMeta(nome.text.toString(),v); mostrarMetas() }
                else Toast.makeText(this,"Informe nome e valor válido.",Toast.LENGTH_SHORT).show()
            }.show()
    }
    private fun campoNumero(titulo:String, salvar:(Double)->Unit) {
        val e=EditText(this).apply { hint="Valor"; inputType=InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL }
        AlertDialog.Builder(this).setTitle(titulo).setView(e).setNegativeButton("Cancelar",null)
            .setPositiveButton("Salvar") { _,_ ->
                val v=e.text.toString().replace(",",".").toDoubleOrNull()
                if(v!=null && v>=0) salvar(v) else Toast.makeText(this,"Informe um valor válido.",Toast.LENGTH_SHORT).show()
            }.show()
    }
}

class GraficoCategorias(ctx: android.content.Context, private val itens:List<Lancamento>) : View(ctx) {
    private val p=Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val totais=itens.groupBy { it.categoria }.mapValues { e -> e.value.sumOf { it.valor } }.toList().sortedByDescending { it.second }.take(6)
        if(totais.isEmpty()) {
            p.color=Color.GRAY; p.textSize=32f; canvas.drawText("Sem despesas neste mês",10f,55f,p); return
        }
        val max=totais.maxOf { it.second }.coerceAtLeast(1.0)
        var y=35f
        totais.forEach { (cat,v) ->
            p.color=Color.DKGRAY; p.textSize=28f; canvas.drawText(cat.take(20),8f,y,p)
            p.color=Color.rgb(46,139,87)
            val largura=((width-250).coerceAtLeast(80)*v/max).toFloat()
            canvas.drawRect(8f,y+10f,8f+largura,y+28f,p)
            p.color=Color.DKGRAY; p.textSize=23f
            canvas.drawText(NumberFormat.getCurrencyInstance(Locale("pt","BR")).format(v),width-220f,y+27f,p)
            y+=72f
        }
    }
    override fun onMeasure(widthMeasureSpec:Int,heightMeasureSpec:Int) {
        val h=(itens.map { it.categoria }.distinct().size.coerceAtMost(6)*72+30).coerceAtLeast(100)
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec),h)
    }
}
