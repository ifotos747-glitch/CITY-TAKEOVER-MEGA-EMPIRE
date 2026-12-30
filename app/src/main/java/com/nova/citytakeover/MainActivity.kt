package com.nova.citytakeover

import android.app.Activity
import android.os.Bundle
import android.graphics.*
import android.view.*
import android.widget.*
import kotlin.math.*
import kotlin.random.Random

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        setContentView(GameView(this))
    }
}

private data class Building(val x: Float, val y: Float, var owner: Int, var units: Int, val name: String)

private class GameView(context: android.content.Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val prefs = context.getSharedPreferences("empire", 0)
    private val buildings = mutableListOf<Building>()
    private var selected = -1
    private var message = "Przeciągnij od swojej bazy do budynku, aby zaatakować"
    private var tick = 0
    private var gameOver = false
    private val blue = Color.rgb(35, 135, 255)
    private val red = Color.rgb(235, 65, 75)
    private val neutral = Color.rgb(110, 125, 145)

    init {
        val saved = prefs.getBoolean("started", false)
        if (saved) loadGame() else resetGame()
        post(object : Runnable {
            override fun run() {
                if (!gameOver) {
                    tick++
                    buildings.forEach { if (it.owner != 0) it.units = (it.units + 1).coerceAtMost(99) }
                    if (tick % 5 == 0) aiMove()
                    checkEnd()
                    invalidate()
                }
                postDelayed(this, 1000)
            }
        })
    }

    private fun resetGame() {
        buildings.clear()
        buildings.addAll(listOf(
            Building(.13f,.28f,1,12,"BAZA"), Building(.34f,.20f,0,5,"FABRYKA"),
            Building(.53f,.32f,2,10,"BAZA WROGA"), Building(.75f,.20f,0,6,"WIEŻA"),
            Building(.20f,.68f,0,4,"MAGAZYN"), Building(.47f,.70f,0,7,"CENTRUM"),
            Building(.72f,.68f,2,8,"FABRYKA WROGA"), Building(.88f,.48f,0,5,"PORT")
        ))
        tick=0; gameOver=false; saveGame()
    }

    private fun saveGame() {
        val flat = buildings.joinToString(";") { "${it.x},${it.y},${it.owner},${it.units},${it.name}" }
        prefs.edit().putBoolean("started", true).putString("map", flat).putInt("tick",tick).apply()
    }

    private fun loadGame() {
        try {
            buildings.clear()
            prefs.getString("map","")!!.split(";").forEach { row ->
                val p=row.split(",")
                buildings.add(Building(p[0].toFloat(),p[1].toFloat(),p[2].toInt(),p[3].toInt(),p[4]))
            }
            tick=prefs.getInt("tick",0)
            if (buildings.isEmpty()) resetGame()
        } catch (_: Exception) { resetGame() }
    }

    private fun aiMove() {
        val sources = buildings.indices.filter { buildings[it].owner == 2 && buildings[it].units >= 5 }
        val targets = buildings.indices.filter { buildings[it].owner != 2 }
        if (sources.isEmpty() || targets.isEmpty()) return
        val s=sources.random(); val t=targets.minByOrNull { hypot(buildings[it].x-buildings[s].x, buildings[it].y-buildings[s].y) } ?: return
        send(s,t)
    }

    private fun send(from:Int,to:Int) {
        if (from==to) return
        val a=buildings[from]; val b=buildings[to]
        if (a.units < 2) { message="Za mało jednostek!"; return }
        val force=max(1,a.units/2)
        a.units-=force
        if (b.owner==a.owner) b.units=(b.units+force).coerceAtMost(99)
        else if (force>b.units) {
            b.owner=a.owner; b.units=force-b.units
            message=if(a.owner==1) "Przejęto: ${b.name}!" else "Wróg przejął: ${b.name}"
        } else {
            b.units-=force
            message="Atak odparty!"
        }
        saveGame(); checkEnd(); invalidate()
    }

    private fun checkEnd() {
        val player=buildings.any { it.owner==1 }
        val enemy=buildings.any { it.owner==2 }
        if (!enemy && player) { gameOver=true; message="ZWYCIĘSTWO! Miasto jest Twoje." }
        if (!player) { gameOver=true; message="KONIEC GRY — Twoje imperium upadło." }
        if (gameOver) saveGame()
    }

    override fun onDraw(c:Canvas) {
        super.onDraw(c)
        val w=width.toFloat(); val h=height.toFloat()
        c.drawColor(Color.rgb(20,29,43))
        paint.color=Color.rgb(28,43,59); paint.strokeWidth=2f
        for (i in 1..10) c.drawLine(w*i/11f,0f,w*i/11f,h,paint)
        for (i in 1..7) c.drawLine(0f,h*i/8f,w,h*i/8f,paint)
        // roads
        paint.color=Color.rgb(48,62,77); paint.strokeWidth=20f
        c.drawLine(w*.05f,h*.50f,w*.95f,h*.50f,paint)
        c.drawLine(w*.50f,h*.08f,w*.50f,h*.92f,paint)
        // HUD
        paint.color=Color.WHITE; paint.textSize=26f; paint.typeface=Typeface.create("sans-serif",Typeface.BOLD)
        c.drawText("CITY TAKEOVER: MEGA EMPIRE",24f,34f,paint)
        paint.textSize=17f; paint.typeface=Typeface.DEFAULT
        c.drawText("TWOJE BUDYNKI: ${buildings.count{it.owner==1}}   |   WROGIE: ${buildings.count{it.owner==2}}",24f,62f,paint)
        buildings.forEachIndexed { i,b ->
            val x=b.x*w; val y=b.y*h
            paint.color=when(b.owner){1->blue;2->red;else->neutral}
            c.drawRoundRect(x-42,y-31,x+42,y+31,13f,13f,paint)
            paint.color=Color.WHITE; paint.textAlign=Paint.Align.CENTER; paint.typeface=Typeface.DEFAULT_BOLD; paint.textSize=13f
            c.drawText(b.name,x,y-7,paint)
            paint.textSize=23f; c.drawText(b.units.toString(),x,y+19,paint)
            if(i==selected){paint.style=Paint.Style.STROKE;paint.strokeWidth=4f;paint.color=Color.YELLOW;c.drawRoundRect(x-47,y-36,x+47,y+36,15f,15f,paint);paint.style=Paint.Style.FILL}
        }
        paint.textAlign=Paint.Align.LEFT; paint.color=Color.WHITE; paint.textSize=17f
        c.drawText(message,24f,h-24f,paint)
        if(gameOver){
            paint.color=Color.argb(190,0,0,0);c.drawRect(0f,0f,w,h,paint)
            paint.color=Color.WHITE;paint.textSize=34f;paint.textAlign=Paint.Align.CENTER
            c.drawText(message,w/2,h/2,paint);paint.textSize=19f
            c.drawText("Dotknij, aby zagrać ponownie",w/2,h/2+42,paint)
            paint.textAlign=Paint.Align.LEFT
        }
    }

    override fun onTouchEvent(e:MotionEvent):Boolean {
        if(e.action!=MotionEvent.ACTION_DOWN && e.action!=MotionEvent.ACTION_UP) return true
        if(gameOver && e.action==MotionEvent.ACTION_UP){resetGame();message="Nowa rozgrywka!";invalidate();return true}
        val idx=buildings.indices.minByOrNull { hypot(buildings[it].x*width-e.x,buildings[it].y*height-e.y) }
        if(idx!=null && hypot(buildings[idx].x*width-e.x,buildings[idx].y*height-e.y)<85) {
            if(e.action==MotionEvent.ACTION_DOWN) selected=idx
            else {
                if(selected>=0 && selected!=idx && buildings[selected].owner==1) send(selected,idx)
                else if(buildings[idx].owner==1){selected=idx;message="Wybrano ${buildings[idx].name} — dotknij cel"}
                else message="Wybierz własny budynek jako źródło ataku"
                selected=if(buildings[idx].owner==1) idx else -1
                invalidate()
            }
        }
        return true
    }
}
