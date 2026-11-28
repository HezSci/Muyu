package studio.muyu.sub

typealias WorksMap = Map<String, Map<String,String>>
/** Pure mutations: reject stale selections and collisions before changing any data. */
object Catalog {
    fun rename(all:WorksMap,old:String,raw:String):WorksMap {
        val name=raw.trim();require(old in all){"分组已不存在"};require(name.length in 1..64){"作品名须为 1–64 个字符"};require(old==name || name !in all){"已存在同名分组"};return (all-old)+(name to all.getValue(old))
    }
    fun edit(all:WorksMap,group:String,old:String?,raw:String,value:String):WorksMap {
        val entries=all[group]?:error("请先选择作品");val s=raw.trim();val t=value.trim();require(s.length in 1..80&&t.length in 1..80){"原词和译名须为 1–80 个字符"};require(old==null||old in entries){"原词已不存在"};require(s==old||s !in entries){"已有同名词条，请编辑原词条"};val updated=entries.toMutableMap();if(old!=null)updated.remove(old);updated[s]=t;return all+(group to updated)
    }
    fun removeTerms(all:WorksMap,group:String,keys:Set<String>):WorksMap {val entries=all.getValue(group);require(keys.isNotEmpty()&&entries.keys.containsAll(keys));return all+(group to (entries-keys))}
    fun removeGroups(all:WorksMap,keys:Set<String>):WorksMap {require(keys.isNotEmpty()&&all.keys.containsAll(keys));return all-keys}
}