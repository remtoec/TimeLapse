package com.dan.timelapse

import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.security.MessageDigest
import kotlin.math.abs

/** A request may read only the JPEGs explicitly selected in the current session. */
internal class PortableProject(
    private val open:(Uri)->InputStream,
    private val progress:(Int,Int)->Unit,
    private val cancelled:()->Boolean
){
    private val buffer=ByteArray(128*1024)
    private fun digest(uri:Uri):String{
        val digest=MessageDigest.getInstance("SHA-256")
        open(uri).use { input->
            while(true){
                check(!cancelled()){ "Cancelled" }
                val read=input.read(buffer)
                if(read<0)break
                digest.update(buffer,0,read)
            }
        }
        return digest.digest().joinToString("") { (it.toInt() and 255).toString(16).padStart(2,'0') }
    }

    // Consume a fresh private snapshot, replacing every local URI with a sequence index.
    fun encode(snapshot:JSONObject):ByteArray{
        val rows=snapshot.getJSONArray("sequence")
        require(rows.length() in 1..MAX_FRAMES)
        val ids=HashMap<String,Int>()
        repeat(rows.length()){ i->
            progress(i,rows.length())
            val row=rows.getJSONArray(i)
            val uri=row.getString(0)
            require(ids.put(uri,i)==null)
            row.put(0,digest(Uri.parse(uri)))
        }
        eachSky(snapshot){ _,sky->
            val list=sky.getJSONArray("frames")
            repeat(list.length()){ list.put(it,ids.getValue(list.getString(it))) }
        }
        progress(rows.length(),rows.length())
        val data=snapshot.put("format",FORMAT).put("version",1).toString().toByteArray()
        require(data.size<=LIMIT){ "Project exceeds 8 MiB" }
        return data
    }

    /** Build the replacement off-screen. Do not partially restore a missing sequence. */
    fun relink(snapshot:JSONObject,selected:List<Frame>):JSONObject{
        checkHeader(snapshot)
        val rows=snapshot.getJSONArray("sequence")
        val needed=(0 until rows.length()).map { rows.getJSONArray(it).getString(0) }.toSet()
        val found=mutableMapOf<String,MutableList<Frame>>()
        selected.distinctBy { it.uri }.forEachIndexed { i,f->
            progress(i,selected.size)
            val key=digest(f.uri)
            if(key in needed)found.getOrPut(key){mutableListOf()}.add(f)
        }
        val restored=JSONArray()
        val frames=ArrayList<Frame>()
        var missing=0
        repeat(rows.length()){ i->
            val row=rows.getJSONArray(i)
            val choices=found[row.getString(0)]
            val f=choices?.singleOrNull() ?: choices?.singleOrNull { it.name==row.getString(1) }
            if(f==null){ missing++;return@repeat }
            requireNotNull(choices).remove(f)
            require(f.width==row.getInt(4) && f.height==row.getInt(5) && f.orientation==row.getInt(6))
            val group=row.getInt(8)
            require(group in 0..rows.length())
            val linked=f.copy(excluded=row.getBoolean(7)).also { it.group=group }
            frames.add(linked)
            restored.put(linked.json())
        }
        if(missing>0)throw MissingPhotos(missing)
        require(frames.all { it.group==0 } || frames.all { it.group>0 })
        val groups=frames.map { it.group }.toSet()+0
        val chosen=snapshot.getInt("group")
        require(chosen in groups)
        validateLine(snapshot.getDouble("centre"),snapshot.getDouble("tilt"))
        eachSky(snapshot){ group,sky->
            require(group in groups)
            val list=sky.getJSONArray("frames")
            require(list.length() in 1..frames.size)
            val seen=mutableSetOf<Int>()
            val sources=List(list.length()){ j->
                val index=list.getInt(j)
                require(index in frames.indices && seen.add(index))
                val f=frames[index]
                require(group==0 || f.group==group)
                list.put(j,f.uri.toString())
                f
            }
            validateSky(sky,sources)
        }
        progress(selected.size,selected.size)
        check(!cancelled()){ "Cancelled" }
        return snapshot.put("sequence",restored)
    }

    class MissingPhotos(val count:Int):Exception("Missing or ambiguous photos: $count")

    companion object {
        private const val FORMAT="TimeLapse Astro project"
        private const val LIMIT=8*1024*1024
        private const val MAX_FRAMES=20000

        fun read(input:InputStream):JSONObject{
            val out=java.io.ByteArrayOutputStream()
            val chunk=ByteArray(32768)
            while(true){
                val n=input.read(chunk)
                if(n<0)break
                require(out.size()+n<=LIMIT)
                out.write(chunk,0,n)
            }
            val text=out.toString("UTF-8")
            // Bound nesting before Android's recursive JSON parser sees an external document.
            var depth=0
            var quoted=false
            var escaped=false
            for(c in text){
                if(escaped){ escaped=false;continue }
                if(quoted && c=='\\'){ escaped=true;continue }
                if(c=='"'){ quoted=!quoted;continue }
                if(!quoted)when(c){
                    '[','{' -> require(++depth<=16)
                    ']','}' -> require(--depth>=0)
                }
            }
            require(!quoted && depth==0)
            return JSONObject(text).also { checkHeader(it) }
        }
        private fun checkHeader(data:JSONObject){
            require(data.getString("format")==FORMAT && data.getInt("version")==1)
            require(data.getJSONArray("sequence").length() in 1..MAX_FRAMES)
        }
        private fun eachSky(data:JSONObject,block:(Int,JSONObject)->Unit){
            val chosen=data.getInt("group")
            data.optJSONObject("sky")?.let { block(chosen,it) }
            val others=data.getJSONObject("otherSkies")
            others.keys().forEach { key->
                val id=key.toInt()
                require(key==id.toString() && id!=chosen)
                block(id,others.getJSONObject(key))
            }
        }
        private fun validateLine(centre:Double,tilt:Double){
            require(centre in .05..1.0 && centre-abs(tilt)/2>=.049999 && centre+abs(tilt)/2<=1.000001)
        }
        private fun validateSky(sky:JSONObject,frames:List<Frame>){
            if(sky.has("detector")){
                require(sky.getInt("detector")>=1)
                require(sky.getInt("referenceMode") in 0..4 && sky.getInt("strictness") in 1..10)
            }
            val ref=sky.getInt("reference")
            require(ref in frames.indices)
            require(sky.optInt("foreground",-1) in -1 until frames.size)
            val base=frames[ref]
            require(frames.all { it.width==base.width && it.height==base.height })
            val edge=sky.getInt("edge")
            require(edge==2048 || edge==4096)
            val width=sky.getInt("width")
            var sample=1
            while(maxOf(base.width,base.height)/sample>edge)sample*=2
            require(width>0 && abs(width-base.width/sample)<=1)
            validateLine(sky.getDouble("horizon"),sky.getDouble("tilt"))
            if(sky.has("protection"))Protection.restore(sky.getJSONObject("protection"))
            val boundary=sky.getJSONArray("boundary")
            repeat(boundary.length()){ i->
                val p=boundary.getJSONArray(i)
                require(p.getDouble(0) in 0.0..1.0 && p.getDouble(1) in 0.0..1.0)
            }
            val matches=sky.getJSONObject("matches")
            matches.keys().forEach { k->
                val i=k.toInt()
                require(i in frames.indices && i!=ref && k==i.toString())
                val m=matches.getJSONArray(k)
                require(m.length()==2 || (m.length()>=15 && (m.length()-15)%5==0))
                repeat(m.length()){ require(abs(m.getDouble(it))<1e12) }
                if(m.length()>=15){
                    require(abs(m.getDouble(14))>.000001)
                    for(x in listOf(0,width))for(y in listOf(0,base.height/sample)){
                        val z=m.getDouble(12)*x+m.getDouble(13)*y+m.getDouble(14)
                        require(z/m.getDouble(14) in .01..100.0)
                        for(j in listOf(6,9))require(abs((m.getDouble(j)*x+m.getDouble(j+1)*y+m.getDouble(j+2))/z)<edge*10)
                    }
                }
            }
            val lines=sky.getJSONArray("candidates")
            repeat(lines.length()){ i->
                val c=lines.getJSONArray(i)
                val index=c.getInt(0)
                require(index in frames.indices && matches.getJSONArray(index.toString()).length()>=15)
                val coords=c.getJSONArray(1)
                require(coords.length()==4)
                repeat(4){ j->require(coords.getDouble(j) in 0.0..(if(j%2==0)width else base.height/sample+1).toDouble()) }
                require(c.getDouble(2) in 0.0..1.0 && c.getString(3).length<=128)
                require(c.getDouble(5) in 0.0..1.0 && c.getDouble(6) in 1.0..80.0)
            }
        }
    }
}
