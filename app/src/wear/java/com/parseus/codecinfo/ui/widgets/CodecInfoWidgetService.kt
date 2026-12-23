package com.parseus.codecinfo.ui.widgets

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.glance.wear.AssociateWithGlanceWearWidget
import androidx.glance.wear.GlanceWearWidget
import androidx.glance.wear.GlanceWearWidgetService

@RequiresApi(Build.VERSION_CODES.Q)
@AssociateWithGlanceWearWidget(CodecInfoWidget::class)
class CodecInfoWidgetService : GlanceWearWidgetService() {
    override val widget: GlanceWearWidget = CodecInfoWidget()
}
