package studio.muyu.sub

import android.content.SharedPreferences
import androidx.compose.runtime.*
import org.json.JSONObject

class Book(private val prefs:SharedPreferences){
    var groups by mutableStateOf(load());private set
    var active by mutableStateOf(prefs.getString("active","").orEmpty().takeIf{it in groups}.orEmpty());private set
    private fun load():WorksMap {val root=JSONObject(prefs.getString("groups","{}")?:"{}");return root.keys().asSequence().associateWith {name->val j=root.getJSONObject(name);j.keys().asSequence().associateWith{j.getString(it)} }}
    fun select(name:String){require(name.isEmpty()||name in groups);active=name;prefs.edit().putString("active",name).apply()}
    fun store(raw:String,entries:Map<String,String>,replace:Boolean=false):Int {val name=raw.trim();require(name.length in 1..64){"作品名须为 1–64 个字符"};val old=groups[name].orEmpty();val merged=old.toMutableMap();val conflict=entries.count{(s,t)->s in old && old[s]!=t};entries.forEach{(s,t)->require(s.isNotBlank()&&t.isNotBlank()&&s.length<=80&&t.length<=80){"原词和译名均须为 1–80 个字符"};if(replace||s !in old)merged[s]=t};publish(groups+(name to merged));return conflict}
    private fun publish(next:WorksMap,chosen:String=active){val a=chosen.takeIf{it in next}.orEmpty();prefs.edit().putString("groups",JSONObject(next).toString()).putString("active",a).apply();groups=next;active=a}
    fun rename(old:String,name:String)=publish(Catalog.rename(groups,old,name),if(active==old)name.trim() else active)
    fun editTerm(group:String,old:String?,src:String,dst:String)=publish(Catalog.edit(groups,group,old,src,dst))
    fun dropTerms(group:String,keys:Set<String>)=publish(Catalog.removeTerms(groups,group,keys))
    fun dropGroups(keys:Set<String>)=publish(Catalog.removeGroups(groups,keys))
    fun stablePrompt()=groups[active].orEmpty().toSortedMap().entries.joinToString("\n"){"${it.key} → ${it.value}"}
}