package com.dan.timelapse

import android.app.AlertDialog
import android.graphics.BitmapFactory
import android.net.Uri

/** Check a single active timeline without editing it. Never hash a preview or alter a JPEG. */
internal data class BatchReport(
    val inaccessible:List<Frame>,val duplicates:List<Pair<Frame,Frame>>,
    val mismatched:List<Frame>,val dimensions:Pair<Int,Int>,val gaps:List<Frame>
)

internal fun SequenceReader.header(f:Frame):Pair<Int,Int>?{
    val bounds=BitmapFactory.Options().apply { inJustDecodeBounds=true }
    return try {
        resolver.openInputStream(f.uri)?.use { BitmapFactory.decodeStream(it,null,bounds) }
        if(bounds.outMimeType!="image/jpeg" || bounds.outWidth<1 || bounds.outHeight<1)null
        else if(f.orientation in 5..8)bounds.outHeight to bounds.outWidth
        else bounds.outWidth to bounds.outHeight
    }catch(_:Exception){ null }
}

internal fun SequenceReader.audit(frames:List<Frame>,protected:Set<Uri>,base:Frame?,progress:(Int,Int)->Unit):BatchReport{
    val missing=mutableListOf<Frame>()
    val groups=linkedMapOf<String,MutableList<Frame>>()
    val valid=mutableListOf<Frame>()
    frames.forEachIndexed { i,f->
        progress(i,frames.size)
        val hash=if(header(f)==(f.width to f.height))try { fingerprint(f) }catch(_:Exception){ null } else null
        if(hash==null)missing.add(f)
        else {
            valid.add(f)
            groups.getOrPut(hash){mutableListOf()}.add(f)
        }
    }
    progress(frames.size,frames.size)
    val duplicates=groups.values.flatMap { copies->
        val keep=copies.firstOrNull { it.uri==base?.uri } ?: copies.firstOrNull { it.uri in protected } ?: copies.first()
        copies.filter { it!==keep }.map { it to keep }
    }
    val size=if(base!=null)base.width to base.height
        else valid.groupingBy { it.width to it.height }.eachCount().maxByOrNull { it.value }?.key ?: (0 to 0)
    val other=valid.filter { it.width!=size.first || it.height!=size.second }
    val dated=valid.filter { it.time>0 }.sortedBy { it.time }
    val intervals=dated.zipWithNext { a,b->b.time-a.time }.filter { it>0 }.sorted()
    val gaps=if(intervals.size<3)emptyList() else {
        val typical=intervals[(intervals.size-1)/2]
        dated.zipWithNext().filter { (a,b)-> b.time-a.time>typical*1.8 }.map { it.second }
    }
    return BatchReport(missing,duplicates,other,size,gaps)
}

internal fun Studio.checkFiles(){
    val chosen=active
    if(chosen.isEmpty())return message(local("Select JPEGs first"))
    val protected=compositions.protectedPhotos()
    val base=review.sky?.ref ?: if(review.reference.selectedItemPosition==4)current else null
    val anchor=base?.takeIf { it in chosen }
    val locked=protected+listOfNotNull(anchor?.uri)
    work(true){
        val report=reader.audit(chosen,locked,anchor,::progress)
        val rows=mutableListOf<Pair<Frame,String>>()
        val seen=mutableSetOf<Uri>()
        fun add(frame:Frame,description:String){
            if(seen.add(frame.uri))rows.add(frame to description)
        }
        report.inaccessible.forEach { add(it,say("Unreadable or changed size","無法讀取或尺寸已更改")) }
        report.duplicates.forEach { (f,original)->add(f,say("Copy of ","副本 · ")+original.name) }
        report.mismatched.forEach { add(it,"${it.width} × ${it.height}") }
        report.gaps.forEach { add(it,say("Time gap before photo","拍攝間隔較長")) }
        val suggested=report.duplicates.map { it.first.uri }.toSet()-locked
        val labels=rows.map { (frame,reason)->
            val prefix=if(frame.uri in locked)say("Protected · ","已保護 · ") else ""
            "$prefix${frame.name}\n$reason"
        }.toTypedArray()
        val checked=BooleanArray(rows.size){ rows[it].first.uri in suggested }
        val size="${report.dimensions.first} × ${report.dimensions.second}"
        runOnUiThread {
            if(isDestroyed || isFinishing || cancelled)return@runOnUiThread
            if(rows.isEmpty()){
                AlertDialog.Builder(this).setTitle(local("Check files"))
                    .setMessage(say("${chosen.size} checked · $size. No issues found.","已檢查 ${chosen.size} 張 · $size。未發現問題。"))
                    .setPositiveButton(android.R.string.ok,null).show()
                return@runOnUiThread
            }
            val dialog=AlertDialog.Builder(this).setTitle(say(
                "${chosen.size} checked · $size\nSelect photos to exclude",
                "已檢查 ${chosen.size} 張 · $size\n選取要剔除的相片"))
                .setMultiChoiceItems(labels,checked){ d,i,on->
                    if(rows[i].first.uri in locked){
                        checked[i]=false
                        (d as AlertDialog).listView.setItemChecked(i,false)
                    }else checked[i]=on
                }
                .setNegativeButton(local("Cancel"),null)
                .setPositiveButton(local("Exclude")){_,_->
                    val remove=rows.indices.filter { checked[it] }.map { rows[it].first }.filter { it.uri !in locked }
                    if(remove.size>=chosen.size)message(say("Keep at least one photo","請保留至少一張相片"))
                    else if(remove.isNotEmpty()){
                        excludeChecked(remove)
                        message(say("Excluded ${remove.size}. Originals unchanged.","已剔除 ${remove.size} 張。原相片不變。"))
                    }
                }.create()
            dialog.show()
        }
    }
}
