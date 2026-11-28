package studio.muyu.sub

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color

/** Observe the layout in the draw phase: scrolling a pixel doesn't recompose the reader. */
internal fun Modifier.readingRail(state:LazyListState,color:Color)=drawWithContent {
    drawContent();val layout=state.layoutInfo;val rows=layout.visibleItemsInfo
    if(rows.isEmpty() || (!state.canScrollForward && !state.canScrollBackward))return@drawWithContent
    val first=rows.first();val last=rows.last();val total=layout.totalItemsCount.toFloat()
    val start=first.index+((layout.viewportStartOffset-first.offset).toFloat()/first.size.coerceAtLeast(1)).coerceIn(0f,1f)
    val end=last.index+((layout.viewportEndOffset-last.offset).toFloat()/last.size.coerceAtLeast(1)).coerceIn(0f,1f)
    val span=(end-start).coerceIn(0f,total);val h=(size.height*span/total).coerceIn(minOf(size.height,24f*density),size.height)
    val progress=if(!state.canScrollForward)1f else (start/(total-span).coerceAtLeast(.001f)).coerceIn(0f,1f)
    val width=3f*density;val x=(size.width-width).coerceAtLeast(0f);val r=CornerRadius(width/2)
    drawRoundRect(color.copy(alpha=.13f),Offset(x,0f),Size(width,size.height),r);drawRoundRect(color.copy(alpha=if(state.isScrollInProgress).88f else .5f),Offset(x,(size.height-h)*progress),Size(width,h),r)
}