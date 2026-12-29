package com.sada.note.ui
import com.megatransition.core.ui.bouncyClickable

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sada.note.theme.Cinema

@Composable internal fun FoldTitle(title:String,icon:ImageVector,open:Boolean,hint:String="",toggle:()->Unit){
    val c=Cinema.colors
    val rotation by animateFloatAsState(if(open) 90f else 0f,label="fold")
    Row(Modifier.fillMaxWidth().bouncyClickable(pressedScale=0.99f,onClick=toggle).heightIn(min=48.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        Icon(icon,null,tint=c.accent,modifier=Modifier.size(20.dp))
        Text(title,style=Cinema.type.label,color=c.text,modifier=Modifier.weight(1f),maxLines=2,overflow=TextOverflow.Ellipsis)
        if(hint.isNotBlank())Text(hint,color=c.textSecondary,style=Cinema.type.caption,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.widthIn(max=104.dp))
        Icon(CinemaIcons.Chevron,if(open)"Свернуть" else "Открыть",tint=c.textSecondary,modifier=Modifier.size(17.dp).rotate(rotation))
    }
}

@Composable internal fun Fold(title:String,icon:ImageVector,hint:String="",content:@Composable ()->Unit){
    var expanded by rememberSaveable{mutableStateOf(false)}
    SurfaceCard(padding=PaddingValues(horizontal=14.dp,vertical=2.dp)){
        FoldTitle(title,icon,expanded,hint){expanded=!expanded}
    }
    if(expanded)content()
}
