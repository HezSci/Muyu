package studio.muyu.sub
import org.junit.Assert.*
import org.junit.Test

class ResumePolicyTest {
    private fun e(id:String,size:Long,time:Long)=ResumeEntry(id,id,size,time)
    private val now=ResumePolicy.age+1000
    @Test fun protectsUnexportedLegacyAndCurrent(){val rows=listOf(e("legacy",100,0),e("paused",ResumePolicy.limit,0),e("active",500,1));assertTrue(ResumePolicy.evict(rows,"active",now).isEmpty())}
    @Test fun expiresOnlyOldExports(){assertEquals(listOf("old"),ResumePolicy.evict(listOf(e("old",10,1000),e("new",10,1001)),"",now))}
    @Test fun reclaimsOnlyNeededBytesOldestFirst(){val rows=listOf(e("latest",20,now-1),e("older",35,now-2),e("paused",ResumePolicy.limit-30,0));assertEquals(listOf("older"),ResumePolicy.evict(rows,"",now))}
    @Test fun blocksNewButNotResumeAtBudget(){val rows=listOf(e("a",ResumePolicy.limit,0));assertFalse(ResumePolicy.allowStart(rows,"b"));assertTrue(ResumePolicy.allowStart(rows,"a"));assertTrue(ResumePolicy.allowStart(emptyList(),"b"))}
}