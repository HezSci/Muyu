package studio.muyu.sub

import kotlinx.coroutines.runBlocking
import okhttp3.*
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class ProtocolTest {
    val o=Options(base="https://unit.invalid/v1/chat/completions",model="mock",key="test-key",effort="high")
    val d=Subtitles.parse("WEBVTT\n\n00:01.000 --> 00:02.000\n<v Alice>ナギ</v>\n\n00:03.000 --> 00:04.000\n行こう\n")
    fun fake(reply:(Request)->String)=OkHttpClient.Builder().addInterceptor{c->Response.Builder().request(c.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK").body(reply(c.request()).toResponseBody()).build()}.build()
    fun completion(text:String)="""{"usage":{"prompt_tokens_details":{"cached_tokens":128}},"choices":[{"finish_reason":"stop","message":{"content":${JSONObject.quote(text)}}}]}"""
    @Test fun fixedPrefixAndCacheAccounting()=runBlocking {val systems=mutableListOf<String>();val users=mutableListOf<String>();val histories=listOf(History(),History("【参考区，不要输出】\nナギ → 凪\n",15));for(i in 0..1){val transport=fake{r->val b=Buffer();r.body!!.writeTo(b);val p=JSONObject(b.readUtf8());val m=p.getJSONArray("messages");systems+=m.getJSONObject(0).getString("content");users+=m.getJSONObject(1).getString("content");assertEquals("high",p.getString("reasoning_effort"));assertEquals("Bearer test-key",r.header("Authorization"));completion("${i+1}. 好")};val reply=Translator.translate(o,d.cues.subList(i,i+1),histories[i],"ナギ → 凪",transport);assertEquals(128,reply.second);assertEquals("好",reply.first[i+1])};assertEquals(systems[0],systems[1]);assertTrue(systems[0].contains("ナギ → 凪"));assertEquals("【待译区】\n1. ナギ",users[0]);assertTrue(users[1].startsWith(histories[1].text));assertFalse(users.joinToString().contains("00:01"))}
    @Test fun modelDiscoveryAndRealTextProbe()=runBlocking {assertEquals(listOf("a","b"),Translator.models(o,fake{r->assertEquals("GET",r.method);assertEquals("/v1/models",r.url.encodedPath);"""{"data":[{"id":"b"},{"id":"a"},{"id":"b"}]}"""}));assertEquals("你好，世界！",Translator.probe(o,fake{completion("你好，世界！")}));assertTrue(runCatching{Translator.probe(o,fake{completion("こんにちは、世界！")})}.isFailure)}
    @Test fun groundedNamesOnly()=runBlocking {assertEquals(mapOf("ナギ" to "凪"),Translator.names(o,listOf("ナギだよ" to "我是凪"),fake{completion("""[["ナギ","凪"],["月","月亮"]]""")}))}
    @Test fun tokenizerAndBudget(){for((enc,n) in listOf("cl100k_base" to 9,"o200k_base" to 8)){val tk=Tokens(enc,File("src/main/assets/$enc.bpepack").inputStream());assertEquals(n,tk.count("お誕生日おめでとう"));assertEquals(2,tk.count("hello world"));val rows=(1..50).map{"字幕 $it こんにちは → 你好\n"};for(b in listOf(0,1,40,128,2048)){val h=historyWindow(rows.asReversed().asSequence(),b,tk::count);assertEquals(tk.count(h.text),h.tokens);assertTrue(h.tokens<=b);if(b==40)assertTrue(h.text.contains("字幕 50"));if(b==0)assertTrue(h.text.isEmpty())}}}
}